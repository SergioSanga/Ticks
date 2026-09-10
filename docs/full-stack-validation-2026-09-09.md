# Full-Stack Validation Follow-up - 2026-09-09

## Scope and deployment requirements

This follows the failed run documented in `full-stack-validation-2026-09-08.md`.
Backend and frontend remain on `bugfix/auth-recovery-and-sessions`. The external
`config` repository has local commit `2ed5302` on `bugfix/auth-gateway-contract`.
That configuration branch has NOT been pushed or deployed remotely. The full-stack
tests use Config Server's real Git backend with a disposable local clone of it.
No authentication filter, rate limit or business permission was disabled.

Deploy the gateway configuration change alongside the backend. Otherwise Config
Server still overrides packaged routes with the old remote `/api/...` paths.
Set production `CORS_ALLOWED_ORIGINS` and `S3_PUBLIC_ENDPOINT` to the actual HTTPS
browser and storage origins. The Compose defaults are for local development only.

## Fixes and reproduced failures

- External gateway routes returned 404 for the frontend `/api/v1/...` contract.
  The config branch aligns all nine routes, including files and WebSockets.
- CORS rejected the local browser and workspace-scoped requests. Compose now
  supplies the allowlist; gateway permits `X-Workspace-Id`, while rejecting
  untrusted origins and client-supplied `X-User-Id`.
- Scheduled login-attempt cleanup failed without a transaction. The repository
  delete is transactional and has a real persistence regression test.
- Five business-service Dockerfiles had lost healthchecks. They now have a
  default `SERVER_PORT` and checks against that same configurable port. Native
  Java runs still retain their existing random-port default.
- Creating a task with an assignee failed on the existing PostgreSQL database:
  legacy `task_assignees.assigned_at` was NOT NULL without a default, but the
  Audit refactor stopped writing it. The optional SQL compatibility migration
  adds a timestamp default only when the old column exists. It preserves rows,
  historical timestamps and compatibility with the older entity. This is a
  schema upgrade issue, not a consequence of JWT validation.
- Uploads failed because the local MinIO bucket did not exist. A one-shot,
  idempotent Compose initializer creates `ticks-files` without public access.
- Signed downloads used the internal Docker hostname `minio`, which browsers
  cannot resolve. The presigner now supports a separate public endpoint while
  uploads retain their internal endpoint. When unset, existing behavior remains.

## Reproduction

Prerequisites: Docker Compose, local config repository with commit `2ed5302`,
backend `.env`, Node 22+, and frontend dependencies/Chromium installed.
From the backend repository, use a new disposable clone path:

```bash
git clone --no-hardlinks --branch bugfix/auth-gateway-contract ../config /tmp/ticks-config-validation
export LOCAL_CONFIG_CHECKOUT=/tmp/ticks-config-validation
docker compose -f docker-compose.yml -f docker-compose.local-config.yml up -d --build --wait --wait-timeout 180
docker compose exec -T workspace-db sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < scripts/sql/task-assignee-legacy-timestamp.sql
E2E_REAL_BACKEND=true node scripts/full-stack-smoke.mjs
```

The SQL change is explicit, not run automatically on production startup. Review
it against the target database before deployment. On a fresh schema without the
legacy column it is a no-op. No database volumes were removed during testing.

After a cold start, Eureka clients need time to refresh their discovery caches;
an early run returned 503 at auth and 502 between message/workspace services.
These cleared after registration propagation. Kafka also required a restart
after a stale ZooKeeper session caused NodeExistsException; no Kafka data was deleted.
Do not treat those initial failed runs as passes. Run the smoke test only once
the services and discovery have settled. Run browser and API suites sequentially:
they share the real login rate-limit IP window.

From frontend, start `npm start -- --host 127.0.0.1 --port 4200`, then:

```bash
E2E_BASE_URL=http://127.0.0.1:4200 E2E_REAL_BACKEND=true npx playwright test password-reset.backend.spec.ts google-auth.spec.ts password-reset.spec.ts tasks.backend.spec.ts --project=chromium --project="Mobile Chrome" --workers=1 --reporter=line
```

This environment used a temporary Playwright config selecting `channel: chromium`
for both projects, because the available full Chromium works here. The repository
tests are unchanged in intent; no forced clicks or API response mocking was used
in the real-backend task/auth tests. Google-specific tests explicitly mock the SDK
contract and are not proof of a real Google account login.

## Final results

- Frontend Jest: 33 suites / 229 tests passed; lint and production build passed.
  Build retains warnings about channel stylesheet size and STOMP CommonJS.
- Backend: 452 tests passed: auth 194, gateway 30, message 158, workspace 67,
  file 3. Message/workspace were rerun with `mvn clean test` to exclude stale
  compiled classes and reports left from older branches.
  Mockito-based suites required execution outside the restricted sandbox.
- Authentication browser suite: 12 tests passed across desktop and mobile,
  including real registration/mail confirmation, login, MFA, session refresh,
  reset-code lockout, password reset, logout and CORS.
- Task browser suite: 2 tests passed, creating/editing/reloading/deleting tasks,
  opening/closing details and verifying the dialog fits the viewport. Screenshots
  were inspected after the entrance animation completed.
- The API smoke passed registration, email, login, profile, workspace/channel
  creation, messages/replies, task create/update/read/delete, upload/list,
  notification listing and authenticated STOMP. A subsequent stronger check
  confirmed persisted reply counts and exposed the signed-download hostname issue.

- Final smoke with the rebuilt file-service: PASS, including the persisted thread
  count and an actual signed download from outside Docker, HTTP 200 and exact
  uploaded content. Fixture workspace: `c903df8c-ffdc-4fcf-b326-1c70b4af2e91`.
- Final Compose `up -d --wait --wait-timeout 180` using the tracked local-config
  override passed. All five restored business-service healthchecks are healthy.
  MinIO initializer completed successfully on repeated starts. The SQL migration
  was run twice successfully to check idempotence.
- Auth logs contain no recurrence of the original transaction cleanup failure
  during the observed ten-minute window. `git diff --check` and Node syntax
  validation passed. No new push was performed during this follow-up.

## Remaining boundaries

Real Google account login still requires the project's Google Cloud configuration
and a permitted interactive test account. The automated Google token/SDK tests do
not replace it. Notification listing and a STOMP connection do not certify every
notification delivery scenario or permission combination. No load test or simulated
merge with the latest develop was performed. Existing unrelated task formatting/UI
commits were not removed or rewritten. Test accounts/workspaces/files remain as
isolated local fixtures; only the tasks created by successful CRUD tests were deleted.

There is a separate task-event consistency risk: during the reproduced database
rollback, a task-assigned event was logged as published before the SQL commit failed.
TaskServiceImpl publishes inside its transaction. Delivery atomicity on rollback
was not changed by the schema compatibility fix and needs a dedicated review/test
before claiming reliable notification behavior under transaction failures.

Passing these checks reduces risk; it does not establish that every feature is bug-free.
