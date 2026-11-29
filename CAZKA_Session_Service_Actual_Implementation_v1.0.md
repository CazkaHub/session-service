# CAZKA Session Service — Actual Implementation Documentation (As-Built PRD)

| Field | Value |
|---|---|
| **Document ID** | `CAZKA-ASBUILT-SES-1.0` |
| **Service Name** | `session-service` |
| **Runtime Port** | `8087` |
| **Root Package** | `com.cazka.session` |
| **Architecture** | Lightweight Hexagonal Architecture (`session`, `lockerstate`, `tapevent`, `config`, `common`) |
| **Tech Stack** | Java 25 (compiled locally with `-Dmaven.compiler.release=23`), Spring Boot `4.1.1`, Spring Cloud `2025.1.5`, PostgreSQL 18, Nimbus JOSE + JWT `10.0.2`, Logstash Logback Encoder `8.1`, Spotless `3.11.0` |
| **Config Server** | `Infrastructure/config/session-service.yml` (`spring.profiles.active`: `postgres`, `jwt`, `observability`) |
| **Database Ownership** | `charging_sessions`, `tap_events`, `locker_operational_states` on database `cazka` (`ddl-auto: validate`, manual SQL only) |
| **Verification Status** | `BUILD SUCCESS` — 50 Java files clean (Spotless Google Java Format AOSP), 5/5 tests PASS (unit + MockMvc H2), 1 Testcontainers PostgreSQL 18 test ready (`disabledWithoutDocker = true`), `Infrastructure` 2/2 PASS |

---

## 1. Service Overview & Boundaries

`session-service` mengelola lifecycle charging session (`charging_sessions`), riwayat tap RFID (`tap_events`), dan state operasional fisik locker (`locker_operational_states`).

- **In Scope**:
  - Evaluasi konteks sesi (`INT-SES-01`) untuk membedakan `TAP_IN` vs `TAP_OUT` dan menolak `REJECTED_HAS_ACTIVE_SESSION` / `REJECTED_NOT_OWNER`.
  - Pembuatan sesi `ACTIVE` secara atomik & idempotent (`INT-SES-02`), menjaga aturan maksimal 1 sesi `ACTIVE` per kartu dan per locker.
  - Penyelesaian sesi menjadi `COMPLETED` (`INT-SES-03`) dengan breakdown biaya integer Rupiah (`baseCostRp`, `rentalCostRp`, `energyCostRp`, `totalCostRp`, `estimatedPlnCostRp`) dan validasi `finalMeterWh >= initialMeterWh`.
  - Pembatalan otomatis sesi yang pintunya belum ditutup melewati `door-close-timeout-seconds` (default 60 detik) -> `CANCELLED_TIMEOUT` dengan biaya `0` (`SessionTimeoutScheduler`).
  - Administrative force close -> `FORCE_CLOSED_ADMIN` dengan biaya `0` (`/internal/v1/sessions/{sessionId}/force-close`).
  - Pembaruan state fisik hardware (`doorState`, `lockState`, `relayState`, first door-close `rentalStartedAt`, relay-ON `energyStartedAt` + `initialMeterWh`, dan transisi aman `occupancyStatus` -> `AVAILABLE`).
  - Public read & export API (`API-SES-01..04`) dengan proteksi CSV formula injection dan masking `cardUidHashMasked`.
- **DROPPED / Tidak Diimplementasikan**:
  - `INT-SES-04` (`/load-status`), `FULL_BATTERY`, `NO_LOAD`, `loadStatus`, `belowThresholdSince`, `overtimeCostRp`, `TOPUP`, `REFUND`.

---

## 2. Database Schema & Manual SQL

- **Migration File**: `src/main/resources/db/manual/001__create_session_tables.sql` (manual SQL only, `ddl-auto: validate`, tanpa Flyway/Liquibase).
- **Tabel & Constraint Utama**:
  1. `charging_sessions` (23 kolom sesuai ERD v0.4) dengan check constraints `status IN ('ACTIVE','COMPLETED','FORCE_CLOSED_ADMIN','CANCELLED_TIMEOUT')`, `duration_seconds >= 0`, semua `*_cost_rp >= 0`, dan **2 partial unique index PostgreSQL 18**:
     - `uq_charging_sessions_one_active_per_card ON charging_sessions (card_id) WHERE status = 'ACTIVE'`
     - `uq_charging_sessions_one_active_per_locker ON charging_sessions (locker_id) WHERE status = 'ACTIVE'`
  2. `tap_events` dengan `UNIQUE (idempotency_key)` dan check `tap_type IN ('TAP_IN','TAP_OUT')`.
  3. `locker_operational_states` dengan `PRIMARY KEY (locker_id)` dan physical FK `current_session_id -> charging_sessions (id)`.

---

## 3. API Contracts (As-Built)

### 3.1 Public API (`/api/v1`, Role: `OWNER`, `OPERATOR`)
| Contract ID | Method & Path | Status & Ringkasan |
|---|---|---|
| `API-SES-01` | `GET /api/v1/sessions` | `200 SUCCESS` dengan `PageMeta` (`page`, `limit`, `totalItems`, `totalPages`). Filter: `startDate`, `endDate` (`400 ERR_INVALID_DATE_RANGE`), `stationId`, `cardId`, `status`. |
| `API-SES-02` | `GET /api/v1/sessions/export-csv` | `200 text/csv` (`attachment; filename="cazka-sessions.csv"`), proteksi formula injection, menolak rentang `> 365 hari` (`400 ERR_EXPORT_RANGE_TOO_LARGE`). |
| `API-SES-03` | `GET /api/v1/sessions/{sessionId}` | `200 SUCCESS` detail sesi lengkap + `cardUidHashMasked` + `billingBreakdown` (tanpa field dropped). `404 ERR_SESSION_NOT_FOUND`. |
| `API-SES-04` | `GET /api/v1/stations/{stationId}/realtime-states` | `200 SUCCESS` daftar state operasional locker (`occupancyStatus`, `doorState`, `lockState`, `relayState`, `currentSessionId`, `updatedAt`). |

### 3.2 Internal API (`/internal/v1`, Caller: `core-service`)
| Contract ID | Method & Path | Ringkasan |
|---|---|---|
| `INT-SES-01` | `GET /internal/v1/sessions/check-context` | Query `lockerId`, `cardUidHash`, opsional `cardId`. Mengembalikan `determinedAction`, `canProceed`, `rejectionCode`, `activeSession`. |
| `INT-SES-02` | `POST /internal/v1/sessions/start` | `201 Created`. Membuat sesi `ACTIVE`, set locker `OCCUPIED`, rekam `tap_events(TAP_IN, SUCCESS)`. Idempotent via `idempotencyKey`; konflik -> `409 ERR_SESSION_CONFLICT`. |
| `INT-SES-03` | `POST /internal/v1/sessions/{sessionId}/complete` | `200 OK`. Menyelesaikan sesi `ACTIVE -> COMPLETED` dengan breakdown biaya integer Rupiah + validasi meter (`422 ERR_INVALID_ENERGY_READING`). Idempotent via `idempotencyKey`; double complete key berbeda -> `409 ERR_SESSION_ALREADY_COMPLETED`. |
| `REC-SES-02` | `POST /internal/v1/sessions/{sessionId}/force-close` | `200 OK`. Mengakhiri sesi `ACTIVE -> FORCE_CLOSED_ADMIN`, semua biaya `0`, idempotent. |
| `REC-SES-03` | `POST /internal/v1/locker-states/hardware-event` | `200 OK`. Memperbarui `locker_operational_states`, mengisi `rentalStartedAt` sekali saat pintu pertama tertutup, mengisi `energyStartedAt` + `initialMeterWh` sekali saat relay ON, dan mengembalikan `occupancyStatus=AVAILABLE` hanya saat tidak ada sesi aktif + pintu `CLOSED` + `LOCKED` + relay `OFF`. |
| `REC-SES-04` | `POST /internal/v1/tap-events` | `201 Created`. Rekam tap event (termasuk rejected tap) secara idempotent via `idempotencyKey`. |
