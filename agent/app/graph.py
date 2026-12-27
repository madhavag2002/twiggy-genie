"""agent -> tools -> confirm (waits for the user) -> place"""
from dataclasses import dataclass
from typing import Annotated, Literal, TypedDict

from langchain_core.messages import AIMessage, AnyMessage, HumanMessage, SystemMessage, ToolMessage
from langchain_openai import ChatOpenAI
from langgraph.graph import END, START, StateGraph
from langgraph.graph.message import add_messages
from langgraph.runtime import Runtime
from langgraph.types import Command, interrupt

from .config import MODEL, OPENAI_API_KEY
from .guards import is_clear_yes, mentioned_allergens
from .mcp_tools import TwiggyTools
from .prompts import system_prompt

MAX_TOOL_ROUNDS = 8    # per user message
MAX_USER_TURNS = 10    # how much chat history the LLM sees


class State(TypedDict, total=False):
    messages: Annotated[list[AnyMessage], add_messages]
    allergens: list[str]     # mentioned in this chat; sent with every tool call until an order is placed
    pending: dict | None     # the preview waiting for a yes


@dataclass
class Context:
    """Given fresh on every request and never saved with the chat."""
    tools: TwiggyTools
    profile: dict


# Chat Completions allows tools on this model only with reasoning_effort="none".
llm = ChatOpenAI(model=MODEL, api_key=OPENAI_API_KEY, use_responses_api=False, reasoning_effort="none", streaming=True,
                 stream_usage=True)


async def agent(state: State, runtime: Runtime[Context]) -> dict:
    messages = state["messages"]
    last_user = max(i for i, m in enumerate(messages) if isinstance(m, HumanMessage))
    allergens = sorted({*state.get("allergens", []), *mentioned_allergens(messages[last_user].text)})

    rounds = sum(1 for m in messages[last_user:] if isinstance(m, AIMessage) and m.tool_calls)
    model = llm.bind_tools(runtime.context.tools.for_llm) if rounds < MAX_TOOL_ROUNDS else llm

    prompt = SystemMessage(system_prompt(runtime.context.profile, allergens))
    reply = await model.ainvoke([prompt, *recent(messages)])
    if usage := reply.usage_metadata:   # lets the evals work out the cost
        cached = usage.get("input_token_details", {}).get("cache_read", 0)
        runtime.stream_writer({"type": "usage", "input": usage["input_tokens"], "cached": cached,
                               "output": usage["output_tokens"]})
    return {"messages": [reply], "allergens": allergens}


async def tools(state: State, runtime: Runtime[Context]) -> dict:
    twiggy, emit = runtime.context.tools, runtime.stream_writer
    allergens, pending = set(state.get("allergens", [])), None
    replies = []
    for call in state["messages"][-1].tool_calls:
        name, args = call["name"], dict(call["args"])
        if name not in twiggy.llm_names:
            replies.append(ToolMessage(f"There is no tool called {name}", tool_call_id=call["id"]))
            continue
        # Code, not the LLM, makes sure that allergens from the chat are sent every time.
        if twiggy.accepts(name, "avoid_allergens"):
            allergens.update(a.lower() for a in args.get("avoid_allergens") or [])
            args["avoid_allergens"] = sorted(allergens)
        emit({"type": "tool_call", "name": name, "args": args})
        result = await twiggy.call(name, args)
        emit({"type": "tool_result", "name": name, "ok": result.ok, "error": "" if result.ok else result.text})
        replies.append(ToolMessage(result.text, tool_call_id=call["id"]))
        if name == "preview_order" and result.ok:
            pending = result.data
        elif name == "add_to_cart":
            pending = None   # the cart may have changed, so an earlier preview no longer counts
    return {"messages": replies, "allergens": sorted(allergens), "pending": pending}


async def confirm(state: State) -> Command[Literal["agent", "place"]]:
    """Stops the graph until the user replies. Only a clear yes leads to place."""
    preview = state["pending"]
    question = preview_text(preview)
    reply = interrupt({"message": question, "preview": preview})
    said = [AIMessage(question), HumanMessage(reply)]
    if is_clear_yes(reply):
        return Command(goto="place", update={"messages": said})
    return Command(goto="agent", update={"messages": said, "pending": None})


async def place(state: State, runtime: Runtime[Context]) -> Command[Literal["confirm", "__end__"]]:
    preview, emit = state["pending"], runtime.stream_writer
    args = {"confirmation_id": preview["confirmation_id"]}
    emit({"type": "tool_call", "name": "place_order", "args": args})
    result = await runtime.context.tools.call("place_order", args)
    emit({"type": "tool_result", "name": "place_order", "ok": result.ok, "error": "" if result.ok else result.text})

    if result.ok and result.data["status"] == "SECOND_CONFIRMATION_REQUIRED":
        second = {**preview, "confirmation_id": result.data["confirmation_id"], "second_time": True}
        return Command(goto="confirm", update={"pending": second})
    if result.ok:
        text = (f"Order placed with {preview['cart']['restaurant_name']}! Total ₹{result.data['total']}. "
                f"Your order id is {result.data['order_id']}.")
        emit({"type": "order_placed", "order_id": result.data["order_id"]})
        return Command(goto=END, update={"messages": [AIMessage(text)], "pending": None, "allergens": []})
    if result.text.startswith("TOOL_FAILED"):
        text = "I lost the connection, so I'm not sure if the order went through. Please check your cart before retrying."
    else:
        text = f"The order was not placed. {result.text} Shall I preview it again?"
    return Command(goto=END, update={"messages": [AIMessage(text)], "pending": None})


def preview_text(preview: dict) -> str:
    cart = preview["cart"]
    if preview.get("second_time"):
        return f"This order is ₹{cart['total']}, which is above ₹2,000. Are you sure? Reply yes to place it."
    lines = [f"Your order from {cart['restaurant_name']}:"]
    lines += [f"- {i['quantity']} × {i['name']}: ₹{i['line_total']}" for i in cart["items"]]
    lines.append(f"Total ₹{cart['total']}, arriving in about {cart['eta_minutes']} minutes at {preview['delivery_address']}.")
    if preview["over_budget"]:
        lines.append("This is above your usual budget.")
    lines.append("Reply yes to place the order, or tell me what to change.")
    return "\n".join(lines)


def recent(messages: list[AnyMessage]) -> list[AnyMessage]:
    """Cuts only at a user message, so a tool call is never separated from its result."""
    turns = [i for i, m in enumerate(messages) if isinstance(m, HumanMessage)]
    return messages[turns[-MAX_USER_TURNS] if len(turns) > MAX_USER_TURNS else 0:]


def build_graph(checkpointer):
    graph = StateGraph(State, context_schema=Context)
    graph.add_node("agent", agent)
    graph.add_node("tools", tools)
    graph.add_node("confirm", confirm)
    graph.add_node("place", place)
    graph.add_edge(START, "agent")
    graph.add_conditional_edges("agent", lambda s: "tools" if s["messages"][-1].tool_calls else END, ["tools", END])
    graph.add_conditional_edges("tools", lambda s: "confirm" if s.get("pending") else "agent", ["confirm", "agent"])
    return graph.compile(checkpointer=checkpointer)
