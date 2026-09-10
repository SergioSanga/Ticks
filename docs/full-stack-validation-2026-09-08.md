# Full-Stack Validation - 2026-09-08

Follow-up fixes, deployment prerequisites and new results are in
[the September 9 report](full-stack-validation-2026-09-09.md). This document preserves
the initial failed run rather than replacing it with later passing results.

## Scope

Requested after review feedback about gateway changes, Docker healthcheck removal and unrelated task changes in the authentication MRs.

- Backend commit: `963a2f8`.
- Frontend commit: `7894d4f`.
- Branch in both repositories: `bugfix/auth-recovery-and-sessions`.
- Both develop references were fetched before completing the review.
- Tested the checked-out MR branches, not a simulated merge with the latest develop.

## Results

`docker compose up -d --build` completed successfully with the committed Dockerfiles and Compose configuration. All eight Java images built. The build skips tests, so build success is not a test-suite result.

The complete backend stack was started: Config Server, Eureka, gateway, auth, message, workspace, notification, file, their databases, Redis, Kafka, ZooKeeper, MinIO and MailHog. The frontend was started separately at `http://127.0.0.1:4200`.

All six gateway/business applications registered UP in Eureka. Direct Actuator calls inside the auth, message, workspace, file and notification containers returned UP at their actual dynamically assigned ports. Gateway and the infrastructure containers with configured healthchecks reported healthy.

However, actual public gateway calls failed:

| Request | Result |
| --- | --- |
| POST /api/v1/auth/register, valid new test account payload | 404 |
| POST /api/v1/auth/register, empty payload | 404 |
| POST /api/v1/auth/login, empty payload | 404 |
| GET /api/v1/users/check-username?username=stack_probe | 404 |
| OPTIONS /api/v1/auth/register, Origin http://localhost:4200 | 403, no Access-Control-Allow-Origin |

The effective `/actuator/gateway/routes` response contains old paths such as `/api/auth/**` and `/api/users/**`, rather than the frontend's `/api/v1/...` contract. Config Server overrides the routes packaged in the gateway. The loaded external configuration version was `04ed28e68e1ef057df2e1c6a866dd4ef6712638d`. Aligning only the checked-in gateway YAML does not fix the effective deployed configuration. The rejected CORS preflight also requires checking the effective production-profile allowlist.

Auth logs additionally show `TransactionRequiredException` from `RateLimitFilter.cleanupOldEntries` calling `LoginAttemptRepository.deleteByCreatedAtBefore` without an active transaction. This scheduled cleanup failure does not make Actuator report DOWN.

Frontend Jest was rerun: 33 suites, 229 tests passed. These tests do not certify the broken full-stack routes.

## Coverage Boundary

A temporary real-backend smoke script was prepared at `/tmp/ticks-full-stack-smoke.cjs` for registration, confirmation mail, login, workspace/channel creation, messages/replies, task CRUD, upload to MinIO, notification listing, authenticated STOMP and desktop/mobile task creation with reload.

The script stopped at its first registration assertion (404). None of its subsequent business or browser assertions ran. Previous successful authentication browser tests used local services with Config Server disabled; they do not validate this Compose deployment with external production configuration. Real Google account login remains unverified.

## Review Feedback

- Gateway changes are authentication-related: access-token purpose enforcement, protection of MFA settings and rejection of spoofed identity/client-IP headers. Because this is shared infrastructure, all consumers and effective deployment configuration need validation.
- Backend commit `56d9208` removes healthchecks from auth, message, workspace, notification and file Dockerfiles. Their former checks assumed fixed ports while the applications default to `SERVER_PORT=0`. Removing the checks avoids misleading unhealthy states but also removes container health monitoring. Agree on and test a real health endpoint/port strategy before merging that change.
- Frontend commit `4b88b1a` contains changes outside auth. Normalizing both versions with the same Prettier configuration shows seven of ten changed task files are formatting-only, including tasks.store.ts and the task page. Three files have actual UI changes: task-detail HTML/SCSS and task-modal HTML. These include a button backdrop, keyboard event handling and a read-only channel input. They are not all whitespace changes and were not functionally verified in this blocked run.
- Separate unrelated formatting/accessibility and Docker work from the auth MR, or explicitly review and validate those surfaces. No existing commits were removed or rewritten during this investigation.

## Local Environment Repairs

The pre-existing auth database container had no Docker network attachment. Only that container was recreated, preserving its Compose volume. Kafka initially failed with a stale ZooKeeper NodeExistsException and was restarted after ZooKeeper stabilized. No database volumes were deleted, no unrelated project containers were started/stopped, and no security controls or route settings were overridden to produce a passing result.

## Merge Recommendation

Do not claim the complete application is verified or approve these MRs solely on the earlier test counts. First resolve the effective Config Server route/CORS mismatch, the scheduled cleanup transaction error, healthcheck strategy and unrelated MR scope; then rerun full-stack business and browser tests. Starting every container is necessary for this validation but not sufficient to establish functional correctness.
