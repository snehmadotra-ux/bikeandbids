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

## Prerequisites (Native Windows — Option A)

- Java 21 & Node (via existing system/global `mise`)
- PostgreSQL 19.x running locally (Scoop `postgresql`)
- `mise` (provides HashiCorp Vault & Maven 3.9 via `.mise.toml`)

## Local Setup & Run

1. **Start PostgreSQL and create the `bike_and_bids` and `keycloak` databases:**
   ```powershell
   pg_ctl -D $env:PGDATA start
   ```
   ```sql
   CREATE DATABASE bike_and_bids;
   CREATE DATABASE keycloak;
   ```

2. **Start HashiCorp Vault + Keycloak:**
   ```powershell
   .\infra\scripts\start-dev-infra.ps1
   ```
   *(Pass `-VaultOnly` to start only HashiCorp Vault.)*
   - Vault runs on `http://127.0.0.1:8200` (dev token `dev-root-token`, Transit key `bikefax-pii`, KV secret `secret/bike-and-bids-backend`).
   - Keycloak runs on `http://localhost:8180` backed by PostgreSQL (`keycloak` DB) with realm `bike-and-bids` imported.
   - Dev Keycloak accounts (password `Password@123`): `buyer@bikeandbids.in`, `seller@bikeandbids.in`, `mechanic@bikeandbids.in`, `admin@bikeandbids.in`.

3. **Start the Spring Boot BFF backend (`dev` profile):**
   ```powershell
   cd backend
   $env:VAULT_TOKEN="dev-root-token"
   mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```
   *(Run offline unit tests without Vault via `mvn test`.)*

4. **Start the React + Vite frontend:**
   ```powershell
   cd frontend
   npm install
   npm run dev -- --host --port 5173
   ```

5. **Open & Verify:**
   - App: `http://localhost:5173` (proxies `/api`, `/oauth2`, `/login`, `/ws` to `:8080`)
   - API Health: `GET http://localhost:8080/api/v1/health`
   - Swagger UI: `http://localhost:8080/swagger-ui/index.html`
