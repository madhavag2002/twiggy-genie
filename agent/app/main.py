import json
import logging
from contextlib import asynccontextmanager

import httpx
from fastapi import FastAPI, Header, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from langchain_core.messages import AIMessageChunk, HumanMessage
from langgraph.checkpoint.postgres.aio import AsyncPostgresSaver
from langgraph.types import Command
from psycopg import AsyncConnection
from psycopg.rows import dict_row
from psycopg_pool import AsyncConnectionPool
from pydantic import BaseModel, Field

from .config import CORS_ORIGINS, DATABASE_URL, SPRING_URL
from .graph import Context, build_graph
from .mcp_tools import twiggy_tools

log = logging.getLogger("genie")


async def use_agent_schema(connection):
    """Keeps chat tables apart from the tables that JPA manages."""
    await connection.execute("set search_path to agent")


@asynccontextmanager
async def lifespan(app: FastAPI):
    async with await AsyncConnection.connect(DATABASE_URL, autocommit=True) as connection:
        await connection.execute("create schema if not exists agent")
    async with AsyncConnectionPool(DATABASE_URL, min_size=1, max_size=5, open=False, configure=use_agent_schema,
                                   check=AsyncConnectionPool.check_connection,
                                   kwargs={"autocommit": True, "row_factory": dict_row}) as pool:
        saver = AsyncPostgresSaver(pool)
        await saver.setup()
        app.state.graph = build_graph(saver)
        yield


app = FastAPI(title="Genie", lifespan=lifespan)
app.add_middleware(CORSMiddleware, allow_origins=CORS_ORIGINS, allow_methods=["*"], allow_headers=["*"])


class ChatRequest(BaseModel):
    thread_id: str = Field(pattern=r"^[A-Za-z0-9_-]{1,64}$")
    message: str = Field(min_length=1, max_length=2000)


@app.get("/health")
async def health():
    return {"status": "ok"}


@app.post("/chat")
async def chat(body: ChatRequest, request: Request, authorization: str = Header(default="")):
    jwt = authorization.removeprefix("Bearer ").strip()
    profile = await get_profile(jwt)
    return StreamingResponse(run(request.app.state.graph, jwt, profile, body), media_type="text/event-stream",
                             headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"})


async def get_profile(jwt: str) -> dict:
    """Spring checks the JWT for us. The profile is read fresh for every message."""
    if not jwt:
        raise HTTPException(401, "Log in again")
    try:
        async with httpx.AsyncClient(timeout=60) as http:
            response = await http.get(f"{SPRING_URL}/api/me", headers={"Authorization": f"Bearer {jwt}"})
    except httpx.HTTPError:
        raise HTTPException(503, "Twiggy is not reachable")
    if response.status_code == 401:
        raise HTTPException(401, "Log in again")
    if response.status_code != 200:
        raise HTTPException(503, "Twiggy is not reachable")
    return response.json()


async def run(graph, jwt: str, profile: dict, body: ChatRequest):
    # The user id is part of the key, so nobody can open another user's chat.
    config = {"configurable": {"thread_id": f"{profile['id']}:{body.thread_id}"}, "recursion_limit": 50}
    try:
        async with twiggy_tools(jwt) as tools:
            waiting = (await graph.aget_state(config)).interrupts
            start = Command(resume=body.message) if waiting else {"messages": [HumanMessage(body.message)]}

            async for mode, item in graph.astream(start, config, context=Context(tools, profile),
                                                  stream_mode=["messages", "custom"]):
                if mode == "custom":
                    yield sse(item)
                elif isinstance(item[0], AIMessageChunk) and item[0].text:
                    yield sse({"type": "token", "text": item[0].text})

            state = await graph.aget_state(config)
            if state.interrupts:
                yield sse({"type": "confirm", **state.interrupts[0].value})
            else:
                yield sse({"type": "message", "text": state.values["messages"][-1].text})
    except Exception:
        log.exception("Chat failed")
        yield sse({"type": "error", "message": "Something went wrong. Please try again."})
    yield sse({"type": "done"})


def sse(event: dict) -> str:
    return f"data: {json.dumps(event, ensure_ascii=False)}\n\n"
