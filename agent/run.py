"""Start the agent with: python run.py"""
import asyncio

import uvicorn

from app.config import PORT

if __name__ == "__main__":
    server = uvicorn.Server(uvicorn.Config("app.main:app", host="0.0.0.0", port=PORT))
    # The Postgres driver cannot use the default event loop on Windows, so we choose one that works everywhere.
    asyncio.run(server.serve(), loop_factory=asyncio.SelectorEventLoop)
