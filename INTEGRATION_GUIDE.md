# Host Application Integration Guide

This guide describes the contract between an Android host application and SecureNetworkSDK. The host app is the source of truth for all environment-specific settings.

## Ownership boundary

**Host app supplies:** base URL, environment, certificate pins, optional private CA certificate, timeout values, logging choice, authentication headers/tokens, and UI behavior.

**SDK supplies:** HTTP transport, HTTPS enforcement, system trust validation, hostname verification, pin enforcement, request execution, cancellation, normalized responses/errors, and safe transport logging.

Do not add environment URLs, certificates, pins or credentials to SDK source code.

## Environment configuration lifecycle

1. The host app creates one complete `SecureNetworkConfig` for UAT and one for Production.
2. Each config contains the URL and pins for that exact environment.
3. The host app chooses which config to initialize with.
4. When an authorized app flow changes environment, the host app passes the other config to `switchEnvironment()`.
5. The SDK constructs and validates the replacement client before swapping it in. Existing in-flight calls are cancelled during the switch.

Do not implement environment selection based on a value returned by the API server. Do not expose an unrestricted environment switcher in a production build.

## Certificate pin preparation

Ask the backend/PKI team for SHA-256 hashes of the certificate SubjectPublicKeyInfo (SPKI) for:

- The key currently deployed for the environment (primary pin).
- A real alternate/next key that the service can deploy (backup pin).

Pins are host-specific and environment-specific. UAT pins must not be reused for Production unless the backend team confirms the same key is intentionally used. Verify pins independently before release. Plan a controlled application release before server key rotation.

## Private CA

Use `additionalTrustedCa(byte[])` only when the endpoint is intentionally issued by a private CA not trusted by the Android system store. Supply the CA certificate bytes, not a private key or client identity. System trust and hostname verification remain in effect. Confirm the exact certificate format and chain requirements with the PKI owner.

## Network UI

The SDK deliberately has no Activity, Fragment, Dialog, Toast or Compose dependency. Register `NetworkStateListener` and map `NetworkError` values to the host application's design system. Do not show an offline popup merely because a connectivity callback fired; re-check current state and handle the actual request error as well.

## Authentication

The host app obtains, stores and refreshes credentials. Add the current authorization header to each request. Never log tokens. Token refresh should be coordinated by the host app so concurrent 401 responses do not trigger uncontrolled refresh loops.

## Threading and lifecycle

Requests execute asynchronously. SDK callbacks are delivered on the main thread. Keep callbacks short; move expensive parsing or processing to an appropriate background dispatcher/executor. Cancel requests when the owning workflow no longer needs them.

## Known current API limitations

- Single-file multipart upload only.
- No streaming download API or upload/download progress callback yet.
- No automatic token refresh or persistent response cache.
- No built-in UI.
- Connectivity pre-check is advisory; network state can change immediately after the check.
