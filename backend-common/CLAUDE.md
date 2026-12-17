# backend-common — shared Java domain library

Plain `java-library` (no main class) used by `admin-console/backend` and `client-console/backend` — both run against the
same database. Package root `com.weddingevent.common`. Lombok `@Getter/@Setter` on entities.

| Path | Contents |
|---|---|
| `domain/` | JPA entities extending `BaseEntity` (UUID id, `createdAt`, `updatedAt`); studio-only ones extend `StudioOwnedEntity` (`@TenantId studioId`, ADR-0001). Platform: `Studio`. Studio: `User`, `StaffMember`, `StaffTask`, `ServicePackage`, `Booking`, `Asset`, `AssetReservation`, `Lead`, `Contract`, `PaymentTransaction`, `Notification`, `StudioSettings` (one row per studio, key `studio_id`). Mobile: `WeddingPlan` (+ `BudgetItem`, `PlanTask`), `Guest`, `PlanSyncCode`, `EmailOtp`, `RefreshToken`, `DeviceToken`, `VendorProfile`, `QuoteRequest` → `VendorProject`, `ChatRoom`, `ChatMessage` |
| `domain/enums/` | One enum per file; values exactly as the spec (§1.6 state machines). Stored as `VARCHAR` (`@Enumerated(EnumType.STRING)`) |
| `repository/` | Spring Data repositories, **one top-level interface per file** (nested interfaces are not scanned). Projection interfaces may be nested |
| `api/ApiResponse` | Envelope `{success, code, message, data, errors}`: `ApiResponse.ok(data[, message])`, `FieldError(field, message)` |
| `api/PageResponse` | Page shape of spec §1.2 `{items, page, size, totalElements, totalPages}`: `PageResponse.of(page, mapper)` |
| `exception/` | `AppException.badRequest/conflict/unauthorized/forbidden(code, message)`, `AppException.invalidField(field, message)` (400 with one field error, for rules annotations can't express), `AppException.conflict(code, message, data)` (409 with `data`, e.g. `{existingId}`), `ResourceNotFoundException`, `GlobalExceptionHandler` (validation → 400 `BAD_REQUEST` + field errors, optimistic lock → 409 `CONCURRENT_MODIFICATION`) |
| `support/CodeGenerator` | Display codes numbered per studio in `studio_counters`: `next(Code.CONTRACT, studioId)` → `HD-001` |
| `tenant/` | `StudioTenant` (thread's explicit studio, `ROOT` sees all, `NONE` sees nothing, `callAs/runAs/callAsRoot`) and `StudioTenantResolver` (Hibernate resolver; each backend registers it with its own default) |
| `util/VndFormatter` | `vnd(BigDecimal)` → `245.000.000đ`, `date(LocalDate)` → `dd/MM/yyyy` |
| `src/main/resources/db/migration/` | **Flyway migrations — the only way the schema changes.** Rules: `src/main/resources/db/README.md` |

## Recipe: new table / column
1. Add `V{n}__lower_snake_case.sql` with `n` = highest existing version + 1 (`MigrationConventionsTest` enforces naming and no gaps).
   Never edit, rename or delete an existing migration. Add columns nullable or with a default; tighten later.
2. Update/add the entity: column names via `@Column(name = "snake_case")`, money `BigDecimal` ↔ `NUMERIC(15,0)`,
   dates `LocalDate`, timestamps `Instant` ↔ `TIMESTAMPTZ`, enums as strings. Business times `LocalTime` ↔ `TIME` hold the
   Vietnam time as entered: both apps pin the JVM zone to `Asia/Ho_Chi_Minh` (Application class) and must **not** set
   `hibernate.jdbc.time_zone` (it shifted `TIME` values, #33; `TimeZoneStorageTest` guards this). Hibernate runs `ddl-auto=validate`,
   so any mismatch fails application startup and the integration tests.
3. Business state transitions belong on the entity (e.g. `Contract.applyPayment`), not in controllers.
4. Repository queries: derived names or JPQL `@Query` with named `@Param`s; filter "active" rows explicitly (e.g. not `CANCELLED`).

## Rules
- Shared database, two audiences: `users.role` is null for a mobile account that hasn't picked a role; `notifications`
  with `studio_id` belong to the admin console (with `recipient_user_id` too: to one account only), without it to a mobile
  user's inbox — every query filters on the studio or the recipient (see `NotificationRepository`). A change must keep **both** backends' builds green.
- No Spring Boot auto-configuration or web controllers here — only domain + shared infrastructure.
- No demo data in migrations (the admin backend's `DemoDataSeeder` does that); reference rows the app needs are fine.
- Check: `./gradlew :backend-common:build` plus both service builds (`:admin-console:backend:build`,
  `:client-console:backend:build`) — each applies every migration and validates the entities it uses.
