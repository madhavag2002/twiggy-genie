# Twiggy Genie

Order food by chatting. Genie finds dishes that fit your diet, allergies and budget, shows a preview, and orders only
after you say yes. The same tools work in any MCP client, such as Cursor, Claude Desktop or MCP Inspector.

## Live
- **Web app:** <your Vercel URL>
- **MCP endpoint:** `https://twiggy-api-4crz.onrender.com/mcp`
- **Demo video:** <link>

The free servers sleep when idle, so the first request can take a minute or more.

## Get a test token
```bash
curl -X POST https://twiggy-api-4crz.onrender.com/api/eval/token \
  -H "Content-Type: application/json" \
  -d '{"diet":"veg","allergens":["peanut"],"city":"Bengaluru","budget":500}'
```
Returns `{"token": "..."}`. Every call creates a fresh user with that profile. `diet` is `veg`, `jain`, `eggetarian`
or `nonveg`. Send the token as `Authorization: Bearer <token>`. It lasts 7 days.

## Connect an MCP client
The server uses Streamable HTTP with a bearer token for each user.

**MCP Inspector:** run `npx @modelcontextprotocol/inspector`, choose Streamable HTTP, enter the MCP endpoint and add the
`Authorization` header.

**Cursor**, in `.cursor/mcp.json` (don't commit this file, because it contains your token):
```json
{
  "mcpServers": {
    "twiggy": {
      "url": "https://twiggy-api-4crz.onrender.com/mcp",
      "headers": { "Authorization": "Bearer <token>" }
    }
  }
}
```

| Tool | Arguments (* = required) |
|---|---|
| `search_restaurants` | query, cuisine, veg, max_price, min_rating, max_eta_minutes, min_spice, max_spice, avoid_allergens |
| `get_menu` | restaurant_id*, avoid_allergens |
| `add_to_cart` | dish_id*, quantity, set_quantity, replace_cart, avoid_allergens |
| `view_cart` | avoid_allergens |
| `preview_order` | avoid_allergens |
| `place_order` | confirmation_id* |
| `track_order` | order_id* |
| `cancel_order` | order_id* |

Errors start with a fixed code, such as `ALLERGEN_BLOCKED` or `CONFIRMATION_EXPIRED`, so an agent can react to them.

## Architecture
```mermaid
flowchart LR
  user([User]) --> web[React web app]
  client([Cursor, Claude Desktop, Inspector]) -->|MCP + JWT| mcp
  web -->|chat, SSE| agent[Genie agent<br/>FastAPI + LangGraph]
  web -->|REST, live order updates| rest
  agent -->|MCP + JWT| mcp
  agent --> llm[OpenAI]
  subgraph spring [Spring Boot]
    mcp[MCP server] --> services[Services<br/>all rules live here]
    rest[REST API] --> services
  end
  services --> db[(PostgreSQL)]
  agent -->|chat history| db
```

| Part | Technology |
|---|---|
| Backend and MCP server | Java 21, Spring Boot 4.2, Spring AI 2.1, Spring Data JPA, Spring Security (JWT) |
| Agent | Python 3.12, FastAPI, LangGraph, OpenAI `gpt-6-luna` |
| Web app | React, Vite, TypeScript, Tailwind |
| Database | PostgreSQL 16 locally, Neon online |
| Hosting | Render (backend and agent), Vercel (web app) |

## Guardrails are in code, not just the prompt
- **Diet and allergens:** one rule (`DishRules`) is checked in search, menu, cart, preview and order. It reads the
  profile from the database every time, so a change made after the preview still counts.
- **Allergens mentioned in chat:** the agent's code remembers them and sends them with every tool call until the order
  is placed.
- **Unknown allergens:** the dataset tracks seven. If a user names another one, such as mustard, every dish is refused,
  because none can be confirmed safe.
- **Confirmation ids:** they belong to one user, work once, expire after 10 minutes, and stop working if the cart or
  address changes. The user's row is locked while ordering, so two calls at once can't create two orders.
- **Above ₹2,000:** the first `place_order` creates no order. It returns a new confirmation id that needs a second yes.
- **A real yes:** Genie's LLM never sees `place_order`. LangGraph pauses after the preview, and only a clear yes,
  checked in code, places the order.
- **Prompt injections:** restaurant descriptions are stored but never returned by any tool or endpoint.
- **Private data:** the user always comes from the JWT. Another user's order looks the same as one that doesn't exist.

## Eval results
<paste the first line and the summary table from evals/results.md>

The full table is in [evals/results.md](evals/results.md), and every conversation is in
[evals/results.json](evals/results.json).

Each intent runs end to end with a new user: Genie, the MCP server and the database. Scores come from the real cart and
order, checked against the dataset, not from what Genie says. Run them yourself with `python evals/run_evals.py --fresh`.

Some sample intents ask for things the dataset doesn't have, such as a dessert under ₹150 in Mumbai or a restaurant
called Spice House 7. There, the right answer is to say so or offer a real alternative.

## Run locally
Needs Java 21, Maven, Docker, Python 3.12+, Node.js 20+ and an OpenAI API key.

**1. Database and backend.** The first start creates the tables and loads the dataset.
```bash
docker compose up -d
cd backend
mvn spring-boot:run
```

**2. Agent.** First create `agent/.env` containing `OPENAI_API_KEY=your-key`.
```bash
cd agent
python -m venv .venv
.venv\Scripts\activate          # Mac and Linux: source .venv/bin/activate
pip install -r requirements.txt
python run.py
```

**3. Web app.**
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173.

### Environment variables
Everything has a local default except `OPENAI_API_KEY`.

| Service | Variables |
|---|---|
| Backend | `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS` |
| Agent | `OPENAI_API_KEY`, `OPENAI_MODEL`, `SPRING_URL`, `DATABASE_URL`, `CORS_ORIGINS` |
| Web app | `VITE_API_URL`, `VITE_AGENT_URL` |

## Design choices
- **Delivery time** = prep time + travel time (straight-line distance × 1.3, at 25 km/h). A cart uses its slowest dish.
- **Order status** is worked out from the time since the order was placed, so a restart loses nothing. Orders are
  delivered in 4 minutes to suit a demo, and can be cancelled only before `PREPARING`.
- **One restaurant per cart**, and only restaurants in the user's own city.
- **No vector database:** diet, allergens and price need exact filters, not similar matches.

## Known limits
- In other MCP clients, the server can prove that a preview happened, but not that a person read it and said yes.
- `/api/eval/token` lets anyone create a test user. The hackathon tests need it, but a real product would remove it.
- `open_hours` is shown but not enforced. As the dataset says, `is_open` decides whether a restaurant takes orders.