# Authentication Review - 2026-09-07

## Verified Fixes

- Access, refresh and email-verification JWTs have distinct purposes. The gateway and message WebSocket validator accept only access tokens with a UUID subject and expiration. Refresh rejects access and verification tokens.
- Malformed verification JWTs return an authentication error instead of an unhandled parser exception.
- Unknown login identifiers return bad credentials, not a transaction rollback error. The read-only user lookup no longer marks the surrounding login transaction rollback-only for UsernameNotFoundException; a real transactional regression test reproduces and covers the fix.
- Public gateway routes discard client-supplied identity headers. MFA settings and code sending require authentication at the gateway.
- Google verification uses Spring Security's Nimbus JWT decoder with Google's HTTPS signing-key endpoint, RS256 signature checks, cached keys and key rotation. Connection/read timeouts are 2/3 seconds. It fails closed without a client ID and validates issuer, audience, authorized party, expiration, subject and verified email. Credentials are no longer sent to tokeninfo or included in propagated decoder errors.
- The gateway removes incoming Forwarded, X-Forwarded-* and X-Real-IP headers before routing and rate limiting. By default it derives the client IP only from the socket peer. Explicitly trusted ingress IPs may supply the last appended X-Forwarded-For address; malformed values fall back to the peer. Both gateway and auth login limiters receive the sanitized address.
- Google account lookup uses the stable subject before email. A different subject cannot replace an existing link. Automatic linking of an existing local account requires an email controlled by Google (Gmail or a hosted domain).
- Frontend registration waits for asynchronous username validation. Google SDK loading handles existing scripts, timeouts, retry after failure, removed components and mobile button widths.
- The frontend development navigation bypass cannot be enabled in a production Angular build. API authentication remains enforced independently.
- MFA now gates both password and Google login. The first factor returns an `mfaChallengeToken`, not access/refresh tokens. `/auth/login/mfa` verifies the signed proof and one-time email code before issuing a session. `/auth/login/mfa/resend` respects the resend cooldown and invalidates the previous challenge.
- MFA failed-attempt counters persist across authentication errors. Challenge consumption and refresh rotation use database locks to prevent concurrent requests from creating duplicate sessions. Password changes, password recovery and disabling MFA invalidate pending challenges.
- Settings exposes an MFA switch with loading/error states; a rejected update cannot leave the switch showing a false enabled state. The login view includes code validation, retry, resend countdown and cancellation.
- Remember me selects localStorage; unchecked login uses sessionStorage. Guard, HTTP interceptor and message/WebSocket token lookup share the same storage readers. Refresh preserves that choice and logout clears both locations.

## Validation

- Frontend: 229 Jest tests passed; lint and production build passed. Existing channel stylesheet budget and STOMP CommonJS warnings remain.
- Backend: 193 auth tests, 27 gateway tests and 158 message-service tests passed. This includes six transactional MFA/refresh cases, 22 Google verifier cases with locally signed JWTs and mocked public-key responses, and 12 proxy-header cases. Message-service tests require JVM agent attachment for Mockito. This is not a claim that every backend module or integration-test class ran.
- Playwright: 12 tests passed across Chromium desktop and mobile. Real local gateway, PostgreSQL and MailHog covered registration from the UI, confirmation email, login, lockout, password recovery, session renewal, logout, CORS, token-purpose rejection, enabling MFA from Settings, wrong/correct MFA codes, replay rejection and temporary-session isolation in a new tab. The suite honors login rate-limit Retry-After responses.
- Google browser contract tests use a simulated SDK credential and API rejection. Separate checks loaded the real Google SDK and button on desktop/mobile, without account credentials.
- Inspected screenshots: login icons are visible; the Google button fits mobile; email-confirmation and password-recovery screens render without horizontal overflow in the tested viewports.

## Google Configuration Blocker

The real Google SDK returns `The given origin is not allowed for the given client ID` for both `http://localhost:4200` and `http://127.0.0.1:4200`.

In the Google Cloud OAuth web client matching the frontend client ID, configure Authorized JavaScript origins for the development origin. Google recommends both `http://localhost` and `http://localhost:4200` for local testing. Register the loopback IP origin as well if it is used. Production needs its actual HTTPS origin. Keep backend `GOOGLE_CLIENT_ID` identical to the frontend ID; Docker Compose now forwards it. No client secret belongs in the frontend.

After updating Google Cloud, a user must complete account selection and verify both first-time registration and returning Google login. No real Google account login was completed in this review.

References: [Google setup](https://developers.google.com/identity/gsi/web/guides/get-google-api-clientid), [ID token and email ownership validation](https://developers.google.com/identity/gsi/web/guides/verify-google-id-token).

## Rollout

Deploy the frontend, auth-service, api-gateway and message-service together. Old frontends cannot handle the MFA-required login response. Previously issued access and refresh tokens without a purpose claim will be rejected, so existing sessions must sign in again. The development signing key was not changed.

The September 7 local run uses the isolated `ticks-auth-audit-db` PostgreSQL container on `127.0.0.1:15433`; another project owns port 5433 and was left untouched. Test accounts exist only in this local test database. Frontend remains at `http://localhost:4200`.

### Ingress Configuration

Keep auth-service and other internal services private; their identity headers are trusted only because requests must arrive through the gateway. Docker Compose does not publish auth-service ports.

`TRUSTED_PROXY_ADDRESSES` defaults to empty. Set it only to comma-separated literal IPs of directly connected, controlled ingress proxies. The ingress MUST append or overwrite X-Forwarded-For with its actual socket client's IP. Never pass a client-supplied value unchanged. Only the final appended address is used; earlier entries are ignored. Multiple proxy hops are intentionally not traversed. With no trusted proxy configured, clients behind a proxy share that proxy's rate-limit bucket.

Keep `server.forward-headers-strategy=none`, `spring.cloud.gateway.forwarded.enabled=false` and `spring.cloud.gateway.x-forwarded.enabled=false`, including in the external Config Server. This prevents automatic header processing from overriding the trust boundary. Forwarded host/protocol headers are discarded; configure public frontend/email URLs explicitly. Validate the real ingress topology before production rollout.

## Remaining Work and Boundaries

- The real production proxy addresses, ingress behavior and external Config Server values still need deployment-specific verification. Local unit tests do not certify a production network boundary.
- This is focused authentication validation, not a guarantee of zero vulnerabilities. Production OAuth configuration, TLS, mail delivery, cross-tab browser coordination and the complete microservice deployment were not certified. Enabling MFA protects future logins; it does not terminate already authenticated sessions. Reloading during the MFA step requires restarting login.
