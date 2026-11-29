# CAZKA Session Service (`session-service`)

Microservice pengelola lifecycle charging session (`charging_sessions`), riwayat tap RFID (`tap_events`), dan state operasional fisik locker (`locker_operational_states`) pada port `8087`.

## Konfigurasi & Menjalankan Lokal
1. Jalankan `Infrastructure` Config Server pada port `8888` (`profile=native`) yang menyediakan [session-service.yml](../Infrastructure/config/session-service.yml).
2. Pastikan database PostgreSQL 18 `cazka` berjalan dan eksekusi manual [001__create_session_tables.sql](src/main/resources/db/manual/001__create_session_tables.sql).
3. Verifikasi build & test:
   ```bash
   ./mvnw spotless:apply clean verify
   ```
