# MFA Research

## Recommendation

Use SMTP-based email codes as the primary MFA method for the auth service. Email-based MFA provides a familiar and accessible second factor without requiring users to install a separate authenticator app. The implementation uses a 6-digit time-limited code sent to the user's verified email address.

## Implementation Overview

### Flow

1. User submits password via `/auth/login`
2. If MFA is enabled for the account, return `MFA_REQUIRED` status with a short-lived challenge token
3. System generates a 6-digit numeric code and sends it via SMTP to the user's email
4. User submits the code via `/auth/mfa/verify` along with the challenge token
5. Auth service validates the code, issues access/refresh tokens with `mfa_verified` claim
6. API gateway validates the token and forwards trusted user context headers

### Code Design

- Codes are 6 digits, valid for 5 minutes, single-use
- Stored in memory with `ConcurrentHashMap` keyed by challenge token (acceptable for single-instance; Redis recommended for multi-instance deployments)
- Rate-limited to 3 attempts per challenge before invalidation
- Maximum 1 code sent per 60 seconds per user

### MFA Settings

Stored in database via `mfa_settings` table:
- `user_id` (FK to users)
- `enabled` (boolean)
- `method` (EMAIL)
- `email` (optional override; defaults to user's email)

### API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/auth/mfa/send-code` | Send MFA code to email (requires pre-auth token) |
| POST | `/auth/mfa/verify` | Verify MFA code and complete authentication |
| GET | `/auth/mfa/status` | Get MFA enabled status for current user |
| POST | `/auth/mfa/enable` | Enable MFA for current user |
| POST | `/auth/mfa/disable` | Disable MFA for current user |

### Security Considerations

- MFA codes are single-use and expire after 5 minutes
- Rate-limit MFA verification attempts at gateway and auth-service boundaries
- Require recent password verification before enabling/disabling MFA
- Store email override in plaintext (email is not secret); the MFA code itself is the security
- Emit audit events for MFA enrollment, disablement, failed verification bursts, and code usage
- JWT tokens include `mfa_verified` claim for downstream validation

## Future Enhancements

- Support TOTP as alternative MFA method
- Support WebAuthn/passkeys for phishing-resistant authentication
- Recovery codes printed during enrollment for account recovery
- SMS fallback for users without email access

## Sources

- OWASP Multifactor Authentication Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Multifactor_Authentication_Cheat_Sheet.html
- NIST SP 800-63B-4: https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-63B-4.pdf
