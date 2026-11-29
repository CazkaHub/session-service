---
document_id: CAZKA-PRD-SES-001
title: CAZKA Session Service Product Requirements Document
version: "0.1"
status: draft_for_review
language: id-ID
last_updated: 2026-11-22
parent_document:
  document_id: CAZKA-PRD-GEN-ENG-001
  version: "1.1"
related_artifacts:
  - CAZKA_ERD_v0.4.dbml
  - CAZKA_Individual_Repository_PRD_Template_v0.8.md
  - CAZKA_Core_Service_PRD_v0.1.md
  - CAZKA_Billing_Service_PRD_v0.1.md
  - CAZKA_Card_Service_PRD_v0.1.md
  - CAZKA_Device_Registry_Service_PRD_v0.1.md
repository: session-service
service: Session Service
port: 8087
runtime_environment: development
audience:
  - CAZKA project team
  - Backend developers
  - Frontend developers
  - Core Service developers
  - Integration Test contributors
  - AI assistants and coding agents
---

# CAZKA — Session Service PRD

> Dokumen ini menetapkan kebutuhan, ownership data, API, lifecycle session, state operasional locker, tap history, serta panduan implementasi untuk repository `session-service`. Dokumen merupakan turunan dari General & Engineering PRD v1.1 dan harus dibaca bersama API Schema, ERD v0.4, Enum Catalog, MQTT Catalog, serta PRD service terkait.

## Instruksi untuk Kontributor dan AI

1. General & Engineering PRD v1.1 merupakan baseline induk CAZKA. PRD ini tidak boleh mengubah product scope atau business rules yang telah disetujui.
2. Session Service memiliki tabel `charging_sessions`, `tap_events`, dan `locker_operational_states` pada satu database PostgreSQL `cazka`.
3. Satu database fisik tidak berarti semua service boleh mengakses semua tabel. Session Service hanya boleh membaca/menulis tabel yang menjadi logical ownership-nya; akses data domain service lain harus melalui kontrak.
4. Pertahankan API ID, method, path, role, response envelope, dan internal contract ID yang sudah ada. Jangan menciptakan ID API/MQTT baru secara sepihak.
5. `INT-SES-04` untuk `FULL_BATTERY`/`NO_LOAD` sudah DROPPED dan tidak boleh diimplementasikan.
6. Seluruh nominal uang menggunakan integer Rupiah. Jangan memakai `float` atau `double` untuk perhitungan atau persistence nilai uang.
7. Semua Java request/response DTO wajib berupa Java class biasa, bukan `record`. JPA Entity tidak boleh dikembalikan langsung melalui API.
8. Konfigurasi menggunakan YAML dan Spring Cloud Config Client. Session Service tidak mengambil secret langsung dari AWS Secrets Manager serta tidak menerima secret injection terpisah.
9. Logging menggunakan Logback + SLF4J dengan structured JSON dan MDC. Dilarang mencatat raw RFID UID, password, token, private key, atau credential.
10. Database migration dilakukan melalui manual SQL yang direview dan dieksekusi manual. Flyway, Liquibase, dan Hibernate auto-migration tidak digunakan.
11. Gunakan ERD v0.4 sebagai model tabel. Jangan menambah tabel bisnis, outbox, audit, atau kolom baru tanpa reconciliation dan approval ERD.
12. Semua detail integrasi yang belum memiliki kontrak, khususnya hardware-state ingestion, timeout notification, rejected tap persistence, dan administrative force close, harus tetap `PENDING`; jangan membuat perilaku kontrak baru dengan asumsi.
13. Jangan menghidupkan kembali TOPUP, REFUND otomatis, FULL_BATTERY, NO_LOAD, overtime fee, maximum daily fee, atau threshold-based relay cutoff.
14. Dokumen ini tidak mendefinisikan CI/CD maupun deployment.

## Status Keputusan

| Status | Makna |
|---|---|
| `DISETUJUI` | Sudah ditetapkan pada General & Engineering PRD atau disetujui eksplisit pemilik proyek. |
| `PROPOSAL DISETUJUI` | Rekomendasi engineering yang telah disetujui sebagai standar. |
| `PENDING` | Belum ada keputusan/kontrak final; implementasi yang bergantung padanya tidak boleh mengarang perilaku. |
| `NOT APPLICABLE` | Tidak relevan untuk Session Service; alasan dicantumkan. |
| `OUT OF SCOPE` | Bukan tanggung jawab Session Service atau bukan fitur prototype. |

---

# 1. Kontrol Dokumen dan Riwayat Versi

| Atribut | Nilai |
|---|---|
| Nama dokumen | Session Service PRD |
| Document ID | `CAZKA-PRD-SES-001` |
| Repository | `session-service` |
| Service | Session Service |
| Versi | `0.1` |
| Status | Draft for Review |
| Parent document | General & Engineering PRD v1.1 |
| ERD baseline | CAZKA ERD v0.4 |
| Individual Repository PRD Template | v0.8 |
| Port runtime lokal | `8087` |
| Application name | `session-service` |
| Runtime environment | `development` |
| Database | PostgreSQL 18, satu database `cazka` |
| Pemilik | Tim proyek CAZKA |
| Format | Markdown |

## 1.1 Riwayat Versi

| Versi | Tanggal | Perubahan | Status |
|---|---|---|---|
| 0.1 | 22 Nov 2026 | PRD individual pertama Session Service berdasarkan General & Engineering PRD v1.1, API Schema, ERD v0.4, Enum Catalog, dan MQTT Catalog. | Draft for Review |

# 2. Referensi dan Source Artifacts

| Artefak | Versi/ID | Bagian yang digunakan | Catatan konsistensi |
|---|---|---|---|
| General & Engineering PRD | v1.1 | Repository boundaries, session business rules, billing/payment rules, hardware/IoT, recovery, engineering convention, dan testing mandatory scenarios. | Parent baseline. |
| API Schema | `Teks yang ditempel (1).txt` | `API-SES-01` sampai `API-SES-04`; `INT-SES-01` sampai `INT-SES-03`; `INT-SES-04` sebagai endpoint lama. | API-SES-03 masih memiliki load status/overtime fields lama; INT-SES-02/03 masih memakai monetary field lama. |
| ERD | `CAZKA_ERD_v0.4.dbml` | `locker_operational_states`, `charging_sessions`, `tap_events`. | Source data ownership dan field. |
| Enum Catalog | `Markdown yang ditempel (1)(1).md` | `OccupancyStatus`, `DoorState`, `LockState`, `RelayState`, `SessionStatus`, `TapType`, `TapResultCode`, `HardwareTriggerEvent`. | `FULL_BATTERY`/`NO_LOAD` tidak digunakan; `CANCELLED_TIMEOUT` mengikuti baseline terbaru. |
| MQTT Catalog | MQTT-01 sampai MQTT-05 pada General & Engineering PRD v1.1. | MQTT-02 hardware state, MQTT-04 command, MQTT-05 display, dan konteks MQTT-01 tap. | Session Service tidak boleh mengubah topic, QoS, retained, atau payload tanpa approval. |
| Core Service PRD | v0.1 | Orchestration Tap In/Tap Out, force close, MQTT routing, inter-service calls. | Core adalah orchestrator; Session tetap pemilik session state. |
| Billing Service PRD | v0.1 | Tarif, calculation, billing breakdown. | Session menyimpan hasil billing, bukan memiliki perhitungan tarif. |
| Card Service PRD | v0.1 | Card verification, atomic charge, insufficient balance, idempotency. | Session tidak memiliki saldo atau wallet ledger. |
| Device Registry Service PRD | v0.1 | Master station/locker/device dan context. | Registry tetap pemilik metadata administratif locker/device. |
| Integration Test PRD | v0.1 | Cross-service, hardware, failure, dan end-to-end testing. | Skenario wajib harus tercakup. |

Jika API Schema atau Enum Catalog lama bertentangan dengan keputusan terbaru pada General & Engineering PRD v1.1, konflik harus dicatat pada reconciliation table dan tidak boleh diikuti diam-diam.

# 3. Component Overview

Session Service adalah microservice yang mengelola lifecycle charging session, riwayat tap RFID, dan status operasional/fisik locker. Service ini menjadi logical owner atas tiga tabel:

- `charging_sessions`: data sesi charging, status, waktu rental/energi, snapshot meter, serta hasil biaya.
- `tap_events`: riwayat tap yang diterima dan hasil pemrosesannya.
- `locker_operational_states`: status occupancy, door, lock, relay, dan current session per locker.

Core Service mengorkestrasi alur bisnis Tap In dan Tap Out, sedangkan Session Service menjadi sumber kebenaran persistence untuk state session dan operational state yang dimilikinya.

## 3.1 Tujuan

1. Menyediakan pembacaan konteks session untuk membantu Core mengklasifikasikan tap sebagai `TAP_IN` atau `TAP_OUT`.
2. Membuat session `ACTIVE` secara atomik setelah seluruh validasi Tap In berhasil.
3. Mengelola waktu mulai rental, waktu baseline energi, pembacaan meter awal/akhir, durasi, dan rincian biaya sesi.
4. Menyelesaikan session menjadi `COMPLETED` hanya setelah charge payment dinyatakan berhasil oleh Card Service melalui orkestrasi Core.
5. Mendukung `CANCELLED_TIMEOUT` ketika pintu tidak pernah ditutup dalam timeout yang ditentukan.
6. Mendukung `FORCE_CLOSED_ADMIN` untuk proses manual unlock/force close sesuai business rule.
7. Menyimpan state operasional fisik locker yang berasal dari hardware-state update.
8. Menyediakan API dashboard untuk daftar sesi, export CSV, detail sesi, dan realtime locker state.
9. Menjamin duplicate request/event tidak membuat sesi ganda, menyelesaikan sesi dua kali, atau merusak saldo/payment state.
10. Menyediakan data sesi yang konsisten untuk Core dan Analytics melalui kontrak resmi.

## 3.2 Konsumen dan Provider

| Konsumen/provider | Arah | Kapabilitas | Contract |
|---|---|---|---|
| API Gateway / Dashboard | Client → Session | Daftar sesi, export CSV, detail sesi, realtime locker state. | `API-SES-01..04` |
| Core Service | Core → Session | Check context, create session, complete session. | `INT-SES-01..03` |
| Device Registry Service | Registry → Session atau Session → Registry | Metadata station/locker/device untuk response yang memerlukan label dan context. | API/contract Registry yang tersedia; pemetaan realtime station masih perlu dipastikan. |
| Telemetry Service | Telemetry → Session atau Session consumer | Hubungan pembacaan energi dan session snapshot. | Kontrak snapshot/state ingestion belum lengkap; `PENDING`. |
| Billing Service | Digunakan oleh Core saat orchestrating billing | Session menerima tariff ID dan billing breakdown untuk disimpan. | `INT-BIL-01` hanya untuk tariff aktif; calculation contract perlu disepakati. |
| Card Service | Digunakan oleh Core saat charge | Session tidak melakukan debit; menunggu hasil charge dari Core sebelum completion. | `INT-CRD-02` melalui Core orchestration. |
| Analytics Service | Session/Core → Analytics | Completed session facts untuk agregasi. | `INT-ANL-01` saat ini ditujukan dari Core ke Analytics; pengirim final harus mengikuti orchestrator contract. |
| ESP32 / AWS IoT Core | Device → Backend | Door/lock/relay/session state. | MQTT-02; transport consumer ownership masih `PENDING`. |

# 4. Responsibilities, Scope, dan Boundary

## 4.1 In Scope

1. Menyimpan dan membaca charging session.
2. Menjaga aturan satu active session per card dan satu active session per locker.
3. Menyediakan `INT-SES-01` untuk membaca session context dan menentukan apakah alur dapat menjadi Tap In/Tap Out.
4. Menyediakan `INT-SES-02` untuk membuat session ACTIVE dan mengubah occupancy menjadi OCCUPIED.
5. Menyediakan `INT-SES-03` untuk menyelesaikan session dan menyimpan billing breakdown yang valid.
6. Menyimpan `tap_events`, termasuk `tap_type`, `result`, `message`, `idempotency_key`, dan timestamp.
7. Menyimpan `locker_operational_states`, termasuk occupancy, door, lock, relay, current session, dan update timestamp.
8. Merekam `rental_started_at` ketika pintu pertama kali berhasil tertutup.
9. Merekam `energy_started_at` dan `initial_meter_wh` ketika relay benar-benar ON dan initial meter baseline tersedia/valid.
10. Merekam `final_meter_wh` dan `final_meter_recorded_at` pada akhir sesi normal sesuai data pembacaan final yang tervalidasi.
11. Menetapkan `duration_seconds` berdasarkan periode rental, bukan sejak Tap In jika pintu belum pernah ditutup.
12. Menjalankan proses timeout untuk sesi Tap In yang tidak pernah mencapai door closed.
13. Menangani transisi `FORCE_CLOSED_ADMIN` ketika dipanggil melalui kontrak resmi.
14. Menyediakan read API untuk dashboard dan export CSV.
15. Menangani optimistic/pessimistic concurrency atau mekanisme locking yang diperlukan untuk menjaga state transition.
16. Menghasilkan structured logs, metrics, traces, dan health information.

## 4.2 Out of Scope / Non-goals

| Area | Owner | Batas Session Service |
|---|---|---|
| Event classification TAP_IN/TAP_OUT dan workflow orchestration | Core Service | Session menyediakan context, Core menentukan urutan orchestration berdasarkan context. |
| Master station/locker/device metadata, certificate, provisioning/revoke | Device Registry | Session menyimpan logical UUID reference; tidak mengelola registry. |
| RFID card, UID hash source, card status, balance | Card Service | Session hanya menyimpan `card_id` dan `card_uid_hash` reference/snapshot sesuai ERD. |
| Wallet transaction/debit/payment | Card Service | Session tidak memotong saldo atau membuat ledger. |
| Tariff management dan billing formula | Billing Service | Session menyimpan `tariff_id` dan hasil biaya yang diserahkan sesuai kontrak. |
| Electrical telemetry time-series/power curve | Telemetry Service | Session menyimpan snapshot billing di `charging_sessions`; tidak menyimpan periodik voltage/current/power. |
| AWS IoT device provisioning | Device Registry | Session tidak membuat Thing/certificate/policy. |
| ESP32 local electrical safety | `cazka-esp32` | Relay harus diputus lokal saat pintu terbuka; backend bukan safety interlock tunggal. |
| Analytics aggregation | Analytics Service | Session tidak membuat summary harian/mingguan/bulanan. |
| Customer mobile app | DROPPED | Tidak dikembangkan. |
| `FULL_BATTERY`, `NO_LOAD`, threshold load status | DROPPED | Tidak ada persistence/API/job untuk kategori ini. |
| TOPUP, refund otomatis, overtime, maximum daily fee | DROPPED | Tidak masuk scope. |

## 4.3 Data Ownership

<badge color="success">3 tabel dimiliki Session Service</badge>

| Tabel pada database `cazka` | Ownership | Isi |
|---|---|---|
| `charging_sessions` | Session Service | Lifecycle session, reference card/station/locker/device/tariff, start/rental/energy/end timestamps, meter snapshots, duration, billing cost fields, status. |
| `tap_events` | Session Service | Riwayat RFID tap yang diketahui backend, jenis tap hasil inferensi, outcome, idempotency, event time. |
| `locker_operational_states` | Session Service | Latest occupancy, door, lock, relay, active device reference, current session, update time. |

Ketentuan:
- PostgreSQL CAZKA hanya satu database: `cazka`.
- `TableGroup session_service` dalam ERD adalah logical ownership, bukan database/schema terpisah.
- Session Service tidak boleh query langsung `users`, `stations`, `lockers`, `devices`, `cards`, `tariff_configs`, `wallet_transactions`, atau `device_telemetries`.
- Relasi lintas-service adalah logical UUID reference dan diselesaikan melalui kontrak API/event.
- Database role khusus Session Service dengan privilege terbatas direkomendasikan; nama role dan SQL GRANT final masih mengikuti keputusan akses database yang pending pada General PRD.

## 4.4 Repository Interaction

| Service | Kontrak | Penggunaan oleh Session | Catatan |
|---|---|---|---|
| Core | `INT-SES-01` | Menentukan context sesi dan ownership. | Request memakai `cardUidHash` dan `lockerId`. |
| Core | `INT-SES-02` | Membuat sesi ACTIVE. | Wajib idempotent dan mengunci race condition. |
| Core | `INT-SES-03` | Complete session setelah pembayaran sukses dan billing valid. | Payload lama mengandung field billing usang dan harus direkonsiliasi. |
| Core | Force close | Mengakhiri sesi melalui manual override. | Tidak ada internal API ID/session force-close contract lengkap yang tersedia; `PENDING`. |
| Core / Device | Hardware state | Memperbarui operational state dari MQTT-02. | Penentuan subscriber dan internal update contract `PENDING`. |
| Core / Billing | Billing result | Menyediakan breakdown biaya yang akan disimpan. | Field terbaru dan calculation response contract `PENDING`. |
| Core / Telemetry | Meter snapshot | Menyediakan baseline/final reading yang valid. | Kontrak penyampaian snapshot ke Session belum lengkap; `PENDING`. |
| Registry | Device/station/locker metadata | Label dan metadata untuk read API. | Tidak boleh join langsung ke tabel Registry. |
| Analytics | Completed session facts | Menyediakan hasil sesi selesai untuk agregasi. | General/API Schema saat ini mencantumkan `INT-ANL-01` dari Core ke Analytics. |

# 5. Actors, Roles, dan Permissions

| Aktor | Hak | Batas |
|---|---|---|
| OWNER | Membaca daftar, detail, export sesi, dan realtime locker state. | Tidak mengubah session lifecycle lewat public read API. |
| OPERATOR | Membaca daftar, detail, export sesi, dan realtime locker state. | Tidak boleh menyelesaikan atau mengedit sesi secara manual melalui read API. |
| Core Service identity | Check context, create active session, complete session melalui internal API. | Internal identity/authentication mechanism perlu mengikuti keputusan service-to-service security. |
| Telemetry/IoT integration | Menyampaikan state/meter data melalui kontrak yang disetujui. | Tidak boleh langsung mengubah tabel session melalui DB. |
| Device Registry | Menyediakan referensi metadata station/locker/device. | Tidak menjadi pemilik operational occupancy state. |
| ESP32 | Menghasilkan hardware-state data. | Tidak memiliki akses database dan tidak menyelesaikan pembayaran/session backend. |

Semua public API `API-SES-01..04` mengikuti role `OWNER` dan `OPERATOR` yang ditentukan API Schema. Otorisasi wajib ditegakkan di backend, tidak cukup hanya menyembunyikan menu pada dashboard.

# 6. Architecture dan Dependencies

## 6.1 Architecture Style

Session Service menggunakan Lightweight Hexagonal Architecture dengan package-by-feature.

```text
API Gateway / Core Service
          |
          v
Session API Controllers
          |
          v
Application Use Cases
  |        |         |
  v        v         v
Session  Tap Event  Locker State
Domain   Domain     Domain
  |        |         |
  +--------+---------+
           |
           v
Repository Ports
           |
           v
JPA Infrastructure Adapters
           |
           v
PostgreSQL database: cazka
  | charging_sessions
  | tap_events
  | locker_operational_states
```

Aturan dependency:
- API/controller hanya menangani HTTP binding, request validation, dan response mapping.
- Application mengatur use case dan transaksi.
- Domain menyimpan invariants session, state transition, duration rules, dan validation murni.
- Infrastructure menangani JPA, HTTP client, scheduler, dan adapter integrasi.
- Domain tidak bergantung pada Spring MVC, JPA, HTTP, MQTT, atau AWS SDK.
- Session tidak boleh memanggil repository/domain service dari service lain melalui shared database.

## 6.2 Dependencies

| Dependency | Penggunaan | Status |
|---|---|---|
| Java 25 | Bahasa backend | DISETUJUI |
| Spring Boot 4.1.1 | Framework | DISETUJUI |
| Maven | Build tool | DISETUJUI |
| Spring Web | `API-SES-01..04`, internal API | Standar backend |
| Spring Security | Endpoint authorization dan internal identity integration | Mengikuti General PRD; service-to-service auth details `PENDING` |
| Spring Data JPA + Hibernate | Persistence tiga tabel Session | PROPOSAL DISETUJUI |
| PostgreSQL 18 | Satu database `cazka` | DISETUJUI |
| Spring Cloud Config Client | YAML dan resolved secret properties | DISETUJUI |
| Logback + SLF4J | Structured JSON logging | DISETUJUI |
| Micrometer + OpenTelemetry | Metrics/tracing | DISETUJUI |
| CloudWatch Logs/Metrics + AWS X-Ray | AWS observability | DISETUJUI |
| AWS IoT SDK/MQTT client | Direct connection to AWS IoT Core | PENDING; ownership ingestion/transport belum ditentukan |
| Spring Scheduler | Timeout processing | Rekomendasi implementasi; interval/polling design `PENDING` |
| Spring Data JPA locking | Concurrency/atomic state transitions | Rekomendasi implementasi |
| Spring Data CSV/export streaming | CSV response | Detail library `PENDING`; native streaming dapat dipakai |

# 7. Business Flow dan State Transition

## 7.1 Session Context Check — INT-SES-01

Core memanggil:

- Method: `GET`
- Path: `/internal/v1/sessions/check-context`
- Query: `cardUidHash`, `lockerId`

Contoh request:

```json
{
  "cardUidHash": "sha256-hash-value",
  "lockerId": "UUID-LOCKER"
}
```

Contoh hasil yang telah ada di API Schema:

```json
{
  "determinedAction": "TAP_IN",
  "canProceed": true,
  "rejectionCode": null,
  "activeSession": null
}
```

Perilaku:
1. Cari session ACTIVE yang berkaitan dengan kartu dan locker berdasarkan data milik Session Service.
2. Jika locker AVAILABLE dan card tidak memiliki session ACTIVE di locker lain, hasil dapat menunjukkan `TAP_IN`.
3. Jika card memiliki session ACTIVE di locker lain, tolak dengan `REJECTED_HAS_ACTIVE_SESSION`.
4. Jika locker OCCUPIED dan card adalah pemilik current session, hasil dapat menunjukkan `TAP_OUT`.
5. Jika locker OCCUPIED tetapi card bukan pemilik, tolak dengan `REJECTED_NOT_OWNER`.
6. Core mengikuti `determinedAction`, `canProceed`, dan rejection result; Core tidak boleh mengarang aturan yang berlawanan.
7. Session Service tidak melakukan validasi saldo minimum atau status kartu; validasi tersebut dimiliki Card Service.

**Catatan:** request contoh API Schema menggunakan `cardUidHash` dan `lockerId`. Format identifier lama dalam contoh dapat berbeda dari UUID ERD. Reconciliation format identifier wajib dilakukan sebelum kontrak final.

## 7.2 Successful Tap In — INT-SES-02

Core telah menjalankan validasi Registry, session context, Card, dan tarif sebelum memanggil create session.

- Method: `POST`
- Path: `/internal/v1/sessions/start`
- Request berisi `cardId`, `cardUidHash`, `stationId`, `lockerId`, `deviceId`, `tariffId`, dan `idempotencyKey`.

Hasil yang diharapkan:
1. Session baru dibuat dengan UUID.
2. Status menjadi `ACTIVE`.
3. `start_time` mencatat waktu Tap In.
4. `rental_started_at`, `energy_started_at`, `initial_meter_wh`, final meter, dan `end_time` belum diisi sebelum kejadian hardware terkait terjadi.
5. `duration_seconds` bernilai 0 pada awal sesi.
6. `base_cost_rp`, `rental_cost_rp`, `energy_cost_rp`, `total_cost_rp`, dan `estimated_pln_cost_rp` mengikuti default schema sampai hasil billing tersimpan; session tidak boleh menganggap energy cost final tersedia pada awal Tap In.
7. `locker_operational_states.occupancy_status` menjadi `OCCUPIED` dan `current_session_id` diisi.
8. Idempotency key yang sama tidak boleh menghasilkan session kedua.
9. Unique/partial unique constraints pada card/status dan locker/status melindungi race condition.
10. Jika session sudah dibuat tetapi downstream response hilang, retry dengan idempotency key yang sama harus mengembalikan hasil sebelumnya, bukan membuat session baru.

## 7.3 Door Close dan Rental Start

Rental dimulai ketika pintu pertama kali berhasil tertutup setelah Tap In.

Saat Session Service menerima hardware state yang terverifikasi:
- `door_state` berubah menjadi `CLOSED`.
- Jika `rental_started_at` masih `NULL`, isi timestamp pertama kali pintu tertutup.
- Penutupan pintu berikutnya setelah customer membuka pintu selama session aktif tidak boleh mengganti `rental_started_at`.
- Rental tetap berjalan ketika pintu dibuka kembali selama session masih ACTIVE.
- Door open harus menghasilkan relay OFF secara lokal di ESP32; Session Service hanya mencatat status hardware dan tidak menggantikan local safety.

**PENDING:** belum ada internal contract/ownership final yang mendefinisikan apakah MQTT-02 dikonsumsi Core, Session Service, atau satu adapter ingress yang kemudian meneruskan state. Sumber final untuk update `locker_operational_states` harus ditetapkan sebelum integrasi hardware.

## 7.4 Energy Baseline

Initial meter bukan pembacaan saat Tap In. Baseline hanya valid ketika:
1. Door telah ditutup untuk pertama kalinya.
2. ESP32 benar-benar mengaktifkan relay.
3. PZEM-004T memberikan reading accumulated energy yang valid.
4. Timestamp reading asli tersedia.

Saat data valid diterima:
- Isi `energy_started_at`.
- Isi `initial_meter_wh`.
- Simpan klasifikasi `ENERGY_BASELINE` pada telemetry melalui Telemetry Service sesuai ownership-nya.
- `MQTT-01.currentEnergyWh` pada Tap In tidak dipakai sebagai billing baseline.
- Periodic telemetry bukan sumber penjumlahan billing.

**PENDING:** internal contract yang menyampaikan valid baseline snapshot dari jalur device/Telemetry ke Session Service belum disepakati. Field database yang harus diisi sudah ditentukan ERD v0.4.

## 7.5 Charging in Progress

Selama session `ACTIVE`:
- Session tetap terasosiasi dengan card, station, locker, device, dan tariff snapshot.
- `rental_started_at` tidak berubah setelah terisi pertama kali.
- `energy_started_at` dan `initial_meter_wh` tidak diganti dengan pembacaan periodik.
- `locker_operational_states` mencerminkan door, lock, relay, occupancy, dan current session terbaru.
- `tap_events` digunakan untuk menyimpan event tap yang diproses dan hasilnya; penyimpanan event reject perlu contract yang final.
- Session tidak membuat status FULL_BATTERY atau NO_LOAD.

## 7.6 Successful Tap Out dan Completion — INT-SES-03

Urutan bisnis:
1. Core menerima Tap Out dan mengidentifikasi card sebagai pemilik current session.
2. Core meminta final accumulated meter reading.
3. Final meter harus valid dan tidak lebih kecil dari initial meter.
4. Billing menghitung duration, energy, rental, base fee, dan total cost dari tariff snapshot session.
5. Card Service menjalankan atomic charge dengan idempotency key.
6. Hanya setelah `paymentSuccess = true`, Core memanggil Session Service untuk complete session.
7. Session Service menyimpan `end_time`, `final_meter_wh`, `final_meter_recorded_at`, `total_energy_wh`, `duration_seconds`, serta breakdown biaya.
8. Status menjadi `COMPLETED`.
9. Occupancy dan current session diperbarui mengikuti alur fisik locker yang benar.
10. Core mengirim `STOP_SESSION` dan display receipt sesuai MQTT-04/MQTT-05.

Syarat penting:
- Session tidak boleh berubah menjadi `COMPLETED` sebelum charge berhasil.
- Duplicate complete request tidak boleh menggandakan efek perubahan.
- `idempotencyKey` pada INT-SES-03 harus dipertahankan.
- Gagal membuka kunci setelah payment berhasil tidak mengubah payment/session menjadi gagal; relay OFF, locker OOS di Registry, occupancy fisik tetap OCCUPIED sampai barang diambil dan kondisi aman.

**Catatan occupancy:** API Schema lama menyebut complete session mengembalikan locker ke AVAILABLE. Business rule lock failure menyatakan occupancy tetap OCCUPIED sampai perangkat diambil. Karena itu, update occupancy menjadi AVAILABLE harus menunggu bukti pintu/lock dan kondisi fisik yang sesuai; tidak boleh dilakukan hanya karena payment berhasil. Semantik tepat transisi occupancy setelah normal Tap Out perlu diselaraskan dengan hardware-state contract.

## 7.7 Insufficient Balance pada Tap Out

1. Card Service mengembalikan `paymentSuccess = false` dengan `REJECTED_LOW_BALANCE`.
2. Session Service tidak boleh dipanggil untuk complete normal.
3. Session tetap `ACTIVE`.
4. `end_time` tidak boleh diisi sebagai normal completion.
5. Occupancy tetap `OCCUPIED`.
6. Pintu tetap terkunci; relay mengikuti local safety jika door closed/open.
7. Percobaan charge gagal tercatat di Card Service. Tap event outcome harus tercatat di Session Service melalui contract pencatatan rejected tap yang masih `PENDING`.
8. Pengguna harus memperoleh saldo melalui proses eksternal CAZKA sebelum retry.
9. Tidak ada endpoint top-up dalam Session atau service lain pada prototype.

## 7.8 Tap In Timeout — CANCELLED_TIMEOUT

Aturan produk:
- Countdown dimulai setelah Tap In berhasil.
- Door-close timeout awal adalah 60 detik dan harus dapat dikonfigurasi dari dashboard.
- Jika pintu tidak pernah berhasil tertutup sampai timeout, session menjadi `CANCELLED_TIMEOUT`.
- Seluruh biaya dibebaskan (`0`); tidak ada charge payment.
- Card tidak lagi memiliki active session.
- Loker tidak otomatis AVAILABLE selama pintu terbuka atau lock belum aman.
- Relay harus OFF.
- Setelah pintu tertutup dan kondisi lock tervalidasi, operational state dapat kembali AVAILABLE sesuai sinkronisasi hardware.

Implementasi yang direkomendasikan:
- Timeout processor mencari session `ACTIVE` dengan `rental_started_at IS NULL` yang telah melewati configured timeout sejak `start_time`.
- Gunakan conditional update/locking untuk memastikan satu session hanya dibatalkan sekali.
- Perubahan status dan waktu akhir dilakukan dalam transaksi Session Service.
- Perhitungan fee/charge tidak dipanggil karena seluruh biaya timeout dibebaskan.
- Scheduler interval dan notifikasi ke Core/ESP32 masih `PENDING`.
- Jangan membuat tabel/job outbox tambahan tanpa persetujuan ERD.

## 7.9 Manual Unlock / FORCE_CLOSED_ADMIN

Ketika Core mengorkestrasi manual unlock:
- Relay harus OFF sebelum pintu dibuka.
- Session aktif diakhiri menggunakan status `FORCE_CLOSED_ADMIN`.
- Semua biaya dibebaskan (`0`).
- Tidak ada charge payment.
- `end_time` diisi saat force-close yang tervalidasi.
- Operasi harus idempotent agar retry tidak memproses force close ganda.
- Audit tindakan administrative dilakukan sesuai ownership audit yang disepakati; Session Service tidak mengambil alih audit Auth/Registry tanpa keputusan.
- Penanganan fisik oleh petugas di lokasi tetap wajib.
- Locker tidak boleh otomatis AVAILABLE sebelum kondisi fisik diverifikasi.

**PENDING:** API Schema menyediakan API-CORE-01 untuk manual unlock, tetapi belum menyediakan internal Session contract khusus untuk force close. Jangan mengarang endpoint ID atau payload final.

## 7.10 Hardware State dan Restart

Enum event yang relevan dari MQTT-02:
- `INITIAL_BOOT`
- `DOOR_OPENED`
- `DOOR_CLOSED`
- `LOCK_CHANGED`
- `RELAY_CHANGED`

Session operational state harus merefleksikan:
- Occupancy: `AVAILABLE`, `OCCUPIED`.
- Door: `OPEN`, `CLOSED`.
- Lock: `LOCKED`, `UNLOCKED`.
- Relay: `ON`, `OFF`.

Recovery:
- ESP32 boot dimulai dengan relay OFF.
- Backend merekonstruksi session ACTIVE dari database.
- State aktual device disinkronkan sebelum backend mengizinkan kelanjutan charging.
- Relay hanya boleh ON ketika session valid ACTIVE dan door CLOSED.
- Door open tetap mematikan relay secara lokal.
- Hardware-state retained MQTT-02 dapat membantu mendapatkan state terakhir, tetapi state lama harus diperlakukan dengan kehati-hatian dan diperbarui dengan event terkini.

# 8. Business Rules

| Rule ID | Aturan | Penerapan Session |
|---|---|---|
| BR-SES-01 | Satu kartu maksimal memiliki satu session ACTIVE pada satu waktu. | Partial unique index dan validasi transaksi. |
| BR-SES-02 | Satu locker maksimal memiliki satu session ACTIVE pada satu waktu. | Partial unique index dan validasi transaksi. |
| BR-SES-03 | Session baru hanya dibuat setelah validasi Tap In sukses. | `INT-SES-02` hanya dipanggil setelah Core menyelesaikan validasi lain. |
| BR-SES-04 | Tap Out hanya dapat dilakukan oleh card pemilik active session. | `INT-SES-01` mengecek ownership. |
| BR-SES-05 | Rental dimulai saat pintu pertama kali berhasil ditutup. | Set `rental_started_at` sekali saja. |
| BR-SES-06 | Rental terus berjalan ketika pintu dibuka lagi selama session ACTIVE. | Jangan reset rental start timestamp. |
| BR-SES-07 | Energy baseline diambil ketika relay benar-benar ON dan meter valid. | Isi `energy_started_at`/`initial_meter_wh` hanya dari baseline valid. |
| BR-SES-08 | `currentEnergyWh` saat Tap In tidak menjadi billing baseline. | Abaikan untuk billing snapshot. |
| BR-SES-09 | Energi sesi adalah final meter dikurangi initial meter. | `total_energy_wh = final_meter_wh - initial_meter_wh` hanya jika valid. |
| BR-SES-10 | Meter tidak di-reset per session. | Menggunakan accumulated meter delta. |
| BR-SES-11 | Session hanya `COMPLETED` setelah payment `SUCCESS`. | Complete API hanya dipanggil Core setelah hasil Card sukses. |
| BR-SES-12 | Insufficient balance membuat session tetap ACTIVE. | Tidak menyelesaikan session/occupancy. |
| BR-SES-13 | Tap In timeout menghasilkan `CANCELLED_TIMEOUT`, tanpa charge/fee. | Timeout processor membebaskan biaya dan melepas active-card association. |
| BR-SES-14 | Manual unlock aktif menghasilkan `FORCE_CLOSED_ADMIN` dan biaya nol. | Force-close contract menunggu finalisasi. |
| BR-SES-15 | Door OPEN memicu relay OFF secara lokal. | Session hanya mencatat state; ESP32 menjalankan interlock. |
| BR-SES-16 | Lock failure setelah payment sukses tidak membatalkan completion. | Session tetap COMPLETED; occupancy tetap OCCUPIED sampai barang diambil. |
| BR-SES-17 | Duplicate event/request tidak menyebabkan session ganda. | Idempotency key dan DB uniqueness/conditional updates. |
| BR-SES-18 | FULL_BATTERY dan NO_LOAD bukan status aktif. | Tidak ada field/enum/job untuk status tersebut. |
| BR-SES-19 | Overtime, max daily fee, dan automatic refund tidak aktif. | Tidak ada logic atau persisted amount terkait. |
| BR-SES-20 | Session menyimpan tariff snapshot reference saat Tap In. | `tariff_id` tetap merujuk pada tariff yang digunakan sesi. |

# 9. Functional Requirements

| Requirement ID | Requirement | Priority | Acceptance criteria |
|---|---|---|---|
| FR-SES-01 | Check session context | MUST | Membedakan konteks Tap In/Tap Out dan ownership; menolak active session milik card di locker lain. |
| FR-SES-02 | Create active session | MUST | Satu session ACTIVE dibuat setelah validasi sukses; locker occupancy menjadi OCCUPIED; duplicate key tidak membuat sesi kedua. |
| FR-SES-03 | Complete session | MUST | Session menjadi COMPLETED hanya setelah payment sukses dan billing/meter valid; breakdown disimpan dalam integer Rupiah. |
| FR-SES-04 | Tap event history | MUST | Tap event tersimpan dengan type hasil inferensi, result, hash UID, idempotency key, timestamp. Rejected event write contract masih PENDING. |
| FR-SES-05 | Locker operational state | MUST | Menyimpan occupancy, door, lock, relay, current session, updated timestamp. Hardware-state ingestion contract PENDING. |
| FR-SES-06 | Rental start snapshot | MUST | `rental_started_at` hanya diisi pada successful first door close. |
| FR-SES-07 | Energy baseline snapshot | MUST | `energy_started_at` dan `initial_meter_wh` terisi ketika relay benar-benar ON dan baseline valid. |
| FR-SES-08 | Energy final snapshot | MUST | `final_meter_wh` dan `final_meter_recorded_at` tersimpan dari final reading valid. |
| FR-SES-09 | Energy delta validation | MUST | Delta dihitung hanya saat initial/final valid dan final tidak lebih kecil dari initial; bila tidak valid energi tidak dibebankan dengan angka tebakan. |
| FR-SES-10 | Timeout cancellation | MUST | Sesi yang tidak pernah mencapai door closed dalam timeout konfigurasi menjadi CANCELLED_TIMEOUT, total biaya nol, tanpa charge. |
| FR-SES-11 | Administrative force close | MUST | Mendukung FORCE_CLOSED_ADMIN/fee waiver ketika kontrak internal telah disetujui. |
| FR-SES-12 | Session listing | MUST | API-SES-01 menyediakan filter tanggal, station, card, status, dan pagination. |
| FR-SES-13 | CSV export | MUST | API-SES-02 menghasilkan CSV sesuai filter; menolak range lebih dari 365 hari sesuai API Schema. |
| FR-SES-14 | Session detail | MUST | API-SES-03 menampilkan waktu, status, duration, energy, dan billing breakdown yang sudah direkonsiliasi. |
| FR-SES-15 | Realtime locker state | MUST | API-SES-04 menampilkan occupancy/door/lock/relay/current session; label locker/station harus diperoleh melalui Registry contract, bukan query tabel Registry. |
| FR-SES-16 | Restart recovery | MUST | Session ACTIVE tetap dapat dibaca setelah service restart; tidak membuat sesi/payment duplikat. |
| FR-SES-17 | Concurrency protection | MUST | Concurrent create/complete requests tidak menghasilkan state ganda atau invalid transition. |

# 10. API Contract

## 10.1 Public API

Semua public API menggunakan `/api/v1`, response envelope CAZKA, dan role `OWNER`/`OPERATOR`.

### API-SES-01 — Session List

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/sessions` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-05 |

Filter dari API Schema:
- `startDate`
- `endDate`
- `stationId`
- `cardId`
- `status`
- `page`
- `limit`

Expected behavior:
- Validasi `startDate <= endDate`.
- Validasi page dan limit sesuai convention dasar API.
- Mengembalikan list dengan `meta.page`, `meta.limit`, `meta.totalItems`, `meta.totalPages`.
- Pagination dikendalikan frontend sesuai baseline API.
- Response lama menggunakan `startTimeWib` dan `endTimeWib`; format perlu diselaraskan ke standar komunikasi backend ISO 8601 UTC dan presentasi Asia/Jakarta.

Error yang sudah ada: `ERR_INVALID_DATE_RANGE`.

### API-SES-02 — Session CSV Export

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/sessions/export-csv` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-05 |

Expected behavior:
- Filter mengikuti API-SES-01 kecuali pagination.
- CSV memiliki header dan data sesuai filter.
- API Schema menyebut `contentType: text/csv`, `fileName`, dan preview sebagai ilustrasi response; bentuk unduhan HTTP final perlu dipastikan.
- Range lebih dari 365 hari ditolak dengan `ERR_EXPORT_RANGE_TOO_LARGE`.
- Export tidak boleh memuat raw RFID UID atau data secret.
- CSV harus menghindari formula injection untuk nilai teks yang berasal dari data.

### API-SES-03 — Session Detail

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/sessions/{sessionId}` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-06 |

Response detail harus mencakup:
- `sessionId`
- `status`
- `stationName`
- `lockerLabel`
- `cardUidHashMasked`
- waktu mulai/akhir
- `durationSeconds`
- `totalEnergyWh` bila tersedia dan valid
- `billingBreakdown`

**Reconciliation wajib dari contoh lama:**

| Field lama | Tindakan |
|---|---|
| `loadStatus` | Hapus; FULL_BATTERY/NO_LOAD dropped. |
| `belowThresholdSinceWib` | Hapus; threshold classification dropped. |
| `timeCostRp` | Ganti menjadi `rentalCostRp` setelah API Schema diperbarui. |
| `overtimeCostRp` | Hapus; overtime fee dropped. |
| Decimal monetary examples | Ganti integer Rupiah. |
| `estimatedPlnCostRp` | Integer Rupiah. |

Gunakan `baseCostRp`, `rentalCostRp`, `energyCostRp`, `totalCostRp`, dan `estimatedPlnCostRp` sesuai ERD/billing baseline.

### API-SES-04 — Realtime Locker States

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/stations/{stationId}/realtime-states` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-01, FR-LOC-02 |

Informasi yang perlu tersedia:
- `lockerId`
- `lockerLabel`
- `occupancyStatus`
- `doorState`
- `lockState`
- `relayState`
- `currentSessionId`
- `updatedAt`

Aturan:
- Operational state dari `locker_operational_states`.
- `lockerLabel` dan daftar locker pada station berasal dari Registry melalui kontrak resmi; tidak boleh query tabel Registry langsung.
- `occupancyStatus` tidak menggantikan `lockers.status` dari Registry.
- UI harus dapat membedakan administrative OUT_OF_SERVICE dan physical OCCUPIED secara bersamaan.

**PENDING:** mekanisme mendapatkan daftar locker untuk `stationId` dan menggabungkannya dengan operational state Session belum tercantum sebagai internal contract final.

## 10.2 Internal API

### INT-SES-01 — Check Session Context

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/internal/v1/sessions/check-context` |
| Caller | Core Service |
| Request | Query `cardUidHash`, `lockerId` |

Response field yang tersedia:
- `determinedAction`
- `canProceed`
- `rejectionCode`
- `activeSession`

Possible outcomes:
- `TAP_IN` + `canProceed=true`.
- `TAP_IN` + `REJECTED_HAS_ACTIVE_SESSION`.
- `TAP_OUT` + `REJECTED_NOT_OWNER`.
- Other rejection based on session/locker context per approved Enum Catalog.

Session Service tidak menggantikan Card Service untuk validasi saldo minimum, status kartu, atau debounce.

### INT-SES-02 — Create Session

| Atribut | Nilai |
|---|---|
| Method | `POST` |
| Path | `/internal/v1/sessions/start` |
| Caller | Core Service |
| Request fields | `cardId`, `cardUidHash`, `stationId`, `lockerId`, `deviceId`, `tariffId`, `idempotencyKey` |

Response fields:
- `sessionId`
- `status`
- `startTime`

Rules:
- Status awal `ACTIVE`.
- Update occupancy menjadi `OCCUPIED`.
- `current_session_id` menunjuk session yang baru dibuat.
- Unique active-session rule wajib dipenuhi.
- Request dengan key sama harus idempotent.
- Conflict response saat race condition menggunakan error sesuai API Schema, saat ini `ERR_SESSION_CONFLICT`.

### INT-SES-03 — Complete Session

| Atribut | Nilai |
|---|---|
| Method | `POST` |
| Path | `/internal/v1/sessions/{sessionId}/complete` |
| Caller | Core Service |
| Request | `endTime`, meter/billing result, `idempotencyKey` sesuai kontrak yang telah direkonsiliasi |

API Schema lama menyediakan:
- `endTime`
- `totalEnergyWh`
- `baseCost`
- `timeCost`
- `energyCost`
- `overtimeCost`
- `totalCost`
- `estimatedPlnCost`
- `idempotencyKey`

Perubahan wajib:
- `timeCost` menjadi `rentalCostRp`.
- Hapus `overtimeCost`.
- Semua uang menjadi integer Rupiah.
- Sertakan data final meter/timestamp yang diperlukan ERD, atau tetapkan jalur snapshot yang terpisah melalui kontrak resmi.
- Complete hanya jika meter dan payment valid.
- Response minimal `sessionId`, `status=COMPLETED`, `durationSeconds`.
- Duplicate completion tidak mengubah data/charge dua kali.

**PENDING:** bentuk field final request belum diperbarui dalam API Schema. Field di atas tidak boleh dianggap sudah final sampai reconciliation selesai.

### INT-SES-04 — Load Status

<badge color="danger">DROPPED</badge>

`PATCH /internal/v1/sessions/{sessionId}/load-status` dengan `FULL_BATTERY`/`NO_LOAD` tidak boleh digunakan. Hapus dari implementasi aktif dan update API Schema.

# 11. MQTT and Hardware-State Contract

Session Service memiliki data operasional yang berasal dari sensor/hardware, tetapi kepemilikan MQTT consumer belum final.

| Message | Topic | Session relevance | Rules |
|---|---|---|---|
| MQTT-01 | `chargelocker/v1/up/{device_id}/tap` | Event tap menjadi pemicu Core untuk memanggil INT-SES-01/02/03. | Core yang menginferensikan TAP_IN/TAP_OUT; Session tidak menambah `tapType` ke payload. |
| MQTT-02 | `chargelocker/v1/up/{device_id}/hardware-state` | Sumber door/lock/relay/session state untuk operational-state projection. | QoS 1 / retained yes; payload mengikuti catalog. |
| MQTT-03 | `chargelocker/v1/up/{device_id}/telemetry` | Periodic energy/power measurement. | Session tidak menyimpan time-series; Telemetry owns it. |
| MQTT-04 | `chargelocker/v1/down/{device_id}/command` | Core/approved backend sender dapat meminta START/STOP/ADMIN_UNLOCK/OOS/ACTIVE. | Tidak ada command application ACK khusus. |
| MQTT-05 | `chargelocker/v1/down/{device_id}/display` | Core/approved backend sender menyampaikan display receipt/status/error. | Retained yes sesuai catalog. |

## 11.1 Hardware State Enums

| Enum | Nilai |
|---|---|
| `OccupancyStatus` | `AVAILABLE`, `OCCUPIED` |
| `DoorState` | `OPEN`, `CLOSED` |
| `LockState` | `LOCKED`, `UNLOCKED` |
| `RelayState` | `ON`, `OFF` |
| `HardwareTriggerEvent` | `INITIAL_BOOT`, `DOOR_OPENED`, `DOOR_CLOSED`, `LOCK_CHANGED`, `RELAY_CHANGED` |

Rules:
- Door open → relay OFF secara lokal oleh ESP32 tanpa menunggu backend.
- Relay ON hanya selama session valid ACTIVE dan door CLOSED.
- MQTT QoS 1 dapat menghasilkan duplicate event; consumer wajib idempotent.
- Publish command berhasil bukan bukti actuator fisik sudah berubah.
- Session state tidak boleh disimpulkan dari command publish saja; gunakan hardware state dan persistence session.

**PENDING:** apakah MQTT-02 dikonsumsi langsung Session Service atau melalui Core/ingress adapter. Jangan membuat subscriber ganda untuk payload yang sama tanpa pembagian ownership dan deduplication yang disepakati.

# 12. Data Model dan Persistence

## 12.1 Tables Owned

### `charging_sessions`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `id` | UUID | PK | Session ID |
| `card_id` | UUID | NOT NULL | Logical Card reference |
| `station_id` | UUID | NOT NULL | Logical Registry reference |
| `locker_id` | UUID | NOT NULL | Logical Registry reference |
| `device_id` | UUID | NOT NULL | Logical Registry reference |
| `tariff_id` | UUID | NOT NULL | Logical Billing tariff reference |
| `status` | VARCHAR(30) | NOT NULL | ACTIVE, COMPLETED, FORCE_CLOSED_ADMIN, CANCELLED_TIMEOUT |
| `start_time` | TIMESTAMPTZ | NOT NULL | Tap In time |
| `rental_started_at` | TIMESTAMPTZ | NULL | First successful door close |
| `energy_started_at` | TIMESTAMPTZ | NULL | Initial meter valid at relay ON |
| `initial_meter_wh` | NUMERIC(12,2) | NULL | Accumulated meter baseline |
| `final_meter_wh` | NUMERIC(12,2) | NULL | Final accumulated meter |
| `final_meter_recorded_at` | TIMESTAMPTZ | NULL | Final meter timestamp |
| `end_time` | TIMESTAMPTZ | NULL | Session ending timestamp |
| `duration_seconds` | INTEGER | NOT NULL, default 0 | Rental duration |
| `total_energy_wh` | NUMERIC(12,2) | NULL | Final minus initial meter; NULL until valid |
| `base_cost_rp` | BIGINT | NOT NULL, default 0 | Base fee |
| `rental_cost_rp` | BIGINT | NOT NULL, default 0 | Rental cost |
| `energy_cost_rp` | BIGINT | NOT NULL, default 0 | Energy cost |
| `total_cost_rp` | BIGINT | NOT NULL, default 0 | Total cost |
| `estimated_pln_cost_rp` | BIGINT | NOT NULL, default 0 | PLN cost estimate |
| `created_at` | TIMESTAMPTZ | NOT NULL, default now | Created timestamp |
| `updated_at` | TIMESTAMPTZ | NULL | Updated timestamp |

### `tap_events`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `id` | UUID | PK | Event ID |
| `device_id` | UUID | NOT NULL | Logical Registry reference |
| `locker_id` | UUID | NULL | Logical Registry reference |
| `station_id` | UUID | NULL | Logical Registry reference |
| `card_uid_hash` | VARCHAR(64) | NOT NULL | SHA-256 hash; no raw UID |
| `card_id` | UUID | NULL | Logical Card reference; null if unknown card |
| `tap_type` | VARCHAR(15) | NOT NULL | TAP_IN/TAP_OUT inferred by Core |
| `result` | VARCHAR(40) | NOT NULL | SUCCESS or approved rejection code |
| `message` | VARCHAR(255) | NULL | Safe user-facing result |
| `idempotency_key` | VARCHAR(100) | UNIQUE, NOT NULL | Deduplication key |
| `created_at` | TIMESTAMPTZ | NOT NULL, default now | Event timestamp |

### `locker_operational_states`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `locker_id` | UUID | PK | Logical Registry locker reference |
| `station_id` | UUID | NOT NULL | Logical Registry station reference |
| `active_device_id` | UUID | NULL | Logical Registry device reference |
| `occupancy_status` | VARCHAR(20) | NOT NULL, default AVAILABLE | AVAILABLE/OCCUPIED |
| `door_state` | VARCHAR(15) | NOT NULL, default CLOSED | OPEN/CLOSED |
| `lock_state` | VARCHAR(15) | NOT NULL, default LOCKED | LOCKED/UNLOCKED |
| `relay_state` | VARCHAR(10) | NOT NULL, default OFF | ON/OFF |
| `current_session_id` | UUID | NULL | Physical FK to `charging_sessions.id` |
| `updated_at` | TIMESTAMPTZ | NOT NULL, default now | Last state update |

## 12.2 Indexes and Constraints

ERD v0.4 includes:
- Session lookup by `(card_id, status)`.
- Session lookup by `(locker_id, status)`.
- Session lookup by `(station_id, status)`.
- Session lookup by `start_time`.
- Tap event lookup by `(locker_id, created_at)`.
- Tap event lookup by `(card_uid_hash, created_at)`.
- `locker_operational_states.current_session_id` references `charging_sessions.id` physically within Session Service.

Manual SQL constraints required:
- Partial unique index ensuring one ACTIVE session per card.
- Partial unique index ensuring one ACTIVE session per locker.
- `duration_seconds >= 0`.
- Non-negative cost amounts.
- Valid state/transition checks at application and, where appropriate, database constraint level.

Example partial unique indexes for manual SQL migration:

```sql
CREATE UNIQUE INDEX uq_charging_sessions_one_active_per_card
    ON charging_sessions (card_id)
    WHERE status = 'ACTIVE';

CREATE UNIQUE INDEX uq_charging_sessions_one_active_per_locker
    ON charging_sessions (locker_id)
    WHERE status = 'ACTIVE';
```

These are design reference statements; review the final database state and existing indexes before executing.

## 12.3 Manual SQL Migration

- Migration scripts belong to the Session Service repository, under `src/main/resources/db/manual/`.
- Use ordered names such as `001__create_session_tables.sql`.
- Each script must include purpose, pre-check, forward SQL, post-check/validation, rollback/recovery notes.
- Changes require PR review.
- Since all services share one physical database, migration execution must coordinate with other owners.
- Do not modify previously executed script; create a new correction script.
- Keep `MANUAL_MIGRATION_LOG.md` with UTC time, database, script, operator, reviewer, commit/version, result, and validation evidence.
- Hibernate `ddl-auto: validate`.
- No Flyway, Liquibase, or automatic schema migration at application startup.

# 13. Billing and Time Calculations Stored by Session

Session Service stores the values calculated by Billing Service; it does not own the tariff formula.

## 13.1 Rental Duration

```text
rentalDurationSeconds = endTime - rentalStartedAt
rentalMinutes = CEILING(rentalDurationSeconds / 60)
rentalCostRp = rentalMinutes * rentalRateRpPerMinute
```

- If `rental_started_at` is NULL because the door never closed, rental duration is zero.
- Reopening door during active charging does not reset rental start.
- Timeout sessions are fee-waived.
- Force-close sessions are fee-waived.

## 13.2 Energy Delta

```text
sessionEnergyWh = finalMeterWh - initialMeterWh
```

Conditions:
- Both meter snapshots must be valid.
- Final must be greater than or equal to initial.
- Missing/invalid baseline or final reading means `total_energy_wh` remains NULL until reconciled.
- Do not substitute zero for unknown energy consumption.
- Do not round energy before cost calculation.
- Physical PZEM-004T resolution is determined by actual module variant; database decimal precision does not improve sensor resolution.

## 13.3 Billing Breakdown

The session persistence fields are:
- `base_cost_rp`
- `rental_cost_rp`
- `energy_cost_rp`
- `total_cost_rp`
- `estimated_pln_cost_rp`

All money values are integer Rupiah (`BIGINT`). Billing Service owns the formula and rounding. Session stores the trusted result delivered through the approved internal contract.

# 14. Engineering Implementation Convention

## 14.1 Package/Folder Structure

Recommended structure:

```text
session-service/
├── src/
│   ├── main/
│   │   ├── java/com/cazka/session/
│   │   │   ├── SessionServiceApplication.java
│   │   │   ├── config/
│   │   │   ├── common/
│   │   │   │   ├── error/
│   │   │   │   ├── response/
│   │   │   │   ├── logging/
│   │   │   │   └── time/
│   │   │   ├── session/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   ├── tapevent/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   ├── lockerstate/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   └── integration/
│   │   │       ├── registry/
│   │   │       ├── telemetry/
│   │   │       └── core/
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── logback-spring.xml
│   │       └── db/manual/
│   └── test/
│       └── java/com/cazka/session/
│           ├── session/
│           ├── tapevent/
│           ├── lockerstate/
│           └── integration/
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## 14.2 Package Responsibilities

| Package | Tanggung jawab | Batas |
|---|---|---|
| `session.api` | Public API-SES-01..04 dan internal INT-SES-01..03 controllers/DTO. | Tidak mengandung business logic atau direct JPA query. |
| `session.application` | Create/check/complete/cancel/force-close use cases, transaction coordination. | Tidak mengakses tabel service lain. |
| `session.domain` | Session entity/model, status transition, rental/energy invariants, policies. | Tidak bergantung pada Spring/JPA/HTTP. |
| `session.infrastructure` | JPA entity/repository adapter dan persistence mapping. | Hanya tabel `charging_sessions`. |
| `tapevent` | Tap history write/read models dan idempotency validation. | Tidak menentukan TAP_IN/TAP_OUT sendiri; menerima inferred type dari Core. |
| `lockerstate` | Occupancy/door/lock/relay/current-session state. | Tidak memiliki admin status locker; admin status milik Registry. |
| `integration.registry` | Client/adapter untuk metadata locker/station/device. | Tidak query Registry tables. |
| `integration.telemetry` | Adapter interface/contract for baseline/final meter handoff. | Contract currently PENDING. |
| `integration.core` | Internal API security/correlation integration if needed. | Tidak menyimpan token/secret locally. |
| `config` | Spring configuration, scheduler config, security, HTTP clients. | Tidak menaruh business logic. |
| `common` | Generic exception mapping, response helpers, logger context, time utilities. | Tidak menjadi tempat menaruh domain logic antar-feature. |

## 14.3 Class/Module Responsibilities

| Class/module | Tanggung jawab | Boleh bergantung pada | Tidak boleh dilakukan |
|---|---|---|---|
| `SessionQueryController` | API-SES-01/03. | Read use cases, DTO. | Query repository langsung di controller. |
| `SessionExportController` | API-SES-02. | Export use case. | Mengubah session state. |
| `LockerStateController` | API-SES-04. | Locker state query and Registry adapter. | Mengakses Registry table. |
| `SessionInternalController` | INT-SES-01/02/03. | Session use cases. | Memproses payment langsung. |
| `CheckSessionContextUseCase` | Tentukan TAP_IN/TAP_OUT eligibility dari session ownership/context. | Session repository, locker-state repository. | Memvalidasi balance/card status. |
| `CreateSessionUseCase` | Membuat session ACTIVE, occupancy OCCUPIED, idempotency check. | Session and locker-state repository ports. | Membuat wallet transaction. |
| `CompleteSessionUseCase` | Simpan final time/energy/billing dan status COMPLETED. | Session repository, validation policies. | Menyelesaikan tanpa payment confirmation. |
| `CancelUnclosedSessionUseCase` | Membatalkan session timeout. | Session repository, timeout policy. | Membebankan fee/charge. |
| `ForceCloseSessionUseCase` | Menetapkan FORCE_CLOSED_ADMIN dan fee waiver. | Session repository, authorization context. | Mengirim direct solenoid command; Core/ESP32 flow. |
| `RecordHardwareStateUseCase` | Memperbarui operational state dari event hardware valid. | Locker-state repository. | Menjalankan relay safety; firmware yang bertanggung jawab. |
| `RecordTapEventUseCase` | Menyimpan tap result dan idempotency. | Tap-event repository. | Menyimpan raw RFID UID. |
| `SessionRepositoryAdapter` | Persistence untuk charging_sessions. | JPA. | Query table milik service lain. |
| `TapEventRepositoryAdapter` | Persistence untuk tap_events. | JPA. | Menentukan action dari hardware tanpa Core. |
| `LockerStateRepositoryAdapter` | Persistence untuk locker_operational_states. | JPA. | Menulis administrative locker status milik Registry. |
| `SessionTimeoutScheduler` | Memicu timeout processor untuk unclosed session. | Timeout use case/configuration. | Membatalkan session yang sudah memiliki rental_started_at. |
| `SessionMapper` | Mapping DTO/domain/entity. | DTO/domain/entity. | Memasukkan sensitive fields ke response. |

Class list adalah struktur implementasi yang direkomendasikan. Nama boleh disesuaikan saat coding bila responsibility dan dependency rules tetap terjaga.

## 14.4 Design Patterns

| Pattern | Penerapan | Alasan/batas |
|---|---|---|
| Repository | Session, tap event, operational state ports/adapters. | Memisahkan domain/use case dari JPA. |
| Adapter | Registry client dan meter snapshot integration. | Menahan dependency eksternal di infrastructure. |
| Strategy/Policy | Session transition/timeout policy bila aturan berkembang. | Jangan dibuat sebagai abstraction berlebihan jika hanya satu aturan sederhana. |
| Mapper | DTO ↔ domain ↔ persistence entity. | API DTO dan JPA entity tetap terpisah. |
| Dependency Injection | Constructor injection. | Standar Spring backend. |
| Transaction Script / Use Case | Create, complete, timeout transitions. | Menjaga seluruh perubahan terkait dilakukan dengan satu batas transaksi lokal. |
| Optimistic/Pessimistic Locking | Concurrent state transition. | Pilih teknik setelah diuji terhadap pola request dan database constraint; detail lock strategy masih implementation decision. |

## 14.5 Coding Style dan Naming

- Java 25, Spring Boot 4.1.1, Maven.
- Package lowercase.
- Class/interface PascalCase.
- Method/variable camelCase.
- Constant UPPER_SNAKE_CASE.
- Database table/column snake_case.
- JSON camelCase.
- Enum constants UPPER_SNAKE_CASE.
- Constructor injection.
- DTO class biasa, bukan record.
- `Optional` digunakan untuk nilai yang memang dapat tidak ada; hindari `null` return yang ambigu.
- Jangan mengirim JPA entity langsung.
- Gunakan `BigDecimal` untuk perhitungan energi/desimal bila perlu; uang tetap integer Rupiah.
- Jangan memakai `double`/`float` untuk biaya.

## 14.6 DTO, Domain Model, Entity, dan Mapper

Pemisahan:
- Request DTO untuk public/internal API input.
- Response DTO untuk API output.
- Domain model untuk session invariants/state transitions.
- JPA entity untuk database mapping.
- Mapper untuk konversi.

DTO wajib class biasa. Validasi request dilakukan pada API boundary. Sensitive fields dan raw UID tidak boleh keluar melalui response. UID hash dapat dimasking pada detail API.

## 14.7 Transaction Boundary dan Concurrency

- `INT-SES-02`: satu transaksi lokal meliputi session creation, occupancy update, dan current-session binding.
- `INT-SES-03`: satu transaksi lokal meliputi session completion dan persistence billing/meter snapshot serta perubahan state lokal yang disepakati.
- Timeout cancellation: satu transaksi lokal mengubah status ke CANCELLED_TIMEOUT, fee zero, dan association aktif dilepas sesuai state safety.
- `INT-SES-01`: read-only query; harus konsisten membaca active session/operational state.
- Unique partial indexes melindungi satu active session per card/locker.
- Gunakan conditional update/lock untuk race Tap In vs Tap Out dan scheduler timeout vs door-close event.
- Jangan menahan transaction database saat melakukan HTTP/MQTT calls.
- Tidak ada distributed database transaction lintas service.
- Idempotency adalah kewajiban, bukan sekadar optimization.

# 15. Security dan Privacy

1. Public API memerlukan authenticated OWNER/OPERATOR token sesuai Auth/Gateway security contract.
2. Internal API hanya boleh diakses Core Service identity yang berwenang; metode final service-to-service authentication masih mengikuti global pending decision.
3. Session Service tidak memiliki akses AWS Secrets Manager langsung.
4. Datasource secret diperoleh melalui Spring Cloud Config.
5. Raw RFID UID tidak disimpan dan tidak boleh dicatat di log.
6. `card_uid_hash` bukan password, namun tetap harus diperlakukan sebagai identifier yang perlu dimasking dalam observability.
7. Session response harus menyamarkan hash UID (`cardUidHashMasked`) sesuai contoh API.
8. Jangan memasukkan credential, JWT, refresh token, private key, atau secret ke log, trace, error body, CSV, atau test output.
9. Request payload tidak boleh di-log secara otomatis.
10. Audit manual override mengikuti audit ownership/contract yang masih perlu dipastikan.

# 16. Error Handling, Resilience, dan Recovery

| Kondisi | Expected handling |
|---|---|
| Session tidak ditemukan | `ERR_SESSION_NOT_FOUND` pada API detail. |
| Duplicate create request | Return original result untuk idempotency replay atau conflict sesuai kontrak. |
| Concurrent active session pada card | Reject create; tidak boleh membuat duplicate. |
| Locker sudah memiliki session ACTIVE | Reject create; `ERR_SESSION_CONFLICT` sesuai internal API lama. |
| Complete session ketika sudah completed | Return `ERR_SESSION_ALREADY_COMPLETED`; jangan memproses ulang. |
| Invalid/missing baseline meter | `total_energy_wh` tetap NULL; billing energy ditahan. |
| Final meter < initial meter | Reject finalization untuk billing dan minta pemeriksaan manual. |
| Insufficient balance | Session tetap ACTIVE; Session complete tidak dipanggil. |
| Session timeout bersamaan door close | Atomic conditional transition memastikan hanya salah satu hasil valid; exact event order policy perlu ditentukan. |
| MQTT disconnect | Session backend tidak boleh mengarang event; local relay safety tetap pada ESP32. |
| Backend restart | Load active sessions dari database; jangan membuat state/payment baru hanya karena restart. |
| Telemetry gap | Tidak diisi dengan interpolasi untuk billing; chart boleh memiliki gap. |
| Payment succeeded but lock failed | Session tetap COMPLETED; occupancy tetap OCCUPIED sampai device diambil; Registry marks OOS through approved flow. |

Retry:
- Maksimum 3 percobaan awal untuk transient failure dengan exponential backoff sesuai General PRD.
- Jangan retry business/validation rejection.
- Mutating completion retry wajib menggunakan idempotency key yang sama.
- Jangan retry complete menggunakan key baru jika hasil charge sebelumnya belum diketahui.

# 17. Configuration dan Single Runtime Environment

Session Service menggunakan satu runtime environment `development`. Developer-local execution dan Testcontainers adalah mekanisme kerja/testing, bukan environment deployment tambahan.

## 17.1 Spring YAML

Contoh:

```yaml
server:
  port: ${CAZKA_SERVER_PORT:8087}

spring:
  application:
    name: session-service
  threads:
    virtual:
      enabled: true
  datasource:
    url: jdbc:postgresql://${CAZKA_POSTGRES_HOST:localhost}:${CAZKA_POSTGRES_PORT:5432}/${CAZKA_POSTGRES_DATABASE:cazka}
    username: ${CAZKA_POSTGRES_USERNAME}
    password: ${CAZKA_POSTGRES_PASSWORD}
    hikari:
      maximum-pool-size: 15
      minimum-idle: 5
      connection-timeout: 2000
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate

cazka:
  session:
    door-close-timeout-seconds: ${CAZKA_SESSION_DOOR_CLOSE_TIMEOUT_SECONDS:60}
```

Catatan:
- Default timeout 60 detik berasal dari nilai awal yang dicantumkan pada product flow; tetap configurable.
- Role yang diizinkan mengubah timeout dan cara Config Server mengirim property harus disinkronkan dengan Dashboard/Config PRD.
- `CAZKA_POSTGRES_USERNAME` dan `CAZKA_POSTGRES_PASSWORD` adalah resolved secret properties dari Spring Cloud Config; jangan disimpan plaintext dalam source YAML.
- `application.properties` tidak digunakan.
- Session Service tidak membutuhkan `aws.iot` config jika tidak menjadi MQTT client langsung. Transport ownership saat ini `PENDING`.

## 17.2 Configuration Ownership

| Property | Tujuan | Sumber |
|---|---|---|
| `CAZKA_SERVER_PORT` | Port service default 8087 | YAML/Config Server |
| `spring.application.name` | `session-service` | YAML |
| `CAZKA_POSTGRES_HOST` | PostgreSQL host | Config Server YAML |
| `CAZKA_POSTGRES_PORT` | PostgreSQL port default 5432 | Config Server YAML |
| `CAZKA_POSTGRES_DATABASE` | Database `cazka` | Config Server YAML |
| `CAZKA_POSTGRES_USERNAME` | DB user khusus service jika disetujui | Secret dari AWS Secrets Manager melalui Config Server |
| `CAZKA_POSTGRES_PASSWORD` | DB password khusus service jika disetujui | Secret dari AWS Secrets Manager melalui Config Server |
| `CAZKA_SESSION_DOOR_CLOSE_TIMEOUT_SECONDS` | Tap In door close timeout | Config Server YAML; default awal 60 |
| Connect/read timeout internal HTTP | Service-to-service calls | Config Server YAML; exact values pending |
| `CAZKA_ENVIRONMENT` | Log/metric runtime label | `development` |

# 18. Logging, Audit, dan Observability

Implementasi logging menggunakan Logback + SLF4J. Format produksi structured JSON dengan MDC dan correlation fields.

## 18.1 Operation Logging Map

| Operation | Success | Rejection/failure | Safe context |
|---|---|---|---|
| `SESSION_CONTEXT_CHECK` | DEBUG/INFO sesuai volume | WARN untuk business rejection, ERROR untuk infrastructure failure | requestId, cardId bila valid, lockerId, sessionId, action, outcome |
| `SESSION_CREATE` | INFO | WARN untuk conflict, ERROR untuk persistence failure | requestId, sessionId, lockerId, stationId, deviceId, cardId, idempotency fingerprint |
| `SESSION_COMPLETE` | INFO | WARN untuk already completed, ERROR untuk invalid persistence/failure | requestId, sessionId, duration, status, idempotency fingerprint |
| `SESSION_TIMEOUT` | INFO | WARN untuk state race, ERROR untuk scheduler/database failure | sessionId, lockerId, configuredTimeout, outcome |
| `SESSION_FORCE_CLOSE` | INFO | WARN/ERROR sesuai hasil | actorId, sessionId, lockerId, reason category; jangan log free-text sensitif tanpa sanitasi |
| `HARDWARE_STATE_UPDATE` | DEBUG/INFO | WARN untuk invalid state transition, ERROR untuk ingestion failure | deviceId, lockerId, doorState, lockState, relayState, triggerEvent |
| `TAP_EVENT_RECORD` | INFO untuk sukses; DEBUG untuk volume tinggi | WARN untuk rejected tap | deviceId, lockerId, card hash masked, tapType, result, requestId |
| `SESSION_EXPORT` | INFO | WARN untuk invalid range, ERROR untuk export failure | actorId, date range, row count, durationMs |

## 18.2 Structured JSON Fields

Field standar:
- `timestamp`
- `level`
- `service`
- `environment`
- `logger`
- `message`
- `requestId`
- `traceId`
- `spanId`
- `operation`
- `durationMs`
- `outcome`
- `errorCode`
- `userId`
- `deviceId`
- `stationId`
- `lockerId`
- `sessionId`

Tidak semua field wajib untuk setiap log. Jangan log raw `card_uid_hash`; gunakan bentuk masked atau `cardId`.

## 18.3 Metrics

Micrometer metrics yang direkomendasikan:
- `cazka_session_created_total`
- `cazka_session_completed_total`
- `cazka_session_cancelled_timeout_total`
- `cazka_session_force_closed_total`
- `cazka_session_active_count`
- `cazka_session_create_conflict_total`
- `cazka_session_completion_rejected_total`
- `cazka_session_meter_invalid_total`
- `cazka_session_timeout_processing_duration`
- `cazka_locker_state_update_total`

Dimension/labels harus dibatasi cardinality-nya. Jangan menjadikan session UUID atau card hash sebagai metric label.

## 18.4 Tracing

- OpenTelemetry digunakan untuk request trace.
- Propagate `X-Request-Id` dan trace context pada call internal.
- Span operation names harus stabil, misalnya `session.check-context`, `session.create`, `session.complete`, `session.timeout`.
- AWS backend: CloudWatch Logs, CloudWatch Metrics, AWS X-Ray melalui CloudWatch Transaction Search.
- Retention period, SLO, alert thresholds, RTO/RPO tetap mengikuti General PRD pending items.

## 18.5 Audit Separation

- Application log bukan audit record.
- Audit manual override perlu direkam melalui owner audit log yang disepakati.
- `auth_audit_logs` dan `registry_audit_logs` tidak boleh ditulis Session Service secara langsung.
- `tap_events` adalah event/business history, bukan pengganti audit admin.

# 19. Non-Functional Requirements

| ID | Kategori | Requirement | Validasi |
|---|---|---|---|
| SES-NFR-01 | Consistency | State session tidak boleh berpindah ke terminal state lebih dari sekali. | Concurrency/duplicate tests. |
| SES-NFR-02 | Integrity | Satu card dan satu locker maksimal mempunyai satu ACTIVE session. | DB partial unique indexes. |
| SES-NFR-03 | Accuracy | Rental duration memakai `rental_started_at`, bukan `start_time`. | Unit test timing scenarios. |
| SES-NFR-04 | Energy integrity | Energy delta hanya valid bila baseline dan final meter valid. | Invalid meter integration tests. |
| SES-NFR-05 | Security | API list/detail hanya untuk OWNER/OPERATOR; internal API untuk Core identity. | Security tests. |
| SES-NFR-06 | Maintainability | Domain tidak bergantung pada Spring/JPA/HTTP/MQTT. | Architecture/code review. |
| SES-NFR-07 | Observability | Critical state transition dapat ditelusuri dengan request/trace/session ID. | Log/trace inspection. |
| SES-NFR-08 | Recovery | Active session pulih dari DB setelah restart tanpa duplicate creation/completion. | Restart failure tests. |
| SES-NFR-09 | Export safety | CSV aman terhadap formula injection dan tidak memuat raw UID. | CSV security tests. |

Target response-time, throughput, availability, dan concurrency numerik belum ditentukan; tetap `PENDING`.

# 20. Testing Strategy dan Test Matrix

## 20.1 Unit Tests

Tools: JUnit 5 + Mockito.

Test domain/use case:
- `CheckSessionContextUseCaseTest`
- `CreateSessionUseCaseTest`
- `CompleteSessionUseCaseTest`
- `CancelUnclosedSessionUseCaseTest`
- `ForceCloseSessionUseCaseTest`
- `RecordHardwareStateUseCaseTest`
- `RecordTapEventUseCaseTest`
- `RentalDurationPolicyTest`
- `EnergySnapshotValidationTest`
- `SessionStatusTransitionTest`

## 20.2 Integration Tests

Tools: Spring Boot Test + Testcontainers PostgreSQL 18.

Cakupan:
- JPA mapping ketiga tabel.
- Manual SQL migration schema.
- Unique partial indexes.
- Foreign key `current_session_id`.
- Transaction rollback/commit.
- Idempotency behavior.
- Concurrent create session.
- Concurrent completion/timeout race.
- Query list/detail/export.

## 20.3 API Contract Tests

Berdasarkan API Schema:
- `API-SES-01`: filter, date validation, pagination, authorization.
- `API-SES-02`: CSV header, date range <=365 hari, output content type.
- `API-SES-03`: detail dan reconciliation field.
- `API-SES-04`: realtime state dan Registry metadata integration.
- `INT-SES-01`: `determinedAction`, `canProceed`, ownership rejection.
- `INT-SES-02`: active creation, conflict, idempotency.
- `INT-SES-03`: valid completion, repeated completion, billing payload validation.
- `INT-SES-04`: memastikan endpoint tidak tersedia/aktif setelah dropped.

## 20.4 Hardware / MQTT Integration

- Door OPEN/CLOSED update.
- Lock LOCKED/UNLOCKED update.
- Relay ON/OFF update.
- INITIAL_BOOT reconciliation.
- Duplicate QoS 1 hardware-state delivery.
- Device disconnect/reconnect.
- Missing/stale hardware-state data.
- Pintu terbuka menyebabkan relay OFF secara lokal.
- Session state tidak berubah menjadi completed karena command publish saja.

## 20.5 Required Scenarios Affecting Session Service

| Test ID | Scenario | Expected result |
|---|---|---|
| SES-IT-01 | Valid Tap In | ACTIVE session created; occupancy OCCUPIED. |
| SES-IT-02 | Door never closes before timeout | CANCELLED_TIMEOUT; zero cost; no charge; locker waits physical safe state. |
| SES-IT-03 | Unregistered/blocked card | Session is not created; rejected tap event handling follows approved write contract. |
| SES-IT-04 | Insufficient minimum balance | Session is not created. |
| SES-IT-05 | Duplicate tap event | No duplicate session. |
| SES-IT-06 | Door opens during charging | Hardware state reflects OPEN; relay OFF is performed locally by ESP32. |
| SES-IT-07 | Successful Tap Out | COMPLETED only after Card payment success and valid meter/billing. |
| SES-IT-08 | Insufficient balance at Tap Out | Session remains ACTIVE, door remains locked, no completion. |
| SES-IT-09 | Duplicate Tap Out/complete | No second completion or duplicate financial effect. |
| SES-IT-10 | Payment success, lock failure | Session remains COMPLETED; physical occupancy remains OCCUPIED; Registry OOS via approved flow. |
| SES-IT-11 | Manual force close | FORCE_CLOSED_ADMIN, zero cost, no charge; actor/reason audit traceable. |
| SES-IT-12 | ESP32 restart during ACTIVE | Session recovered from DB; relay OFF until device/session sync. |
| SES-IT-13 | MQTT disconnect/reconnect | No offline transaction completion; device telemetry may replay with original timestamp. |
| SES-IT-14 | Meter missing/reset/final < initial | Energy total remains NULL/held; no guessed energy charge. |
| SES-IT-15 | Backend restart | ACTIVE sessions remain discoverable; duplicate create/complete prevented. |

## 20.6 Test Data and Environment

- Runtime environment hanya `development`.
- Gunakan disposable Testcontainers PostgreSQL untuk test.
- Card, device, station, locker, session, tariff, dan certificate fixture harus terpisah dari data demo aktif.
- Jangan menggunakan real secret, real private key, real customer card UID, atau AWS production resource.
- Hardware AC tests dilakukan personel kompeten dengan enclosure dan electrical protection yang sesuai.
- Tidak ada code coverage threshold numerik yang ditetapkan.

# 21. Acceptance Criteria dan Definition of Done

Session Service PRD dinyatakan terpenuhi bila:

1. Tiga tabel Session Service diimplementasikan sesuai ERD v0.4.
2. API-SES-01..04 sesuai API Schema setelah reconciliation.
3. INT-SES-01..03 sesuai internal contract yang telah difinalisasi.
4. Satu active session per card dan locker dijamin.
5. Idempotency create/complete berjalan.
6. Rental timer hanya dimulai pada first door close.
7. Energy baseline/final snapshot dapat ditelusuri dan divalidasi.
8. Insufficient payment tidak menyelesaikan session.
9. CANCELLED_TIMEOUT membebaskan seluruh biaya dan tidak melakukan charge.
10. FORCE_CLOSED_ADMIN membebaskan seluruh biaya dan membutuhkan approved internal contract.
11. `FULL_BATTERY`, `NO_LOAD`, `loadStatus`, `belowThresholdSince`, overtime, top-up, dan refund otomatis tidak aktif.
12. Tidak ada akses langsung ke tabel service lain.
13. Manual SQL migration direview dan tercatat.
14. YAML dan Spring Cloud Config Client dipakai sesuai baseline.
15. DTO Java menggunakan class, bukan record.
16. Logback JSON, MDC, metrics, dan traces diterapkan.
17. Unit/integration/API contract tests lulus.
18. Failure/recovery scenarios yang relevan lulus.
19. Pending contracts yang blocking telah disepakati sebelum fitur terkait dinyatakan production-ready.

# 22. Risks, Assumptions, dan Constraints

| ID | Risiko/asumsi | Dampak | Mitigasi | Status |
|---|---|---|---|---|
| SES-R01 | MQTT-02 subscriber ownership belum ditentukan. | Operational state tidak diperbarui konsisten atau terjadi duplicate consumer. | Tetapkan satu ownership/ingress contract sebelum integration. | PENDING |
| SES-R02 | Baseline/final meter delivery contract belum lengkap. | Session snapshot tidak lengkap; billing terhambat. | Finalisasi handoff Telemetry/Core → Session. | PENDING |
| SES-R03 | Force-close internal contract belum tersedia. | Manual unlock tidak dapat mengubah Session state secara konsisten. | Finalisasi kontrak Session force-close tanpa mengubah API-CORE-01. | PENDING |
| SES-R04 | API Schema mengandung ID string contoh, ERD UUID. | Serialization/mapping mismatch. | Reconcile identifier type. | PENDING |
| SES-R05 | API-SES-03 mengandung obsolete loadStatus/overtime fields. | UI/API menghidupkan fitur dropped. | Update schema sebelum codegen/implementation. | PENDING |
| SES-R06 | API-SES-04 memerlukan locker labels dari Registry. | Cross-service read complexity/latency. | Tetapkan Registry query contract; no direct DB join. | PENDING |
| SES-R07 | Race timeout vs door-close event. | Session mungkin salah dibatalkan. | Conditional update and transaction/locking; test event ordering. | Implementation requirement |
| SES-R08 | Current session table/index belum membatasi duplicate active session. | Double session/card/locker. | Manual partial unique indexes. | Mandatory manual SQL |
| SES-R09 | Single physical DB increases blast radius. | Service query/write yang salah dapat merusak tabel domain lain. | Least-privilege DB roles; final grants still pending. | PENDING |

# 23. Pending Decisions

| ID | Decision needed | Why needed | Blocks |
|---|---|---|---|
| SES-P01 | MQTT-02 subscriber/consumer ownership | Menentukan siapa menerima hardware-state dan memperbarui operational state. | Locker state updates |
| SES-P02 | Internal hardware-state update contract | Tidak ada endpoint internal final untuk Session operational state update. | Hardware integration |
| SES-P03 | Meter baseline/final handoff contract | ERD memiliki snapshot fields tetapi API contract belum menjelaskan pengiriman nilainya. | Accurate energy snapshot |
| SES-P04 | Internal force-close contract | Core API sudah ada, Session transition contract belum tersedia. | Manual override E2E |
| SES-P05 | Rejected tap event persistence contract | Session owns tap_events tetapi tidak ada endpoint final untuk Core mengirim rejected tap. | Complete tap history |
| SES-P06 | Session complete request final field names | API Schema masih memakai `timeCost`, `overtimeCost`, decimal money. | INT-SES-03 implementation |
| SES-P07 | UUID/identifier formats in API Schema | Contoh ID lama berbeda dari ERD UUID. | API serialization and DB mapping |
| SES-P08 | Registry integration for realtime locker states | API-SES-04 needs locker metadata/list without cross-table reads. | API-SES-04 |
| SES-P09 | Door-close timeout configuration editor role | Timeout disebut configurable via dashboard; role authorization belum final. | Dashboard config |
| SES-P10 | Scheduler interval and timeout event notification | Need to decide how Session informs Core/ESP32 after CANCELLED_TIMEOUT. | Timeout command/display flow |
| SES-P11 | Occupancy transition timing after normal Tap Out | Must wait correct physical condition, not assume payment completion equals removal. | Correct locker availability |
| SES-P12 | Database role/grant for Session tables | Least-privilege final role. | Shared DB security |
| SES-P13 | Internal service authentication | Secure Core-to-Session calls. | Internal API access |

# 24. Reconciliation dan Change Impact

| Source artifact | Current issue | Required action | Affected component |
|---|---|---|---|
| API Schema `API-SES-03` | `loadStatus`, `belowThresholdSinceWib`, `overtimeCostRp`, `timeCostRp`, monetary decimal examples. | Remove dropped fields, rename to rental cost, use integer Rupiah. | Dashboard, Session, Core, Telemetry |
| API Schema `INT-SES-02` | Example ID formats do not match UUID ERD. | Align IDs to UUID/string representation consistently. | Core, Session, Registry, Card |
| API Schema `INT-SES-03` | Old billing fields and lacks explicit snapshot timestamp/field reconciliation. | Rework approved request shape. | Core, Billing, Session |
| API Schema `INT-SES-04` | FULL_BATTERY/NO_LOAD load-status endpoint. | Remove/deactivate. | Telemetry, Session |
| MQTT Catalog MQTT-02 | Subscriber ownership and Session update handoff unclear. | Clarify consumer/provider/route without changing topic or payload unapproved. | Core, Session, ESP32 |
| MQTT Catalog MQTT-03 | Baseline/final reading relation to Session snapshot not fully specified. | Add/clarify contract only after approval. | Telemetry, Session, ESP32 |
| ERD v0.4 | Current three Session tables and indexes. | Keep; review required constraints in manual SQL. | Session |
| Enum Catalog | Old `LoadStatus` values remain in source artifact. | Mark/remove active FULL_BATTERY/NO_LOAD; retain current approved SessionStatus. | Session, Telemetry |
| Core PRD | Calls existing session APIs; some force-close/rejected event interactions pending. | Align internal contract decisions. | Core, Session |
| Billing PRD | Billing calculation interface pending. | Define stable breakdown payload and snapshot handoff. | Billing, Core, Session |
| Integration Test PRD | Requires full tap/timeout/restart/failure scenarios. | Map required tests to final internal contracts. | Integration Test |

# 25. Glossary

| Istilah | Definisi |
|---|---|
| Charging session | Satu periode penggunaan locker untuk mengisi daya gadget customer. |
| ACTIVE | Session sedang berlangsung. |
| COMPLETED | Session selesai normal setelah payment sukses. |
| CANCELLED_TIMEOUT | Session dibatalkan karena pintu tidak pernah ditutup dalam batas waktu. |
| FORCE_CLOSED_ADMIN | Session diakhiri secara paksa melalui manual override; biaya dibebaskan. |
| Rental start | Waktu pintu pertama kali berhasil tertutup. |
| Energy baseline | Accumulated meter reading saat relay benar-benar ON. |
| Final meter | Accumulated meter reading saat Tap Out. |
| Operational state | Occupancy, door, lock, relay, dan current session. |
| Idempotency key | Identifier yang mencegah operasi diproses berulang. |
| Logical ownership | Kepemilikan tabel oleh service tertentu di dalam satu database fisik bersama. |

# 26. Review Notes

1. PRD ini menggunakan General & Engineering PRD v1.1, API Schema, ERD v0.4, Enum Catalog, dan MQTT Catalog.
2. Ownership data mengikuti tiga tabel `locker_operational_states`, `charging_sessions`, dan `tap_events`.
3. Session Service tidak melakukan debit saldo; Card Service menjadi pemilik wallet/payment.
4. Session Service tidak menghitung tarif; Billing Service menjadi pemilik billing calculation.
5. Core menjadi orchestrator dan menentukan TAP_IN/TAP_OUT berdasarkan context.
6. API-SES-03 dan INT-SES-03 memiliki contoh lama yang wajib direkonsiliasi sebelum implementasi final.
7. Kontrak hardware-state ingestion, meter snapshots, rejected tap recording, force close, dan timeout notification sengaja tetap PENDING.
8. Status dokumen adalah Draft for Review sampai seluruh pending decisions yang menghalangi implementasi disepakati.
