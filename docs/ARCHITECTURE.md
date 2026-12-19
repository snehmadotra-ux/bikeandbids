# Bike & Bids — System Architecture & Java/Spring Boot Project Blueprint

> **Workspace:** `C:\myFiles\bikeandbids`  
> **Core Stack:** Java 21 + Spring Boot 3.4 (Maven) + PostgreSQL 19.x + Flyway + Keycloak 26 (Confidential OIDC BFF, backed by PostgreSQL) + HashiCorp Vault (KV v2 + Transit) + STOMP WebSockets + React 19 / TypeScript / Vite 6 / Tailwind CSS v4.

---

## 1. Architectural Vision: Asset-Light High-Trust Marketplace

Bike & Bids combines two complementary selling modes with a **certified on-delivery mechanic inspection** service so buyers get high trust without the platform holding vehicle inventory (Spinny model) or locking up full purchase amounts in payment escrow.

| Capability | Design Choice | Why It Matters |
| :--- | :--- | :--- |
| **Selling Modes** | **Hybrid** (Timed Auctions + Fixed Price/Offer) | Auctions fit enthusiast/200cc+ bikes; Fixed Price/Offers fit daily commuters/scooters. |
| **Auction Fairness** | Server-authoritative UTC timers + **2-minute soft-close** | Prevents last-second sniping and keeps all clients synchronized via WebSockets. |
| **Identity & Auth** | **BFF OAuth2 (`HttpOnly` Session Cookie + CSRF) via Spring Boot -> Keycloak** | Spring Boot acts as a confidential OAuth2 Client (secret stored in HashiCorp Vault); tokens stay server-side out of browser JS; also supports Bearer JWTs for non-browser clients. |
| **Vehicle History ("BikeFax")** | **Consent-pulled DigiLocker RC + B2B eChallan APIs (Vault Transit + Mechanic-Only PII)** | Encrypted via HashiCorp Vault Transit (`vault:v1:...`); raw RC/chassis/owner PII is **only visible to the assigned delivery mechanic**; public listings show non-PII badges only. |
| **Physical Trust Layer** | **Mechanic-Assisted Delivery Inspection** | Mechanic checks engine, frame, odo tamper, and docs live at handover before buyer pays seller directly. |
| **Upfront Commitment** | Small **Inspection Booking Fee** (only fee platform collects upfront) | Covers mechanic dispatch, filters out non-serious buyers, avoids heavy escrow compliance. |

---

## 2. High-Level System Architecture

```mermaid
flowchart LR
    subgraph Clients["Client Apps (React + Vite)"]
        Buyer["Buyer / Bidder UI"]
        Seller["Seller Dashboard"]
        Mechanic["Mechanic Inspection PWA"]
    end

    subgraph Backend["Spring Boot 3.4 Modular Monolith (Java 21)"]
        API["REST Controllers (/api/v1)"]
        WS["STOMP WebSocket Broker (/ws)"]
        Security["BFF OAuth2 Login + Resource Server (Keycloak)"]
        AuctionSvc["Auction Engine (Pessimistic Lock + Soft-Close)"]
        HistorySvc["Vehicle History & Consent Service"]
        InspSvc["Delivery & Inspection Service"]
        OfferSvc["Listing & Offer Service"]
        Scheduler["Auction Expiry Scheduler"]
    end

    subgraph Data["Data & Security Infrastructure"]
        Postgres[("PostgreSQL 19.x + Flyway")]
        Keycloak["Keycloak 26 (OIDC / Roles / MFA)"]
        Vault["HashiCorp Vault (KV v2 + Transit PII Engine)"]
        Storage["Media Storage (Local Dev / S3 Prod)"]
        Pay["Payment Adapter (Booking Fee)"]
        DigiLocker["API Setu / DigiLocker (OAuth2 RC Pull)"]
        ChallanAPI["B2B RegTech Aggregator (eChallan & Loan)"]
    end

    Buyer -->|"HttpOnly Cookie + X-XSRF-TOKEN"| API
    Seller -->|"HttpOnly Cookie + X-XSRF-TOKEN"| API
    Mechanic -->|"HttpOnly Cookie + X-XSRF-TOKEN"| API
    Buyer <-->|"Live Bids & Timers"| WS

    API --> Security
    Security -->|"Server-to-Server OAuth2 Code Exchange & JWKS"| Keycloak
    Backend -.->|"Boot Secrets (KV v2)"| Vault
    Security --> AuctionSvc
    Security --> HistorySvc
    Security --> InspSvc
    Security --> OfferSvc
    AuctionSvc -->|"After-Commit Event"| WS
    Scheduler --> AuctionSvc

    AuctionSvc --> Postgres
    HistorySvc --> Postgres
    HistorySvc -->|"Encrypt / Decrypt RC PII (Transit)"| Vault
    InspSvc --> Postgres
    OfferSvc --> Postgres
    OfferSvc --> Storage
    InspSvc --> Storage
    InspSvc --> Pay
    HistorySvc -->|"Seller Consent OAuth2"| DigiLocker
    HistorySvc -->|"Consent-Logged Hit"| ChallanAPI
```

### Why a Modular Monolith First?
* **Single ACID transaction boundary in PostgreSQL:** Updating a `bids` row, extending `auctions.ends_at`, and reading `bike_listings` happens inside one atomic database transaction.
* **Simple local execution:** One Spring Boot process + local PostgreSQL, Keycloak, and Vault instances, easy to manage with `mise`, Scoop, and Maven.
* **Clean module seams:** Packages are separated by domain (`auth`, `listing`, `vehiclehistory`, `auction`, `offer`, `inspection`, `payment`, `media`) so any domain can be extracted later if needed.

---

## 3. Project Directory Structure

Package-by-feature organization inside `C:\myFiles\bikeandbids`:

```text
C:\myFiles\bikeandbids\
├── .mise.toml                          # Declares repo-local Vault & Maven 3.9 (uses global Java & Node)
├── README.md
├── docs\ARCHITECTURE.md                # This architecture blueprint
├── infra\                              # Native Windows dev scripts, Vault setup & Keycloak realm
│   ├── keycloak\bike-and-bids-realm.json
│   ├── vault\
│   │   ├── bike-and-bids-policy.hcl    # Least-privilege Vault ACL policy (Transit + KV read)
│   │   └── setup-vault.ps1             # Enables Transit (bikefax-pii), KV v2, and loads policy
│   └── scripts\start-dev-infra.ps1     # Idempotent launcher for Vault (-VaultOnly) + Keycloak
│
├── frontend\                           # React 19 + TypeScript + Vite 6 + Tailwind v4 SPA (Phase 4)
│   ├── package.json
│   ├── vite.config.ts                  # Single-origin proxy (/api, /oauth2, /login, /ws with xfwd)
│   └── src\
│       ├── lib\ (api.ts, auth.tsx, format.ts, ws.ts)   # HttpOnly cookie + X-XSRF-TOKEN client & STOMP
│       ├── components\ (Navbar, ListingCard, CountdownBadge, BikePlaceholder, TrustScorecard, InspectionReportView)
│       ├── pages\ (ExplorePage, ListingDetailPage, SellPage, BookingsPage, MechanicPage)
│       └── types\api.ts
│
└── backend\                            # Spring Boot 3.4 + Java 21 + Maven
    ├── pom.xml
    ├── .env.example
    └── src\
        ├── main\
        │   ├── java\com\bikeandbids\
        │   │   ├── BikeAndBidsApplication.java
        │   │   │
        │   │   ├── config\
        │   │   │   ├── SecurityConfig.java          # BFF OAuth2 Login + Resource Server + SPA CSRF
        │   │   │   ├── WebSocketConfig.java         # STOMP /ws endpoint + /topic broker
        │   │   │   ├── StorageConfig.java           # Local / S3 media properties
        │   │   │   └── OpenApiConfig.java           # Swagger UI (/swagger-ui.html)
        │   │   │
        │   │   ├── common\
        │   │   │   ├── controller\HealthController.java
        │   │   │   ├── model\BaseEntity.java        # @MappedSuperclass (id, createdAt, updatedAt)
        │   │   │   ├── dto\ApiResponse.java         # Uniform response envelope
        │   │   │   ├── dto\PagedResponse.java
        │   │   │   ├── security\
        │   │   │   │   ├── PiiEncryptionService.java
        │   │   │   │   ├── VaultTransitPiiEncryptionService.java  # Primary Vault Transit adapter
        │   │   │   │   ├── LocalAesPiiEncryptionService.java      # Offline test fallback (mode=local)
        │   │   │   │   └── PiiCipher.java                         # JDK AES-256-GCM helper for local mode
        │   │   │   ├── exception\
        │   │   │   │   ├── GlobalExceptionHandler.java
        │   │   │   │   ├── BusinessRuleException.java
        │   │   │   │   ├── ResourceNotFoundException.java
        │   │   │   │   ├── ForbiddenAccessException.java
        │   │   │   │   └── ConflictException.java
        │   │   │   └── util\TimeProvider.java       # Clock abstraction for testable auction timers
        │   │   │
        │   │   ├── auth\
        │   │   │   ├── controller\AuthController.java      # /auth/{session,login,register,logout,me}
        │   │   │   ├── service\AuthService.java            # OidcUser/Jwt JIT sync & email-verified sub rebind
        │   │   │   ├── security\ (KeycloakOidcUserService, KeycloakJwtAuthenticationConverter, SpaCsrfTokenRequestHandler, CsrfCookieFilter)
        │   │   │   ├── model\ (User, Role)                 # BUYER, SELLER, MECHANIC, ADMIN
        │   │   │   ├── repository\UserRepository.java
        │   │   │   └── dto\ (AuthSessionResponse, UserProfileResponse, UpdateProfileRequest)
        │   │   │
        │   │   ├── listing\                         # Phase 2
        │   │   │   ├── controller\ (ListingController, CommentController)
        │   │   │   ├── service\ (ListingService, ListingSearchSpec)
        │   │   │   ├── model\ (BikeListing, ListingMedia, ListingComment, MediaType, SaleType, ListingStatus)
        │   │   │   ├── repository\...
        │   │   │   └── dto\...
        │   │   │
        │   │   ├── auction\                         # Phase 2
        │   │   │   ├── controller\AuctionController.java
        │   │   │   ├── ws\AuctionWsPublisher.java   # Publishes after-commit events to /topic/auctions/{id}
        │   │   │   ├── service\ (AuctionService, BidService)
        │   │   │   ├── scheduler\AuctionExpiryJob.java
        │   │   │   ├── event\BidPlacedEvent.java
        │   │   │   ├── model\ (Auction, AuctionStatus, Bid)
        │   │   │   ├── repository\ (AuctionRepository, BidRepository)
        │   │   │   └── dto\...
        │   │   │
        │   │   ├── offer\                           # Phase 2
        │   │   │   ├── controller\OfferController.java
        │   │   │   ├── service\OfferService.java
        │   │   │   ├── model\ (Offer, OfferStatus)  # Negotiated offers for FIXED_PRICE bikes
        │   │   │   ├── repository\OfferRepository.java
        │   │   │   └── dto\...
        │   │   │
        │   │   ├── vehiclehistory\                  # Phase 2
        │   │   │   ├── controller\VehicleHistoryController.java
        │   │   │   ├── service\VehicleHistoryService.java
        │   │   │   ├── service\MechanicDossierAccessGuard.java # Assigned-mechanic & active-booking check
        │   │   │   ├── client\ (RcVerificationClient, ChallanLookupClient, DigiLockerApiSetuClient, AggregatorChallanClient, MockVehicleDataClient)
        │   │   │   ├── model\ (VehicleVerificationRecord, ChallanRecord, ConsentAuditLog, VerificationAccessLog)
        │   │   │   ├── repository\...
        │   │   │   └── dto\...
        │   │   │
        │   │   ├── inspection\                      # Phase 3
        │   │   │   ├── controller\ (BookingController, InspectionController, MechanicController)
        │   │   │   ├── service\ (BookingService, InspectionService, MechanicService)
        │   │   │   ├── model\ (MechanicProfile, DeliveryBooking, BookingStatus, InspectionReport, InspectionItem, InspectionChecklistTemplate, CheckStatus, InspectionVerdict)
        │   │   │   ├── repository\...
        │   │   │   └── dto\...
        │   │   │
        │   │   ├── payment\                         # Phase 3
        │   │   │   ├── service\BookingPaymentService.java
        │   │   │   ├── gateway\ (PaymentGateway, MockPaymentGateway, LivePaymentGateway)
        │   │   │   ├── model\ (BookingFeePayment, PaymentStatus)
        │   │   │   └── repository\BookingFeePaymentRepository.java
        │   │   │
        │   │   └── media\                           # Phase 2/3
        │   │       ├── controller\MediaController.java
        │   │       └── service\ (MediaStorageService, LocalMediaStorageService)
        │   │
        │   └── resources\
        │       ├── application.yml
        │       ├── application-dev.yml
        │       ├── application-prod.yml
        │       └── db\migration\                    # Flyway SQL migrations (source of truth)
        │           ├── V1__init_auth_and_mechanics.sql
        │           ├── V2__init_listings_media_comments.sql
        │           ├── V3__init_auctions_and_bids.sql
        │           ├── V4__init_offers.sql
        │           ├── V5__init_vehicle_history_and_consent.sql
        │           ├── V6__init_delivery_and_inspections.sql
        │           └── V7__init_checklist_templates.sql
        │
        └── test\java\com\bikeandbids\
            ├── auth\ (AuthServiceTest, KeycloakJwtAuthenticationConverterTest)
            ├── auction\service\BidServiceTest.java
            ├── common\security\ (PiiCipherTest, LocalAesPiiEncryptionServiceTest, VaultTransitPiiEncryptionServiceTest)
            ├── inspection\service\InspectionServiceTest.java
            └── vehiclehistory\service\ (MechanicDossierAccessGuardTest, VehicleHistoryServiceTest)
```

> **Why Flyway (`db/migration/`) instead of `spring.jpa.hibernate.ddl-auto=update`?**  
> Keep `ddl-auto: validate` in Spring Boot and let Flyway manage all PostgreSQL schemas, `DECIMAL(12,2)` money columns, UTC `TIMESTAMPTZ(3)` precision, and composite indexes explicitly.

---

## 4. PostgreSQL 19.x Database Design

### Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| MECHANIC_PROFILES : "has profile"
    USERS ||--o{ BIKE_LISTINGS : "sells"
    BIKE_LISTINGS ||--o{ LISTING_MEDIA : "contains"
    BIKE_LISTINGS ||--o{ LISTING_COMMENTS : "has Q&A"
    BIKE_LISTINGS ||--o| AUCTIONS : "runs as"
    BIKE_LISTINGS ||--o{ OFFERS : "receives"
    BIKE_LISTINGS ||--o| VEHICLE_VERIFICATION_RECORDS : "verified by"
    VEHICLE_VERIFICATION_RECORDS ||--o{ CHALLAN_RECORDS : "lists"
    USERS ||--o{ CONSENT_AUDIT_LOGS : "grants"
    BIKE_LISTINGS ||--o{ CONSENT_AUDIT_LOGS : "scoped to"
    DELIVERY_BOOKINGS ||--o{ VERIFICATION_ACCESS_LOGS : "authorizes"
    VEHICLE_VERIFICATION_RECORDS ||--o{ VERIFICATION_ACCESS_LOGS : "audited via"
    AUCTIONS ||--o{ BIDS : "collects"
    USERS ||--o{ BIDS : "places"
    USERS ||--o{ OFFERS : "submits"
    BIKE_LISTINGS ||--o{ DELIVERY_BOOKINGS : "scheduled for"
    USERS ||--o{ DELIVERY_BOOKINGS : "books as buyer"
    MECHANIC_PROFILES ||--o{ DELIVERY_BOOKINGS : "assigned to"
    DELIVERY_BOOKINGS ||--o| BOOKING_FEE_PAYMENTS : "paid via"
    DELIVERY_BOOKINGS ||--o| INSPECTION_REPORTS : "produces"
    INSPECTION_REPORTS ||--o{ INSPECTION_ITEMS : "details"

    USERS {
        bigint id PK
        varchar keycloak_sub
        varchar full_name
        varchar email
        varchar phone
        varchar role
        varchar city
        boolean is_verified
    }

    MECHANIC_PROFILES {
        bigint id PK
        bigint user_id FK
        varchar service_city
        varchar specialization
        decimal rating
        int completed_inspections
        boolean is_available
    }

    BIKE_LISTINGS {
        bigint id PK
        bigint seller_id FK
        varchar sale_type
        varchar brand
        varchar model
        varchar variant
        int model_year
        int displacement_cc
        int odometer_km
        int owner_count
        varchar city
        varchar registration_state
        boolean has_hypothecation
        decimal asking_price
        varchar status
    }

    LISTING_MEDIA {
        bigint id PK
        bigint listing_id FK
        varchar media_type
        varchar url
        int sort_order
    }

    LISTING_COMMENTS {
        bigint id PK
        bigint listing_id FK
        bigint author_id FK
        bigint parent_id
        text body
        datetime created_at
    }

    VEHICLE_VERIFICATION_RECORDS {
        bigint id PK
        bigint listing_id FK
        varchar source_type
        varchar reg_number_enc
        varchar chassis_number_enc
        varchar engine_number_enc
        varchar rc_owner_name_enc
        varchar financer_name
        boolean rc_verified
        boolean is_hypothecated
        boolean is_blacklisted
        boolean insurance_active
        boolean puc_active
        int pending_challan_count
        decimal pending_challan_total
        datetime fetched_at
    }

    CHALLAN_RECORDS {
        bigint id PK
        bigint verification_id FK
        varchar challan_number
        varchar offense_summary
        decimal fine_amount
        varchar challan_status
        datetime issued_at
    }

    CONSENT_AUDIT_LOGS {
        bigint id PK
        bigint user_id FK
        bigint listing_id FK
        varchar provider
        varchar consent_purpose
        varchar scope_granted
        varchar oauth_state
        boolean is_revoked
        datetime consented_at
        datetime revoked_at
    }

    VERIFICATION_ACCESS_LOGS {
        bigint id PK
        bigint verification_id FK
        bigint booking_id FK
        bigint mechanic_user_id FK
        varchar access_purpose
        datetime accessed_at
    }

    AUCTIONS {
        bigint id PK
        bigint listing_id FK
        decimal starting_price
        decimal reserve_price
        decimal current_high_bid
        bigint high_bidder_id FK
        decimal min_increment
        datetime starts_at
        datetime ends_at
        datetime original_ends_at
        int extension_count
        varchar status
    }

    BIDS {
        bigint id PK
        bigint auction_id FK
        bigint bidder_id FK
        decimal amount
        datetime placed_at
        boolean is_winning
    }

    OFFERS {
        bigint id PK
        bigint listing_id FK
        bigint buyer_id FK
        decimal offer_amount
        varchar message
        varchar status
        datetime expires_at
    }

    DELIVERY_BOOKINGS {
        bigint id PK
        bigint listing_id FK
        bigint buyer_id FK
        bigint seller_id FK
        bigint mechanic_id FK
        decimal agreed_price
        decimal booking_fee
        varchar meetup_address
        datetime scheduled_at
        varchar status
    }

    BOOKING_FEE_PAYMENTS {
        bigint id PK
        bigint booking_id FK
        decimal amount
        varchar gateway_ref
        varchar status
        datetime paid_at
    }

    INSPECTION_REPORTS {
        bigint id PK
        bigint booking_id FK
        int engine_score
        int frame_score
        int electrical_score
        boolean rc_chassis_matched
        boolean odo_tamper_flag
        decimal pending_challans
        decimal repair_deduction
        varchar verdict
        datetime completed_at
    }

    INSPECTION_ITEMS {
        bigint id PK
        bigint report_id FK
        varchar category
        varchar item_name
        varchar check_status
        decimal repair_estimate
        varchar photo_url
    }
```

### Critical PostgreSQL & Privacy Conventions
1. **Monetary Types:** `DECIMAL(12, 2)` for all prices, bids, booking fees, challans, and repair deductions—never `FLOAT` or `DOUBLE`.
2. **Timestamps:** `TIMESTAMPTZ(3)` in UTC for `starts_at`, `ends_at`, `placed_at`, `consented_at`, and `accessed_at` so sub-second bid ordering and audit trails are deterministic.
3. **DPDPA Strict Isolation (Vault Transit + Mechanic-Only Access):**
   * Sensitive RC attributes (`reg_number_enc`, `chassis_number_enc`, `engine_number_enc`, `rc_owner_name_enc`) are encrypted via **HashiCorp Vault Transit Engine** (`vault:v1:...` ciphertexts in `VARCHAR(512)` columns) so encryption keys never enter Spring Boot memory, and are **never returned on public listing or buyer endpoints**.
   * Public listings expose only **non-PII derived trust flags** (`rc_verified`, `is_hypothecated`, `is_blacklisted`, `insurance_active`, `pending_challan_count`).
   * Full RC & challan verification dossiers unlock **only for the specific `MECHANIC` assigned to an active `DeliveryBooking`** (`status IN ('MECHANIC_ASSIGNED', 'INSPECTION_LIVE')`), automatically expire after handover/cancellation, and every read is logged in both `verification_access_logs` and Vault's audit log.
4. **Key Indexes:**
   * `idx_auctions_status_ends_at` on `auctions(status, ends_at)` — speeds up "Ending Soonest" feeds and the expiry scheduler.
   * `idx_bids_auction_amount` on `bids(auction_id, amount DESC)` — fast bid-history lookup.
   * `idx_listings_filter` on `bike_listings(status, sale_type, city, brand, asking_price)` — fast catalog filtering.
   * `idx_consent_user_listing` on `consent_audit_logs(user_id, listing_id, consented_at)` — fast compliance & revocation verification.
   * `idx_access_booking_mechanic` on `verification_access_logs(booking_id, mechanic_user_id, accessed_at)` — fast mechanic access audit trail.

---

## 5. Core Workflows & Concurrency Design

### A. Concurrency-Safe Live Bidding & Anti-Sniping Soft-Close

When two buyers place bids at the exact same instant, PostgreSQL serializes updates on that specific auction row using **pessimistic row-level locking** (`SELECT ... FOR UPDATE`), and WebSocket broadcasts fire **only after DB commit** so viewers never see rolled-back bids.

```mermaid
sequenceDiagram
    actor B1 as Buyer A
    participant API as AuctionController
    participant SVC as BidService (@Transactional)
    participant DB as PostgreSQL
    participant WS as AuctionWsPublisher

    B1->>API: POST /api/v1/auctions/{id}/bids {amount}
    API->>SVC: placeBid(auctionId, userId, amount)
    SVC->>DB: SELECT * FROM auctions WHERE id = ? FOR UPDATE
    DB-->>SVC: Locked Auction Row
    SVC->>SVC: Validate LIVE, now < endsAt, bidder != seller, amount >= minBid
    alt Within final 2 minutes of endsAt
        SVC->>SVC: Extend endsAt = now + 2 minutes (soft-close)
    end
    SVC->>DB: INSERT INTO bids & UPDATE auctions.current_high_bid
    SVC->>SVC: Publish BidPlacedEvent (Spring ApplicationEvent)
    DB-->>SVC: COMMIT Transaction
    SVC-->>WS: @TransactionalEventListener(AFTER_COMMIT)
    WS-->>B1: Broadcast updated bid & endsAt to /topic/auctions/{id}
    API-->>B1: 201 Created (BidResponse + ServerTime)
```

### B. Mechanic-Assisted Delivery Inspection State Machine

```mermaid
stateDiagram-v2
    [*] --> PRICE_AGREED : Auction Won or Offer Accepted
    PRICE_AGREED --> BOOKING_FEE_PAID : Buyer pays inspection fee
    BOOKING_FEE_PAID --> MECHANIC_ASSIGNED : Partner mechanic claims slot
    MECHANIC_ASSIGNED --> INSPECTION_LIVE : Meetup started & checklist opened

    INSPECTION_LIVE --> VERDICT_GREEN : Bike matches listing & clean docs
    INSPECTION_LIVE --> VERDICT_YELLOW : Minor undisclosed wear + repair estimate
    INSPECTION_LIVE --> VERDICT_RED : Major defect / fake RC / odo tamper

    VERDICT_GREEN --> COMPLETED : Buyer pays seller directly (UPI/IMPS)
    VERDICT_YELLOW --> COMPLETED : Buyer & seller agree adjusted price
    VERDICT_YELLOW --> WALK_AWAY : Buyer declines repair adjustment
    VERDICT_RED --> CANCELLED_SELLER_FLAGGED : Buyer walks away safely (credit refunded)
```

---

## 6. India Vehicle History ("BikeFax"), Vault Transit & Keycloak Security

### Grounded Reality in India (What APIs Exist vs. What Is Restricted)

1. **Direct MoRTH / Vahan Portal APIs:** Core Vahan/Parivahan databases are **not open plug-and-play public APIs**. Commercial direct access under MoRTH's National Transport Repository (NTR) framework requires formal use-case vetting, security audits, PII masking, and **DPDPA** consent compliance.
2. **Path 1 — Seller Consent-Driven RC Pull via DigiLocker / API Setu (Vaulted, Mechanic-Only):**
   * Registered as a Requester on **API Setu** (`apisetu.gov.in`), the seller clicks **"Verify RC via DigiLocker for Inspection"**, authenticates on DigiLocker via OAuth 2.0, and consents to pull their digitally signed MoRTH **Vehicle Registration Certificate (RC)** solely for verification.
   * The backend encrypts the official RC details via **HashiCorp Vault Transit** (`reg_number_enc`, `chassis_number_enc`, `engine_number_enc`, `rc_owner_name_enc`). **Public buyers never see raw RC data**—only a `"DigiLocker RC Verified"` trust badge.
3. **Path 2 — eChallan, Hypothecation & Blacklist via Licensed B2B Aggregators:**
   * For automated **eChallan / traffic fine lookup**, **financier hypothecation status**, **blacklist status**, and **insurance/PUC validity**, licensed B2B RegTech aggregators (e.g., Surepass, Signzy, Perfios, Eko) are integrated with an auditable `consent: "Y"` flag and purpose.
4. **Mechanic-Only Physical Cross-Check (Closing India's "No Carfax" Gap):**
   * Only the **assigned mechanic** unlocks the decrypted dossier during `MECHANIC_ASSIGNED` / `INSPECTION_LIVE` to match physical chassis/engine stamps against the vaulted RC, verify seller identity/NOC/challans, and issue the `GREEN / YELLOW / RED` verdict.

### Seller-Consented RC Pull & Mechanic-Only Dossier Access Sequence

```mermaid
sequenceDiagram
    actor Seller
    actor Mechanic
    participant UI as Seller / Mechanic App
    participant API as VehicleHistoryController
    participant GUARD as MechanicDossierAccessGuard
    participant VAULT as HashiCorp Vault (Transit)
    participant DB as PostgreSQL (Ciphertexts & Audit)
    participant DL as DigiLocker / API Setu
    participant AGG as B2B eChallan Aggregator

    Seller->>UI: Click "Verify RC for Delivery Check" + Consent
    UI->>API: POST /api/v1/listings/{id}/verification/digilocker/start
    API->>DB: Log CONSENT_AUDIT_LOGS & generate OAuth state
    API-->>UI: Redirect to DigiLocker Consent Screen
    Seller->>DL: Authenticate & Approve RC Share
    DL-->>API: Callback ?code=...&state=...
    API->>DL: Exchange Code -> Fetch Signed RC XML/JSON
    API->>AGG: POST /comprehensive-check (regNo, consent="Y")
    AGG-->>API: Hypothecation, Insurance, Blacklist, eChallans
    API->>VAULT: POST /v1/transit/encrypt/bikefax-pii
    VAULT-->>API: vault:v1:... ciphertexts (keys never leave Vault)
    API->>DB: Save ciphertexts & derived non-PII flags in VEHICLE_VERIFICATION_RECORDS
    Note over UI,DB: Public listing only exposes non-PII badges (rc_verified, hypothecation, challan count)

    Note over Mechanic,DB: At Delivery Meetup (Booking status = MECHANIC_ASSIGNED / INSPECTION_LIVE)
    Mechanic->>API: GET /api/v1/bookings/{bookingId}/verification-dossier
    API->>GUARD: Assert currentUser == assignedMechanic AND active inspection window
    GUARD->>DB: Insert VERIFICATION_ACCESS_LOGS
    GUARD->>VAULT: POST /v1/transit/decrypt/bikefax-pii
    VAULT-->>GUARD: Plaintext RC, Chassis, Engine, Owner Name
    API-->>Mechanic: Return Chassis, Engine, Reg No, Owner Name & Challans for physical check
```

### HashiCorp Vault Architecture (KV v2 + Transit)

| Engine / Path | Purpose | Dev Setup (`setup-vault.ps1`) | Production Policy & Controls |
| :--- | :--- | :--- | :--- |
| **`transit/keys/bikefax-pii`** | Encryption-as-a-Service (`aes256-gcm96`) for RC, chassis, engine, and owner name | Enabled in dev mode (`VaultTransitPiiEncryptionService`); offline fallback via `PII_ENCRYPTION_MODE=local` (`LocalAesPiiEncryptionService`) | Least-privilege ACL policy ([`bike-and-bids-policy.hcl`](../infra/vault/bike-and-bids-policy.hcl)) allowing `update` only on `transit/encrypt/bikefax-pii` and `transit/decrypt/bikefax-pii`; supports zero-downtime key rotation (`vault:v1:` -> `vault:v2:`) |
| **`secret/bike-and-bids-backend`** | Confidential OAuth2 `client-secret` + external API secrets (`spring.security.oauth2.client.registration.keycloak.client-secret`, `app.verification.*`) | Seeded by `infra\vault\setup-vault.ps1` (`dev-keycloak-bff-secret`); read via `spring.config.import=optional:vault://` | Spring Cloud Vault with `fail-fast: true` (`application-prod.yml`), AppRole or K8s/cloud IAM auth instead of static root token |
| **`sys/audit`** | Tamper-evident cryptographic audit log of every Transit decrypt call | Dev server in-memory console/stdout | File/syslog audit backend shipped to SIEM alongside PostgreSQL `verification_access_logs` |

### Keycloak BFF Auth Architecture (Zero Tokens in Browser JS)
* **Realm:** `bike-and-bids` (`infra/keycloak/bike-and-bids-realm.json`) with realm roles `BUYER`, `SELLER`, `MECHANIC`, `ADMIN`.
* **Confidential BFF Client:** `bike-and-bids-backend` runs as a confidential OAuth2 client (`spring-boot-starter-oauth2-client`, Authorization Code + PKCE S256) with its `client-secret` stored in **HashiCorp Vault KV** (`secret/bike-and-bids-backend`). React never loads `keycloak-js` or touches tokens.
* **Cookie, Proxy & CSRF Mechanics:** Vite proxies `/api`, `/oauth2`, `/login`, and `/ws` with `xfwd: true` while Spring Boot sets `server.forward-headers-strategy: framework`, keeping OAuth2 redirects on the single origin (`http://localhost:5173`). State is carried in an `HttpOnly; SameSite=Lax` `JSESSIONID` cookie; mutations from the SPA send `X-XSRF-TOKEN` from the `XSRF-TOKEN` cookie (`CookieCsrfTokenRepository.withHttpOnlyFalse()`, `SpaCsrfTokenRequestHandler`, `CsrfCookieFilter`), while Bearer JWT API callers skip CSRF. `POST /api/v1/auth/logout` clears the Spring session and returns Keycloak's RP-initiated logout URL.
* **User Sync & Role Mapping:** `KeycloakOidcUserService` (for BFF sessions) and `KeycloakJwtAuthenticationConverter` (for Bearer JWTs) map `realm_access.roles` to `ROLE_*` authorities. `AuthService` JIT-syncs Keycloak's `sub` claim into `users.keycloak_sub` and rebinds `keycloak_sub` via verified email (`User.rebindKeycloakSub`) if realm users are re-seeded.

---

## 7. REST API & WebSocket Contract

| Module | Endpoint / Channel | Purpose | Auth Role |
| :--- | :--- | :--- | :--- |
| **Health** | `GET /api/v1/health` | Application health check | Public |
| **BFF Auth** | `GET /api/v1/auth/session`, `GET /api/v1/auth/login`, `GET /api/v1/auth/register`, `POST /api/v1/auth/logout` | Inspect session status, start Keycloak OAuth2 login/registration, clear session & return RP-logout URL | Public / BFF Session |
| **User Profile** | `GET/PATCH /api/v1/auth/me` | Fetch or update JIT-synced user profile in PostgreSQL | Authenticated |
| **Listings** | `GET /api/v1/listings`, `GET /api/v1/listings/{id}` | Paginated search & full listing details (**non-PII trust badges only**) | Public |
| **Listings** | `POST /api/v1/listings`, `PATCH /api/v1/listings/{id}`, `POST /api/v1/listings/{id}/publish`, `GET /api/v1/listings/mine`, `POST /api/v1/listings/{id}/media` | Create, edit, publish, attach media, view seller inventory | `SELLER` |
| **Media** | `POST /api/v1/media/upload`, `GET /api/v1/media/{folder}/{filename}` | Upload & serve local photos/videos | `SELLER`/`MECHANIC` (Upload), Public (GET) |
| **Vehicle History** | `POST /api/v1/listings/{id}/verification/digilocker/start` | Log seller consent & start DigiLocker RC OAuth flow | `SELLER` |
| **Vehicle History** | `GET /api/v1/auth/digilocker/callback` | Exchange single-use OAuth state, Vault-Transit-encrypt & store RC + eChallan snapshot | OAuth State |
| **Vehicle History** | `GET /api/v1/listings/{id}/verification`, `DELETE /api/v1/listings/{id}/verification` | Read non-PII trust badges (Public); revoke consent & purge PII (`SELLER`) | Public / `SELLER` |
| **Vehicle History** | `GET /api/v1/bookings/{bookingId}/verification-dossier` | Decrypt & read RC/chassis/engine/challans (active booking only, audit-logged) | `MECHANIC` (Assigned Only) |
| **Q&A** | `GET /api/v1/listings/{id}/comments`, `POST /api/v1/listings/{id}/comments` | Public Q&A thread / post buyer question or seller reply | Public / Authenticated |
| **Auctions** | `POST /api/v1/listings/{id}/auction`, `GET /api/v1/auctions/{id}`, `POST /api/v1/auctions/{id}/bids`, `GET /api/v1/auctions/{id}/bids` | Configure auction, place row-locked soft-close bid, view bid history | `SELLER` / `BUYER` / Public |
| **Live Feed** | `WS /ws` -> `/topic/auctions/{id}` | Real-time after-commit bid updates & timer extensions | Public Subscribe |
| **Offers** | `POST/GET /api/v1/listings/{id}/offers`, `POST /api/v1/offers/{id}/respond`, `POST /api/v1/offers/{id}/withdraw` | Submit, list, accept/counter/reject, or withdraw offer on Fixed-Price bike | `BUYER` / `SELLER` |
| **Mechanics** | `GET /api/v1/mechanics`, `GET/PUT /api/v1/mechanics/me` | List available mechanics / manage mechanic profile | Authenticated / `MECHANIC` |
| **Delivery** | `POST /api/v1/bookings`, `GET /api/v1/bookings/mine`, `GET /api/v1/bookings/open-slots`, `POST /api/v1/bookings/{id}/pay-fee`, `POST /api/v1/bookings/{id}/assign-mechanic`, `POST /api/v1/bookings/{id}/start-inspection` | Create booking, pay booking fee, claim/assign mechanic, start inspection | `BUYER` / `MECHANIC` |
| **Inspection** | `GET /api/v1/inspections/checklist-templates`, `POST/GET /api/v1/bookings/{id}/inspection`, `POST /api/v1/bookings/{id}/complete` | Fetch 24-point template, submit checklist + verdict engine, finalize/walk away | Public / `MECHANIC` / `BUYER` |

---

## 8. Local Development Configuration (WSL2 Docker Compose)

Shared WSL2 Docker Compose stack (`c:\Coding Platfrom\infra\docker-compose.yml`, final ports set in `c:\Coding Platfrom\infra\.env`):

* **PostgreSQL 17 (`coding-postgres`, `:5432`):** Shared instance with isolated database `bike_and_bids` (`postgres`/`postgres`, leaving `openhands_poc` isolated). Flyway runs `V1__`..`V7__` on boot.
* **HashiCorp Vault 1.18 (`coding-vault`, `:8200`):** Dev mode for local staging (switch to file/raft storage before real secrets). [`infra/vault/setup-vault.ps1`](../infra/vault/setup-vault.ps1) enables `transit` (`bikefax-pii`), seeds `secret/bike-and-bids-backend`, and loads [`infra/vault/bike-and-bids-policy.hcl`](../infra/vault/bike-and-bids-policy.hcl) without touching `coding-platform/`.
* **Keycloak 26.0 (`coding-keycloak`, `:8180`):** Imports [`infra/keycloak/bike-and-bids-realm.json`](../infra/keycloak/bike-and-bids-realm.json) as an isolated realm alongside `coding-platform`.
* **WSL2 Keepalive:** `C:\Users\Sneha\.wslconfig` sets `memory=2500MB`, `swap=4GB`, `guiApplications=false`, and `vmIdleTimeout=-1` so Docker Compose ports remain reachable without auto-shutdown.
* **Spring Boot Backend Container (`bike-and-bids-backend`, `:8080`):** Built via [`backend/Dockerfile`](../backend/Dockerfile) (multi-stage Maven → Temurin 21 JRE Alpine, non-root `app` user, `-Xmx320m`). Connects over `infra_default` Docker DNS (`postgres:5432`, `vault:8200`, `keycloak:8080` for token/userinfo/JWKS) with split-horizon `KEYCLOAK_AUTH_BASE_URI`/`KEYCLOAK_ISSUER_URI` (`http://localhost:8180/realms/bike-and-bids`).
* **Frontend Nginx Container (`bike-and-bids-frontend`, `:5173 -> 80`):** Built via [`frontend/Dockerfile`](../frontend/Dockerfile) (multi-stage Node 22 → Nginx 1.27 Alpine) using [`frontend/nginx.conf`](../frontend/nginx.conf) to serve `dist/` and reverse-proxy `/api`, `/oauth2`, `/login`, and `/ws` to `bike-and-bids-backend:8080` with `X-Forwarded-Host: $http_host` and `X-Forwarded-Proto: $scheme`.
* **Compose Entrypoint:** `wsl -e bash -c "cd /mnt/c/myFiles/bikeandbids && docker compose up -d --build"` (no Windows dev servers required).

---

## 9. Build Phases & Status

1. **Phase 1 — Backend Foundation & Security Infra (Complete):**
   * Maven POM (`Spring Boot 3.4`, `spring-boot-starter-oauth2-client` BFF + `spring-boot-starter-oauth2-resource-server`, `spring-cloud-starter-vault-config`, Flyway, PostgreSQL), `V1__`..`V7__` SQL schema, `SpaCsrfTokenRequestHandler`, `KeycloakOidcUserService`, `KeycloakJwtAuthenticationConverter`, `AuthController`/`AuthService`, and `VaultTransitPiiEncryptionService` + `LocalAesPiiEncryptionService`.
2. **Phase 2 — Core Marketplace, Vehicle History & Auction Engine (Complete):** `listing`, `vehiclehistory` (consent audit, Vault Transit encryption, DigiLocker/eChallan clients + mock, `MechanicDossierAccessGuard`), `auction` (`PESSIMISTIC_WRITE` + soft-close + STOMP WebSocket + `AuctionExpiryJob`), and `offer` APIs.
3. **Phase 3 — Mechanic Delivery, Payment & Inspection Module (Complete):** `media`, `payment` (`MockPaymentGateway`), `inspection` (`MechanicController`, `BookingController`, `InspectionController`, 24-point checklist + `GREEN/YELLOW/RED` verdict engine).
4. **Phase 4 — React Frontend (Complete):** Built React 19 + TypeScript + Vite 6 + Tailwind v4 SPA (`ExplorePage`, `ListingDetailPage`, `SellPage`, `BookingsPage`, `MechanicPage`) with zero browser JWTs (BFF `HttpOnly` cookie + `X-XSRF-TOKEN`), BikeWale-inspired filtering, Cars & Bids soft-close live bidding over STOMP, and Spinny-style BikeFax trust badges & 24-point inspection scorecard.
