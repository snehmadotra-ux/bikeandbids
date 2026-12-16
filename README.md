# Bike & Bids

Asset-light two-wheeler marketplace combining curated timed auctions and fixed-price offers with consent-pulled RC/eChallan verification (encrypted with HashiCorp Vault Transit and restricted exclusively to the assigned delivery mechanic) and on-delivery physical inspection.

## Project Structure

- `backend/` — Spring Boot 3.4 (Java 21, Maven, MySQL 8, Flyway, OAuth2 Resource Server, Spring Cloud Vault, STOMP WebSockets)
- `infra/` — Native Windows scripts for HashiCorp Vault (`mise`) and Keycloak (`kc.bat`) plus pre-configured realm JSON
- `frontend/` — React + Vite + Tailwind CSS (Phase 4)
- `docs/ARCHITECTURE.md` — System architecture, privacy model, and module layout

## Prerequisites (Native Windows — Option A)

- Java 21 (your existing system/global `mise` JDK)
- MySQL 8+ / 26.x running locally (Scoop `mysql`)
- `mise` (provides HashiCorp Vault & Maven 3.9 via `.mise.toml`)

## Local Setup & Run

1. **Start MySQL (if not already running) and verify the `bike_and_bids` database:**
   ```powershell
   # If using Scoop's MySQL in a dedicated terminal:
   mysqld --standalone
   ```
   ```sql
   CREATE DATABASE IF NOT EXISTS bike_and_bids
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```

2. **Start Vault + Keycloak (one command, uses `mise` Vault & `.tools\keycloak`):**
   ```powershell
   .\infra\scripts\start-dev-infra.ps1
   ```
   *(Pass `-VaultOnly` to start only HashiCorp Vault.)*
   - Vault runs on `http://127.0.0.1:8200` (dev token `dev-root-token`, Transit key `bikefax-pii`).
   - Keycloak runs on `http://localhost:8180` with realm `bike-and-bids` imported.
   - Dev Keycloak test users (password `Password@123`): `buyer@bikeandbids.in`, `seller@bikeandbids.in`, `mechanic@bikeandbids.in`, `admin@bikeandbids.in`.

3. **Run the Spring Boot backend (`dev` profile):**
   ```powershell
   cd backend
   $env:VAULT_TOKEN="dev-root-token"
   mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```
   *(To run unit/offline tests without Vault running, set `PII_ENCRYPTION_MODE=local` and `SPRING_CLOUD_VAULT_ENABLED=false`.)*

4. **Verify endpoints:**
   - Health: `GET http://localhost:8080/api/v1/health`
   - Swagger UI: `http://localhost:8080/swagger-ui/index.html`
