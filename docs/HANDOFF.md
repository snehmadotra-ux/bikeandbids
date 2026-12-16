# Bike & Bids — Session Handoff

> **Project Root:** `C:\myFiles\bikeandbids`  
> **For the incoming agent:** Read this file and [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) before taking action.

---

## 1. Product & Architecture Decisions

1. **Core Model — Asset-Light High-Trust 2-Wheeler Marketplace:**
   * **Hybrid Selling Modes:** Timed Auctions (Cars & Bids style: server UTC clock, 2-minute anti-sniping soft-close, row-locked bidding, public Q&A) for enthusiast/200cc+ bikes + Fixed Price / Negotiated Offers for everyday commuters.
   * **Mechanic-Assisted Delivery Inspection (Replaces Spinny Inventory & Heavy Full-Price Escrow):**
     * Seller keeps possession of the bike until sale.
     * Buyer pays only a small upfront **Inspection Booking Fee**.
     * At handover, a certified partner mechanic runs a 24+ point checklist (cold start, smoke, frame/forks, odometer wear, chassis/engine match) and returns `GREEN`, `YELLOW` (with fair repair deduction), or `RED` (walk-away). Buyer pays seller directly on approval.
2. **India Vehicle History ("BikeFax") & Strict DPDPA Isolation:**
   * Direct MoRTH/Vahan portal APIs are restricted, so seller verification uses **consent-pulled DigiLocker / API Setu (OAuth2 RC)** + **B2B eChallan/hypothecation/blacklist lookup** (backed by `MockVehicleDataClient` in `dev` profile).
   * **Strict Privacy Rule:** Raw RC PII (`reg_number_enc`, `chassis_number_enc`, `engine_number_enc`, `rc_owner_name_enc`) is encrypted with **HashiCorp Vault Transit** (`vault:v1:...` ciphertexts in `VARCHAR(512)`) and is **NEVER exposed publicly or to buyers**. Public listings only show derived non-PII trust badges (`rc_verified`, `is_hypothecated`, `is_blacklisted`, `insurance_active`, `pending_challan_count`).
   * **Mechanic-Only Dossier Access:** Full decrypted RC/chassis/engine/challan details unlock **only** for the specific `MECHANIC` assigned to an active `DeliveryBooking` (`MECHANIC_ASSIGNED` or `INSPECTION_LIVE`), logged in `verification_access_logs`.
3. **Auth, Secrets & Windows Option A (No Docker / No WSL2):**
   * **Identity:** Keycloak (OIDC on `http://localhost:8180`, realm `bike-and-bids`), Spring Boot configured as an OAuth2 Resource Server (`NimbusJwtDecoder` via `jwk-set-uri` + issuer validator), JIT-syncing `keycloak_sub` into MySQL `users`.
   * **Secrets & Encryption:** HashiCorp Vault (`http://127.0.0.1:8200`) for KV v2 config + Transit encryption (`bikefax-pii`), with a `local` AES-256-GCM fallback (`PII_ENCRYPTION_MODE=local`) for offline unit tests.
   * **OS / Tooling Choice:** **Option A (Native Windows)** — no Docker or WSL2.

---

## 2. Important User Constraints (Read Carefully!)

* **Verify installed tools FIRST before writing/running setup scripts** (`mise ls`, `scoop list`, `where.exe java mvn mysql vault`, `Test-Path C:\keycloak\bin\kc.bat`).
* **Java is already installed — DO NOT duplicate JDK downloads.** An earlier `.mise.toml` with `java = "21"` triggered a duplicate 205 MB download when the user ran `java -version` (user `Ctrl+C`'d it). `.mise.toml` has since been stripped down to only `vault = "latest"`.
* **Keep setup friction low** and rely directly on `mise` / existing system tools.

---

## 3. Current Workspace Inventory (Not Yet Compiled or Run)

> [!IMPORTANT]
> The previous chat could not run any terminal commands because it was bound to a non-existent folder (`c:\My files\myReact`). Nothing has been compiled, tested, or started yet.

### Files Created
* **Root & Docs:** `.mise.toml`, `.gitignore`, `README.md`, `docs/ARCHITECTURE.md`, `HANDOFF.md`
* **Infra (`infra/`):**
  * `infra/keycloak/bike-and-bids-realm.json` (realm `bike-and-bids`, roles `BUYER`/`SELLER`/`MECHANIC`/`ADMIN`, frontend PKCE client, dev users with password `Password@123`)
  * `infra/vault/setup-vault.ps1` (enables Transit `bikefax-pii` + KV `secret/bike-and-bids-backend`)
  * `infra/scripts/start-dev-infra.ps1` (auto-installs `vault` via `mise` if missing, auto-downloads Keycloak into `.tools/keycloak` if missing, starts both on `8200` and `8180`)
* **Backend (`backend/`) — Phase 1 Scaffold:**
  * `pom.xml` (Spring Boot `3.4.0`, Java `21`, Spring Cloud `2024.0.0`, OAuth2 Resource Server, Spring Cloud Vault Config, MySQL, Flyway, WebSockets, Validation, SpringDoc OpenAPI `2.7.0`)
  * `.env.example`, `src/main/resources/application.yml`, `application-dev.yml`, `application-prod.yml`
  * Flyway migrations `V1__init_auth_and_mechanics.sql` through `V7__init_checklist_templates.sql`
  * `BikeAndBidsApplication.java`
  * `config/`: `SecurityConfig.java`, `WebSocketConfig.java`, `OpenApiConfig.java`, `StorageConfig.java`
  * `common/`: `BaseEntity.java`, `ApiResponse.java`, `PagedResponse.java`, `TimeProvider.java`, `HealthController.java`, `GlobalExceptionHandler.java` + custom exceptions, `PiiEncryptionService.java`, `VaultTransitPiiEncryptionService.java`, `LocalAesPiiEncryptionService.java`, `PiiCipher.java`
  * `auth/`: `Role.java`, `User.java`, `UserRepository.java`, `KeycloakJwtAuthenticationConverter.java`, `AuthService.java`, `AuthController.java`, `UserProfileResponse.java`, `UpdateProfileRequest.java`
  * Tests: `PiiCipherTest.java`, `LocalAesPiiEncryptionServiceTest.java`, `VaultTransitPiiEncryptionServiceTest.java`, `KeycloakJwtAuthenticationConverterTest.java`, `AuthServiceTest.java`

### 8 Superseded Custom-JWT Stubs to Delete
These files were emptied with comments during the switch from custom JJWT to Keycloak so Maven compilation wouldn't break. Delete them immediately:
* `backend/src/main/java/com/bikeandbids/auth/security/JwtService.java`
* `backend/src/main/java/com/bikeandbids/auth/security/JwtAuthFilter.java`
* `backend/src/main/java/com/bikeandbids/auth/security/CustomUserDetailsService.java`
* `backend/src/main/java/com/bikeandbids/auth/security/UserPrincipal.java`
* `backend/src/main/java/com/bikeandbids/auth/dto/RegisterRequest.java`
* `backend/src/main/java/com/bikeandbids/auth/dto/LoginRequest.java`
* `backend/src/main/java/com/bikeandbids/auth/dto/AuthResponse.java`
* `backend/src/test/java/com/bikeandbids/auth/security/JwtServiceTest.java`

---

## 4. Immediate Next Steps in This Project Chat

1. **Check installed environment first** (`mise ls; scoop list; where.exe java mvn mysql vault; Test-Path C:\keycloak\bin\kc.bat`).
2. **Delete the 8 stubbed files** listed in Section 3.
3. **Compile & run Phase 1 unit tests** (`cd backend; mvn test`).
4. **Verify local MySQL + Flyway `V1–V7` + Vault + Keycloak** cleanly with minimal friction based on what step 1 finds.
5. **Proceed with Phases 2–4:**
   * **Phase 2:** `listing`, `vehiclehistory` (consent audit + `MockVehicleDataClient` + `MechanicDossierAccessGuard`), `auction` (`PESSIMISTIC_WRITE` + 2-min soft-close + STOMP `/topic/auctions/{id}` + `AuctionExpiryJob`), `offer`.
   * **Phase 3:** `inspection` (`DeliveryBooking`, `InspectionService`, 24-point checklist + chassis/RC match + `GREEN/YELLOW/RED` verdict engine), `payment` (`MockPaymentGateway`), `media`.
   * **Phase 4:** React + Vite + Tailwind CSS in `frontend/` wired to Keycloak PKCE, REST API, and STOMP WebSockets.
