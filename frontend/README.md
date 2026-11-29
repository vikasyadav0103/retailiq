# RetailIQ frontend

React + TypeScript dashboard built with Vite.

## Run locally

1. Start PostgreSQL and the backend from the repository root: `docker compose up --build`.
2. Install frontend dependencies: `cd frontend && npm install`.
3. Start the UI: `npm run dev`.
4. Open http://localhost:5173.

Set `VITE_API_BASE_URL` when the backend is not available at `http://localhost:8080/api/v1`.

The first screen creates a merchant through the backend API. Its UUID is stored in browser local storage for this workspace. The dashboard only displays values returned by the API; empty records remain empty. The Cash Flow, AI Copilot and Action Centre screens are explicitly marked as not yet implemented.

**Security:** Current APIs identify a workspace using a merchant UUID and do not authenticate users. This is a development/hackathon foundation, not safe for production multi-tenant deployment.
