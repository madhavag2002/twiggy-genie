"""Talks to the Spring MCP server as one user."""
import json
from contextlib import asynccontextmanager
from dataclasses import dataclass

from mcp import Client
from mcp.client.streamable_http import create_mcp_http_client, streamable_http_client

from .config import SPRING_URL

HIDDEN = {"place_order"}  # the LLM never sees this tool: only our own code can place an order


@dataclass
class ToolResult:
    ok: bool
    data: dict   # empty when the call failed
    text: str    # what the LLM reads


class TwiggyTools:
    def __init__(self, client: Client, tools: list):
        self._client = client
        self._schemas = {t.name: t.input_schema for t in tools}
        self.for_llm = [{"type": "function", "function": {"name": t.name, "description": t.description or "",
                                                          "parameters": t.input_schema}}
                        for t in tools if t.name not in HIDDEN]
        self.llm_names = {t["function"]["name"] for t in self.for_llm}

    def accepts(self, tool: str, argument: str) -> bool:
        return argument in self._schemas.get(tool, {}).get("properties", {})

    async def call(self, name: str, args: dict) -> ToolResult:
        try:
            result = await self._client.call_tool(name, args)
        except Exception as error:  # a broken call becomes a message the agent can explain
            return ToolResult(False, {}, f"TOOL_FAILED: {error}")
        text = "\n".join(c.text for c in result.content if c.type == "text")
        if result.is_error:
            return ToolResult(False, {}, text)
        data = result.structured_content or json.loads(text)
        return ToolResult(True, data, json.dumps(data, ensure_ascii=False))


@asynccontextmanager
async def twiggy_tools(jwt: str):
    async with create_mcp_http_client(headers={"Authorization": f"Bearer {jwt}"}) as http:
        transport = streamable_http_client(f"{SPRING_URL}/mcp", http_client=http)
        async with Client(transport, mode="legacy", validate_tool_results=False) as client:
            yield TwiggyTools(client, (await client.list_tools()).tools)
