# Blood Donor Finder Database Design

## Scope

The schema supports the normalized persistence foundation and session-based account authentication. It does not implement dashboards, donor matching, notification delivery, or application feature workflows.

The schema is managed by immutable Flyway migrations [`V1__initial_schema.sql`](src/main/resources/db/migration/V1__initial_schema.sql), [`V2__add_authentication_and_hospital_scope.sql`](src/main/resources/db/migration/V2__add_authentication_and_hospital_scope.sql), and [`V3__operational_audit_and_moderation.sql`](src/main/resources/db/migration/V3__operational_audit_and_moderation.sql). Hibernate runs with `ddl-auto=validate`, so it checks the migrated schema without creating or altering production tables.

## Tables and Responsibilities

| Table | Purpose | Important constraints |
|---|---|---|
| `users` | Account identity, BCrypt password hash, role, staff assignment, and account-state audit | Unique email; role check; hospital and status-reviewer foreign keys |
| `admin_bootstrap_state` | Singleton state for one-time initial administrator provisioning | Check restricts row to `id = 1`; completion reviewer foreign key |
| `donors` | Donor-specific blood group, availability, and location data | One donor profile per user; blood group and availability checks |
| `hospitals` | Hospitals where requests or donations can be fulfilled | Required name and address; active flag |
| `blood_requests` | Requests for a blood group and number of units | Requester required; positive units; status and urgency checks |
| `request_responses` | A donor’s response to one blood request | Unique request/donor pair; response status check |
| `donations` | Completed, staff/admin-verified donation records | Donor and date required; unique donor/request; immutable recorder and timestamp |
| `notifications` | Messages addressed to a user | Recipient required; unread index |
| `user_reports` | Reports submitted about users or requests | Reporter required; moderation state and reviewer audit |
| `report_moderation_actions` | Append-only moderation decision and suspension history | Required report, reviewer, action, reason, and timestamp |

## Relationships

| Relationship | Cardinality | Database implementation |
|---|---:|---|
| User → Donor | 1 to 0..1 | `donors.user_id` is a non-null unique foreign key |
| Hospital → User (staff assignment) | 1 to many, optional | Nullable `users.hospital_id` |
| User → BloodRequest | 1 to many | `blood_requests.requester_id` |
| Hospital → BloodRequest | 1 to many | Nullable `blood_requests.hospital_id` |
| BloodRequest → RequestResponse | 1 to many | `request_responses.request_id` |
| Donor → RequestResponse | 1 to many | `request_responses.donor_id` |
| Donor → Donation | 1 to many | `donations.donor_id` |
| BloodRequest → Donation | 1 to many, optional | Nullable `donations.request_id` |
| Hospital → Donation | 1 to many, optional | Nullable `donations.hospital_id` |
| User → Notification | 1 to many | `notifications.recipient_id` |
| User → Report as reporter | 1 to many | `user_reports.reporter_id` |
| User → Report as reported user | 1 to many, optional | Nullable `user_reports.reported_user_id` |
| BloodRequest → Report | 1 to many, optional | Nullable `user_reports.request_id` |
| User → Donation as recorder | 1 to many, optional | `donations.recorded_by_user_id` |
| User → Report moderation action | 1 to many | `report_moderation_actions.reviewer_id` |
| Report → Moderation action | 1 to many | `report_moderation_actions.report_id` |

The Java model intentionally keeps these relationships unidirectional from dependent entities to their owners. Parent entities do not expose collection fields. This avoids circular JSON serialization, reduces accidental eager graph loading, and keeps the first-phase entities easy to understand.

## Keys, Indexes, and Uniqueness

- Every table has a generated `BIGINT` identity primary key.
- `users.email` is unique and indexed by the unique constraint.
- `users.password_hash` stores BCrypt output only; no plaintext password column exists.
- `users.hospital_id` is indexed to scope hospital-staff access.
- `donors.user_id` is unique to enforce one donor profile per user.
- `(request_responses.request_id, request_responses.donor_id)` is unique to prevent duplicate responses.
- Donor search indexes cover blood group, availability, and city.
- Request indexes cover status/urgency, blood group, requester, and hospital.
- Response indexes cover request/status and donor.
- Donation indexes cover donor/date and request.
- `(donations.donor_id, donations.request_id)` is unique, preventing a second completed record for the same donor/request pair.
- The singleton bootstrap row is locked with `PESSIMISTIC_WRITE` while initial administrator provisioning occurs.
- Account active state records when, why, and by whom activation changed.
- Report moderation actions are append-only; reports and their action history are never deleted by moderation.
- Notification indexes cover recipient/read state and creation time.
- Report indexes cover resolution state, reporter, and reported user.

## Enum Storage

The JPA entities use `@Enumerated(EnumType.STRING)` so values remain readable and stable if enum ordering changes. The migration stores the values as `VARCHAR` columns with `CHECK` constraints.

- `UserRole`: `USER`, `ADMIN`, `HOSPITAL_STAFF`
- `BloodGroup`: eight standard ABO/Rh combinations
- `AvailabilityStatus`: `AVAILABLE`, `UNAVAILABLE`, `PAUSED`
- `RequestStatus`: `OPEN`, `PARTIALLY_FULFILLED`, `FULFILLED`, `CANCELLED`, `EXPIRED`
- `UrgencyLevel`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
- `ResponseStatus`: `PENDING`, `ACCEPTED`, `DECLINED`, `WITHDRAWN`, `COMPLETED`
- `ReportModerationStatus`: `PENDING`, `RESOLVED`, `DISMISSED`
- `ReportModerationActionType`: `RESOLVED`, `DISMISSED`, `SUSPENDED_REPORTED_USER`

## Configuration and Migration Rules

- Runtime PostgreSQL credentials are supplied through `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables. The Render/Neon deployment must provide these values externally; no production credentials are stored in the repository.
- No password is hardcoded in application configuration. User passwords are BCrypt-hashed by the registration service before persistence.
- Runtime schema management is Flyway-driven and Hibernate validation-only.
- Tests use an in-memory H2 database in MySQL compatibility mode and execute the same Flyway migration; that compatibility setting is for tests only, not the deployed database engine.
- The legacy opt-in MySQL integration profile and [`MYSQL_VERIFICATION.md`](MYSQL_VERIFICATION.md) remain from earlier work but are not the current PostgreSQL/Neon deployment path.
- The integration tests use the same Flyway V1–V3 schema in isolated H2 databases. This validates mappings, constraints, transactional service paths, and audit persistence, but does not constitute real PostgreSQL/Neon verification.

## Object-Oriented Design Notes

- **Encapsulation:** entity state is private and changed through focused getters/setters rather than public fields.
- **Abstraction:** repositories expose persistence operations through Spring Data interfaces rather than SQL in application code.
- **Composition:** `Donor`, `BloodRequest`, `RequestResponse`, `Donation`, `Notification`, and `Report` compose references to `User`, `Hospital`, or other domain entities.
- **Polymorphism-ready domain vocabulary:** enums provide a constrained type for roles, blood groups, statuses, and urgency instead of unvalidated strings in Java code.
- **Single responsibility:** entities represent persisted state; repositories represent persistence access; services implement business rules, registration, and authorization decisions.

## Current Boundaries

- Public registration creates only `USER` accounts. The first administrator can be provisioned exactly once with `APP_ADMIN_BOOTSTRAP_TOKEN`; the token is constant-time compared, never logged, and cannot be reused after bootstrap completion. Administrators create hospital-staff accounts and assign them to active hospitals.
- `password_hash` is nullable only to preserve users created before V2; accounts without a hash cannot authenticate until a password is securely set.
- Login and registration pages were added, but no application feature dashboards or forms were added.
- No fake users, donors, hospitals, requests, or notifications were inserted.
- No cascade deletes were configured; service-layer decisions should explicitly control lifecycle operations in a later phase.
- No spatial coordinates or distance-search implementation were added yet; the donor profile currently stores a city for the initial normalized model.
