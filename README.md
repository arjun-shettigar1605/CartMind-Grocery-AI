# CartMind

CartMind is an AI-powered grocery planning app that turns natural-language notes into structured shopping lists using Gemini and syncs them directly to your Swiggy Instamart cart via MCP. Write what you need in plain English, review matched products and prices, and push the cart in one click.

![CartMind Flow](docs/screenshots/flow.gif)

## Architecture

* **Frontend:** React + Vite PWA (with offline note caching)
* **Backend:** Spring Boot (JWT auth, Spring Security OAuth2 client with encrypted token persistence)
* **Database:** PostgreSQL (users, notes, and encrypted `oauth2_authorized_client` tokens)
* **AI:** Google Gemini API (structured grocery extraction + tool-calling product resolution)
* **Commerce:** Swiggy Instamart MCP Server (OAuth 2.1 PKCE + MCP tools for addresses, product search, and cart sync)

## Setup

### Prerequisites
* Java 21
* Node.js 22+
* PostgreSQL (local or Neon)

### Database
Run the schema scripts in your PostgreSQL database:
1. `backend/src/main/resources/schema.sql`
2. `oauth2_authorized_client.sql` (for persisted Swiggy OAuth2 tokens)

### Backend
1. Copy the local runner template and fill in your environment variables:
   ```powershell
   cd backend
   Copy-Item run-local.example.ps1 run-local.ps1
   ```
2. Start the Spring Boot server (runs on `http://localhost:8080/api`):
   ```powershell
   .\run-local.ps1
   ```

### Frontend
1. Create `frontend/.env` with `VITE_API_BASE_URL=http://localhost:8080/api`.
2. Install dependencies and start the dev server (runs on `http://localhost:5173`):
   ```bash
   cd frontend
   npm ci
   npm run dev
   ```

## Environment Variables

| Variable | Used by | Purpose |
| :--- | :--- | :--- |
| `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | backend | PostgreSQL JDBC connection |
| `JWT_SECRET` | backend | Signs login JWTs |
| `SWIGGY_CLIENT_ID` | backend | Swiggy OAuth 2.1 client ID |
| `GEMINI_API_KEY`, `GEMINI_MODEL` | backend | Gemini API key and model name |
| `FRONTEND_URL` | backend | CORS origin and OAuth redirect target |
| `TOKEN_ENCRYPTION_KEY`, `TOKEN_ENCRYPTION_SALT` | backend | Encrypts stored Swiggy OAuth tokens in Postgres |
| `VITE_API_BASE_URL` | frontend | Backend API base URL (e.g. `http://localhost:8080/api`) |

## API Reference

All endpoints are prefixed with `/api`. Exported Postman collection: [`docs/postman/CartMind.postman_collection.json`](docs/postman/CartMind.postman_collection.json).

| Method | Path | Auth | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/register` | Public | Register a new user and issue JWT + session cookie |
| `POST` | `/auth/login` | Public | Authenticate user and issue JWT + session cookie |
| `POST` | `/auth/logout` | Session | Invalidate server session |
| `GET` | `/notes` | Bearer JWT | List active (non-archived) notes for the user |
| `POST` | `/notes` | Bearer JWT | Create a new grocery note |
| `GET` | `/notes/search?q=...` | Bearer JWT | Search notes by title or content |
| `PUT` | `/notes/{id}` | Bearer JWT | Update a note's title, content, or archived flag |
| `DELETE` | `/notes/{id}` | Bearer JWT | Delete a note |
| `POST` | `/notes/{noteId}/convert` | Bearer JWT | Extract structured grocery items from a note via Gemini |
| `PUT` | `/user/preferences` | Bearer JWT | Update user theme preference (`light` / `dark`) |
| `GET` | `/cart/swiggy-status` | Bearer JWT | Check Swiggy OAuth connection status (`CONNECTED`, `NOT_CONNECTED`, `EXPIRED`) |
| `POST` | `/cart/swiggy-session` | Bearer JWT | Bridge JWT auth to HTTP session before Swiggy OAuth redirect |
| `GET` | `/cart/addresses` | Bearer JWT + Swiggy | Fetch saved delivery addresses from Swiggy MCP |
| `POST` | `/cart/preview` | Bearer JWT + Swiggy | Resolve grocery list to Instamart products and prices |
| `POST` | `/cart/sync` | Bearer JWT + Swiggy | Replace Swiggy Instamart cart with selected items |

## Architecture Flow

```mermaid
sequenceDiagram
    actor U as User
    participant FE as React PWA
    participant BE as Spring Boot
    participant SW as Swiggy (OAuth + MCP)
    participant G as Gemini API

    U->>FE: Log in
    FE->>BE: POST /api/auth/login
    BE-->>FE: JWT + session cookie

    U->>FE: Click Connect Swiggy
    FE->>BE: POST /api/cart/swiggy-session
    FE->>BE: GET /api/oauth2/authorization/swiggy-mcp
    BE-->>U: Redirect to Swiggy authorize
    U->>SW: Phone OTP
    SW-->>BE: Redirect with code to /api/login/oauth2/code/swiggy
    BE->>SW: Exchange code for token (PKCE)
    BE->>BE: Store encrypted token in Postgres
    BE-->>FE: Redirect to /notes?swiggy=connected

    U->>FE: AI Convert
    FE->>BE: POST /api/notes/{id}/convert
    BE->>G: Structured output request
    G-->>BE: Grocery JSON

    U->>FE: Find products
    FE->>BE: POST /api/cart/preview
    BE->>G: Turn 1 with tool declarations
    G-->>BE: search_products calls (parallel)
    BE->>SW: MCP search_products per item
    BE->>G: Turn 2 with search results
    G-->>BE: submit_selection
    BE->>BE: Validate IDs against real results
    BE-->>FE: Matched, unmatched, total
```

## Testing

* **Backend unit tests:**
  ```powershell
  cd backend
  .\mvnw.cmd test
  ```
* **Frontend lint & build:**
  ```bash
  cd frontend
  npm run lint
  npm run build
  ```

## Known Limitations

* **Swiggy MCP access is whitelist-only:** Connecting a Swiggy account requires an allowlisted client/account.
* **Gemini free-tier rate limits:** Rapid conversions or product resolutions can hit HTTP `429` limits.
* **Full cart replacement:** Swiggy MCP's `update_cart` replaces the entire Instamart cart rather than appending to existing items.