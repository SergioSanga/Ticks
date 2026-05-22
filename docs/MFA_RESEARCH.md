# MFA Research

## Recommendation

Use TOTP as the first MFA method for the auth service, require recovery codes during enrollment, and keep the design open for WebAuthn/passkeys.

TOTP is a practical first step because it works with common authenticator apps and is straightforward to support in a backend service. WebAuthn/passkeys should be considered for stronger account protection because phishing-resistant authenticators bind the credential to the legitimate origin.

## Backend Preparation

- Store MFA settings in `auth-service`, owned by the user identity domain.
- Store TOTP secrets encrypted at rest because verification requires the original secret.
- Store recovery codes hashed with the same password hashing strategy used for user passwords.
- Rate-limit MFA verification attempts at the gateway and auth-service boundaries.
- Require recent authentication before enabling, disabling, or rotating MFA.
- Emit audit events for MFA enrollment, disablement, failed verification bursts, and recovery code usage.
- Issue normal access and refresh tokens only after MFA is complete.

## Suggested Login Flow

1. User verifies password.
2. Auth service creates a short-lived pending authentication challenge.
3. User verifies TOTP or a future passkey challenge.
4. Auth service issues access and refresh tokens with an `mfa_verified` claim.
5. API gateway validates the token and forwards trusted user context headers.

## Sources

- OWASP Multifactor Authentication Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Multifactor_Authentication_Cheat_Sheet.html
- NIST SP 800-63B-4: https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-63B-4.pdf
