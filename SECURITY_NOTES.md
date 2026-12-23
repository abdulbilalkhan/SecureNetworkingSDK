# Security Notes

## Security boundaries

SecureNetworkSDK is a transport/security component. It does not make the complete host application VAPT-compliant by itself. The host app and backend remain responsible for business authorization, credential storage, token lifecycle, server hardening, certificate lifecycle and user-facing recovery flows.

## Host-controlled configuration

All environment-specific values are supplied by the host app through `SecureNetworkConfig`: HTTPS base URL, environment label, public-key pins, optional additional CA certificate, timeouts and logging preference. The SDK source contains no real endpoint or production secret.

## TLS behavior

- HTTPS is required by config validation.
- Android system certificate trust is used by default.
- Hostname verification remains the OkHttp default.
- Certificate pinning is enforced for the configured base URL hostname when enabled.
- The host app must supply a primary and a real backup SHA-256 SPKI pin.
- An optional additional private CA is additive to system trust.
- No trust-all manager, permissive hostname verifier, cleartext fallback or SSL bypass is implemented.
- Redirects are disabled by default to avoid silently following a response to another host.

A backup pin is a public-key pin for a real alternative key, not a backup certificate authority. Incorrect pins can cause a service outage. Maintain a documented rotation plan and verify pins with the backend/PKI owner.

## Logging

Logging is disabled by default and is controlled by the host app. Current logs are limited to request identifier, method, host and HTTP status. Do not add headers, cookies, query strings, request/response bodies, tokens or personal information to logs.

## Operational requirements

Before production use:

1. Verify the complete certificate chain and hostname on the supported Android versions, including Android 13 and below where relevant.
2. Test good primary pin, good backup pin, bad pin, expired certificate, missing intermediate, private CA and key rotation.
3. Run dependency vulnerability scanning and static analysis.
4. Test offline, DNS failure, timeouts, cancellation, malformed response, empty response and server error cases.
5. Review the consuming application's manifest and network security configuration for cleartext or trust overrides.
6. Complete an independent mobile application security assessment / VAPT.

## Limitations

The current release candidate is not a substitute for end-to-end security review. It currently offers single-file upload, buffered response handling, and callback-based requests. Streaming transfers, progress callbacks, token refresh and built-in UI are not part of this version.
