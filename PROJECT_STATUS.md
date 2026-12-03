# Blood Donor Finder — Project Status

**Updated:** 2026-12-03
**Phase:** PostgreSQL deployment follow-up

## Summary

The Blood Donor Finder is now a session-secured Spring MVC application with core donor workflows plus administrator, hospital-staff, audited donation, and report-moderation operations. It uses Java 25, Spring Boot 3.5.16, Flyway, PostgreSQL runtime configuration, authentication, and the existing domain architecture.

The deployed Render/Neon database has not been accessed from this workspace: no deployment URL or Neon credentials are present here. The production configuration uses `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` with the PostgreSQL JDBC driver and Flyway PostgreSQL support. Tests run against isolated H2 data with Flyway V1–V3, so they do not constitute a real Neon verification.

## Completed Work

- Flyway-managed normalized data model with Hibernate schema validation.
- BCrypt registration, session authentication, CSRF protection, and `USER`, `ADMIN`, and `HOSPITAL_STAFF` authorization.
- Authenticated dashboard distinguishes ordinary users from donors: users without a donor profile are guided to create one instead of being offered donor-only request and donation-history links.
- Donor profile creation, view, update, and availability management derived from the current session user.
- Authenticated donor search by blood group, availability, and city with privacy-safe summaries only.
- Blood request creation, list, update, and cancellation for the authenticated requester.
- Donor-facing active-request listing that excludes requester identity and private contact data.
- Accept/decline response flow, personal response history, and secure withdrawal.
- Notification listing and recipient-scoped mark-as-read actions.
- Current donor’s donation history.
- One-time atomic administrator bootstrap gated by `APP_ADMIN_BOOTSTRAP_TOKEN`; public registration cannot create an administrator.
- Administrator user listing, activation/suspension with actor, timestamp, and reason; suspended accounts cannot log in.
- Administrator hospital creation and hospital-staff account provisioning for active hospitals.
- Hospital-staff dashboard showing only assigned-hospital requests and allowing controlled operational status transitions.
- Staff/admin-only completed-donation recording. The server derives recorder identity and staff hospital, requires an accepted donor response, locks the request, records immutable audit fields, and prevents duplicate donor/request donation records.
- Authenticated report submission, administrator moderation, append-only decision history, and optionally audited account suspension.
- Updated landing-page actions and navigation; no `href="#"` placeholder controls remain.

## Privacy and Security Controls

- Public routes are limited to the landing page, login, registration, and static assets. All web workflows require authentication.
- Controllers derive identity from `CurrentUserService`; browser-supplied ownership IDs are not used.
- Full blood-request details are available only to the requester, administrators, or assigned hospital staff.
- Donor-facing request cards use `AvailableBloodRequestResponse`, which omits requester ID, name, email, phone, and hospital contact data.
- Donor search cards omit email and phone details.
- Profile, notification, donation-history, and response operations are constrained to the authenticated record owner; administrators retain their existing service-level authority.
- Browser forms use POST plus Spring Security CSRF tokens and redirect-after-post.
- Concurrent donor submissions are serialized per blood request with a pessimistic database lock. The existing unique `(request_id, donor_id)` constraint remains the database backstop; duplicate or repeated decisions cannot create a second response record. Response state changes lock the response row and reject invalid terminal/repeated transitions.

## Controller and Page Architecture

| Area | Controller | Routes/pages |
|---|---|---|
| Navigation | `DashboardController` | `/dashboard` |
| Donor profile | `DonorController` | `/donor/profile`, create/edit, availability update |
| Donor search | `DonorSearchController` | `/donors` |
| Request management | `BloodRequestController` | `/requests`, create/edit/cancel |
| Donor responses | `RequestResponseController` | available requests, own responses, respond/withdraw |
| Notifications | `NotificationController` | `/notifications`, mark read |
| Donation history | `DonationController` | `/donations` |

## Database and Backend Status

The database schema is Flyway version 3. V3 adds account-state audit fields, the atomic admin-bootstrap singleton, donation-recorder audit fields and unique donor/request protection, moderation state, and append-only report-moderation actions. V1 and V2 remain unchanged. Controllers reuse services and DTOs rather than directly manipulating repositories.

`RequestResponseService` now uses `PESSIMISTIC_WRITE` reads for request-scoped response creation and response status updates. This ensures response decisions are transactional and race-safe within a database that supports row locks.

## Testing Status

Executed with Java 25 and Maven 3.10.2:

- Phase 6 adds `PhaseFiveEndToEndIntegrationTests`, a Spring Boot/H2/Flyway integration suite with real repositories, services, method security, MVC forms, and persisted audit data.
- `mvn clean test -q` completed with 43 total tests: 42 passed, 0 failed, 0 errored, and 1 skipped (the legacy opt-in real-MySQL test).
- Coverage includes one-time admin bootstrap, duplicate bootstrap denial, BCrypt bootstrap credentials, admin hospital/staff provisioning, CSRF rejection, hospital request isolation, status transitions, donation verification/audit, duplicate prevention, concurrent donation verification, report moderation, suspension, action history, and unauthorized-service denial.
- The test suite continues to use isolated transactional data. The concurrent donation test intentionally runs outside the test transaction and verifies that two real service transactions persist only one donation.
- No real PostgreSQL/Neon test ran from this workspace because the required database endpoint and credentials were not supplied.
- Existing context, persistence, service, and authentication tests continue to pass.
- New MVC/integration coverage verifies donor profile creation and availability, authenticated search and contact privacy, request creation/cancellation/validation, cross-user request denial, donor response privacy, duplicate response prevention, cross-donor denial, recipient-scoped notification reads, donation-history isolation, and the no-profile redirects for Donation History and Available Requests.
- Focused tests also passed after each implementation stage.

Mockito/Byte Buddy and explicit H2 dialect messages remain informational. PostgreSQL/Neon connectivity has not been verified from this workspace.

## Remaining Work

- Password reset and administrator account recovery.
- A richer hospital-selection UI for request creation and staff coordination of accepted donors.
- Email/SMS notification delivery, rate limiting, and a real PostgreSQL/Neon verification run.
- PostgreSQL-specific rollback and concurrent-donation lock verification remain pending a supplied disposable PostgreSQL/Neon database.
- Browser-level tests for every validation-error rendering and user-facing content assertion can be expanded as the operational UI evolves.
- Medical eligibility, blood compatibility, and crossmatching remain qualified-medical-professional decisions, not software matching outcomes.

## Modified and Created Files in Phase 5

- Migration: V3 operational audit and moderation (V1/V2 unchanged)
- New services: administrator bootstrap, account administration, hospital management, and hospital operations
- Updated donation and report services; updated security account loading
- Controllers/templates for administrator bootstrap, admin user/staff/hospital/report operations, hospital staff dashboard, donation recording, and report submission
- Legacy opt-in MySQL profile, integration test, and verification instructions (not the current PostgreSQL deployment path)
- Phase 6: `PhaseFiveEndToEndIntegrationTests` for operational E2E coverage
