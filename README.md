# Bike & Bids

Asset-light high-trust two-wheeler marketplace combining curated timed auctions (server UTC timers with 2-minute anti-sniping soft-close over STOMP WebSockets) and fixed-price negotiated offers, backed by consent-pulled RC/eChallan verification encrypted in HashiCorp Vault Transit, confidential Keycloak BFF OAuth2 sessions, and on-delivery mechanic inspections.

## Screenshots

### Explore Marketplace & Filters
![Bike & Bids Explore Marketplace](docs/screenshots/explore-marketplace.png)

### Live Soft-Close Auction & BikeFax™ Trust Badges
![Live Auction & BikeFax Verification Badges](docs/screenshots/live-auction-bikefax.png)

## Architecture Highlights

- **Confidential BFF OAuth2 Auth:** Spring Boot acts as a confidential OAuth2 client (`bike-and-bids-backend`) with its secret stored in HashiCorp Vault KV (`secret/bike-and-bids-backend`). Browser sessions use an `HttpOnly; SameSite=Lax` `JSESSIONID` cookie and `X-XSRF-TOKEN` header — no Keycloak SDK or JWT tokens touch browser JS.
- **HashiCorp Vault Transit ("BikeFax™") & DPDPA Isolation:** Sensitive RC, chassis, engine, and owner fields are encrypted via `transit/keys/bikefax-pii` and unlocked only for the mechanic assigned to an active inspection booking (`MechanicDossierAccessGuard` + `verification_access_logs`). Public listings display non-PII badges only.
- **Concurrency-Safe Live Bidding:** Pessimistic row locking (`SELECT ... FOR UPDATE`), 2-minute anti-sniping extension, and `@TransactionalEventListener(AFTER_COMMIT)` broadcasts to `/topic/auctions/{id}`.
- **24-Point On-Delivery Inspection:** Buyers pay only a small booking fee upfront; certified mechanics submit a structured checklist with a `GREEN`, `YELLOW`, or `RED` verdict before buyer pays seller directly.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for full ER diagrams, sequence flows, Vault policy details, and API contracts.

## Project Structure

- `backend/` — Spring Boot 3.4 (Java 21, Maven, PostgreSQL, Flyway `V1`–`V7`, OAuth2 Client BFF + Resource Server, Spring Cloud Vault, STOMP WebSockets)
- `frontend/` — React 19 + TypeScript + Vite 6 + Tailwind CSS v4 SPA (`ExplorePage`, `ListingDetailPage`, `SellPage`, `BookingsPage`, `MechanicPage`)
- `infra/` — Native Windows scripts for HashiCorp Vault (`mise`) and Keycloak (`kc.bat`), Vault ACL policy, and realm configuration
- `docs/` — System architecture blueprint ([ARCHITECTURE.md](docs/ARCHITECTURE.md)) and UI screenshots

## Prerequisites (Full WSL2 Docker Compose Stack)

- **WSL2 (Ubuntu)** running the shared Docker Compose infra at `c:\Coding Platfrom\infra\docker-compose.yml` (`coding-postgres` Postgres 17, `coding-vault` Vault 1.18, `coding-keycloak` Keycloak 26.0) on network `infra_default`, with `vmIdleTimeout=-1` in `~/.wslconfig`.

## Local Setup & Run

1. **Start shared WSL2 infrastructure (`5432`, `8200`, `8180`):**
   Ensure `c:\Coding Platfrom\infra\.env` sets:
   ```env
   PG_HOST_PORT=5432
   VAULT_HOST_PORT=8200
   KEYCLOAK_HOST_PORT=8180
   ```
   ```powershell
   wsl -e bash -c "cd '/mnt/c/Coding Platfrom/infra' && docker compose up -d postgres vault keycloak"
   ```
   - Isolated Bike & Bids namespaces: PostgreSQL DB `bike_and_bids` (password `postgres`), Vault Transit key `bikefax-pii` + KV `secret/bike-and-bids-backend` (`.\infra\vault\setup-vault.ps1`), and Keycloak realm `bike-and-bids` (test accounts use `Password@123`: `buyer@bikeandbids.in`, `seller@bikeandbids.in`, `mechanic@bikeandbids.in`, `admin@bikeandbids.in`).

2. **Build & run the Bike & Bids containers (production shape):**
   ```powershell
   wsl -e bash -c "cd /mnt/c/myFiles/bikeandbids && docker compose up -d --build"
   ```
   - `bike-and-bids-backend`: Multi-stage Maven → Temurin 21 JRE Alpine JAR (`-Xmx320m`), internal DNS (`postgres:5432`, `vault:8200`, `keycloak:8080`), exposed on `:8080`.
   - `bike-and-bids-frontend`: Multi-stage Node 22 → Nginx 1.27 Alpine serving `dist/` and reverse-proxying `/api`, `/oauth2`, `/login`, and `/ws` to `bike-and-bids-backend:8080`, exposed on `:5173`.

3. **Open & Verify:**
   - App: `http://localhost:5173`
   - API Health: `GET http://localhost:5173/api/v1/health` (or `http://localhost:8080/api/v1/health`)
   - Swagger UI: `http://localhost:8080/swagger-ui/index.html`
