# SecureNetworkSDK

A reusable, Java-first Android networking library for Android applications written in Java or Kotlin. The SDK provides a shared HTTP transport and security enforcement layer. **The consuming application owns all environment-specific configuration.**

## Project status

This repository is a development release candidate. It is not a certified VAPT result or a production release. Run the build and unit tests in CI, integrate it into representative host applications, and complete security testing before using it with production services.

## Design principle: the host app owns configuration

SecureNetworkSDK does not contain company API endpoints, UAT/production URLs, certificate pins, CA certificates, API keys, credentials, or environment secrets.

The host application supplies a complete immutable `SecureNetworkConfig` at initialization and supplies another complete config when switching environments. The SDK validates that configuration and applies it to the underlying OkHttp client.

| Configuration / responsibility | Owner |
|---|---|
| UAT and production base URLs | Host application |
| Environment selection and authorization to switch | Host application |
| Primary and backup SPKI pins for each host | Host application / backend PKI owner |
| Optional private CA certificate bytes | Host application / backend PKI owner |
| SSL trust-chain, hostname and pin enforcement | SDK |
| Timeouts and logging choice | Host application |
| HTTP execution, cancellation and response normalization | SDK |
| Network-state UI, dialogs, banners and retry screens | Host application |
| Authentication token acquisition / refresh policy | Host application |
| Safe transport defaults and sensitive-log restrictions | SDK |

The SDK never downloads configuration from an untrusted endpoint, guesses an environment, silently falls back to HTTP, or disables certificate validation to recover from an SSL error.

## Requirements

- Android Gradle Plugin 8.9.1 or compatible
- JDK 17
- Android compile SDK 36
- Minimum Android SDK 21
- OkHttp 4.12.0

## Maven coordinates and repository

The publication is configured as:

- Group: `com.example.secure` (placeholder; replace before publishing)
- Artifact: `secure-network-sdk`
- Version: `1.0.0` (change for each release)

The project includes a Maven Publish publication and a GitHub Actions unit-test/build workflow. See [MAVEN_PUBLISHING.md](MAVEN_PUBLISHING.md) for GitHub Packages setup. Do not commit package tokens or credentials.

## Host application integration

### 1. Add the Maven repository and dependency

In the consuming application's `settings.gradle` or repository management configuration, add the GitHub Packages Maven repository. Credentials should be supplied through local Gradle properties or CI secrets, never hardcoded in source files.

```groovy
// settings.gradle (host application)
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.pkg.github.com/abdulbilalkhan/SecureNetworkSDK")
            credentials {
                username = providers.gradleProperty("gpr.user").orNull
                password = providers.gradleProperty("gpr.key").orNull
            }
        }
    }
}
```

```groovy
// app/build.gradle
 dependencies {
    implementation 'io.github.abdulbilalkhan:secure-network-sdk:1.0.0'
}
```

The sample coordinate uses `io.github.abdulbilalkhan`; change it if you choose a different namespace before the first publication. GitHub Packages consumers need a token with package read access where required by GitHub's package visibility and authentication rules.

### 2. Configure UAT and Production in the host app (Kotlin)

```kotlin
private fun networkConfig(
    environment: Environment,
    baseUrl: String,
    primaryPin: String,
    backupPin: String,
    enableLogs: Boolean
): SecureNetworkConfig = SecureNetworkConfig.Builder()
    .environment(environment)
    .baseUrl(baseUrl) // HTTPS URL, ending in /
    .enableLogs(enableLogs)
    .enableSslPinning(true)
    .primaryPin(primaryPin)
    .backupPin(backupPin)
    .connectTimeout(15)
    .readTimeout(30)
    .writeTimeout(30)
    .callTimeout(60)
    .build()

// These values are owned and supplied by the host application.
private val uatConfig by lazy {
    networkConfig(
        Environment.UAT,
        BuildConfig.UAT_API_BASE_URL,
        BuildConfig.UAT_PRIMARY_SPKI_PIN,
        BuildConfig.UAT_BACKUP_SPKI_PIN,
        BuildConfig.DEBUG
    )
}

private val productionConfig by lazy {
    networkConfig(
        Environment.PRODUCTION,
        BuildConfig.PROD_API_BASE_URL,
        BuildConfig.PROD_PRIMARY_SPKI_PIN,
        BuildConfig.PROD_BACKUP_SPKI_PIN,
        false
    )
}

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SecureNetworkSDK.initialize(applicationContext, uatConfig)
    }
}

// Call only after the host app's own authorization / environment policy permits it.
fun switchToProduction() {
    SecureNetworkSDK.getInstance().switchEnvironment(productionConfig)
}
```

The `BuildConfig` fields above are illustrative host-app fields, not SDK fields. Define them in the host application's Gradle configuration or provide them through its approved configuration mechanism. Do not put private keys, passwords, bearer tokens or other secrets in BuildConfig: BuildConfig values are extractable from an APK. Public-key pins and public CA certificates are not private keys, but still require a controlled release/update process.

### 3. Configure UAT and Production in the host app (Java)

```java
private SecureNetworkConfig createConfig(
        Environment environment,
        String baseUrl,
        String primaryPin,
        String backupPin,
        boolean enableLogs) {
    return new SecureNetworkConfig.Builder()
            .environment(environment)
            .baseUrl(baseUrl) // HTTPS URL, ending in /
            .enableLogs(enableLogs)
            .enableSslPinning(true)
            .primaryPin(primaryPin)
            .backupPin(backupPin)
            .connectTimeout(15)
            .readTimeout(30)
            .writeTimeout(30)
            .callTimeout(60)
            .build();
}

public final class MyApplication extends Application {
    private SecureNetworkConfig uatConfig;
    private SecureNetworkConfig productionConfig;

    @Override public void onCreate() {
        super.onCreate();
        uatConfig = createConfig(Environment.UAT,
                BuildConfig.UAT_API_BASE_URL,
                BuildConfig.UAT_PRIMARY_SPKI_PIN,
                BuildConfig.UAT_BACKUP_SPKI_PIN,
                BuildConfig.DEBUG);
        productionConfig = createConfig(Environment.PRODUCTION,
                BuildConfig.PROD_API_BASE_URL,
                BuildConfig.PROD_PRIMARY_SPKI_PIN,
                BuildConfig.PROD_BACKUP_SPKI_PIN,
                false);
        SecureNetworkSDK.initialize(getApplicationContext(), uatConfig);
    }

    // Invoke only from an authorized host-app flow.
    public void switchToProduction() {
        SecureNetworkSDK.getInstance().switchEnvironment(productionConfig);
    }
}
```

### 4. Optional private CA certificate

The host app may load a public CA certificate from its approved asset/configuration source and pass its bytes to the SDK:

```kotlin
val caBytes = assets.open("private-api-ca.pem").use { it.readBytes() }
val config = SecureNetworkConfig.Builder()
    .environment(Environment.UAT)
    .baseUrl("https://uat-api.example.com/")
    .enableSslPinning(true)
    .primaryPin("sha256/REPLACE_WITH_PRIMARY_SPKI_PIN=")
    .backupPin("sha256/REPLACE_WITH_BACKUP_SPKI_PIN=")
    .additionalTrustedCa(caBytes)
    .build()
```

The additional CA is additive: system trust remains enabled, hostname verification remains enabled, and pinning remains enforced. Do not ship a private key in the application. Confirm with your PKI team whether a private CA is actually required; a correctly configured public CA chain should normally use Android's system trust store.

### 5. Make API requests from the host app

```kotlin
val request = ApiRequest.Builder()
    .method(HttpMethod.POST)
    .endpoint("v1/customer/profile") // relative endpoint only
    .header("Accept", "application/json")
    .header("Authorization", "Bearer $accessToken")
    .jsonBody("""{"includePreferences":true}""")
    .build()

val requestId = SecureNetworkSDK.getInstance().request(
    request,
    object : ApiCallback {
        override fun onSuccess(response: ApiResponse) {
            val statusCode = response.code
            val responseJson = response.body
            // Update app state / UI here. Callback is delivered on main thread.
        }

        override fun onError(error: NetworkError) {
            when (error.type) {
                NetworkError.Type.NO_INTERNET -> showOfflineMessage()
                NetworkError.Type.SSL -> showSecureConnectionError()
                NetworkError.Type.TIMEOUT -> showTimeoutMessage()
                NetworkError.Type.HTTP -> handleHttpError(error.httpCode)
                else -> showGenericNetworkError()
            }
        }
    }
)

// Cancel if the owning screen / workflow no longer needs the request.
SecureNetworkSDK.getInstance().cancelRequest(requestId)
```

The SDK does not show Android dialogs or hold Activity references. The host application decides how and when to display network popups, banners, retry actions or authentication screens. Register `NetworkStateListener` for connectivity updates; connectivity status is advisory and the HTTP result remains authoritative.

### 6. Java request example

```java
ApiRequest request = new ApiRequest.Builder()
        .method(HttpMethod.GET)
        .endpoint("v1/customer/profile")
        .header("Accept", "application/json")
        .header("Authorization", "Bearer " + accessToken)
        .build();

String requestId = SecureNetworkSDK.getInstance().request(request, new ApiCallback() {
    @Override public void onSuccess(ApiResponse response) {
        String json = response.getBody();
        int status = response.getCode();
    }

    @Override public void onError(NetworkError error) {
        // Map error.getType() to the host application's UI / business handling.
    }
});
```

## Supported API behavior

- HTTP methods: GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS
- Headers and query parameters
- JSON and raw request bodies
- URL-encoded forms
- Single-file multipart upload
- Text and binary responses
- Main-thread callbacks
- Request cancellation and cancel-all
- Configurable connect/read/write/call timeouts
- Network availability check and listener
- Standardized HTTP, SSL, timeout, no-internet, cancellation, parsing and unknown errors

The SDK does not currently provide automatic token refresh, multi-file upload, streaming downloads, transfer progress callbacks, persistent caching, or built-in UI. These can be added in later versions without making the SDK responsible for app-specific business logic.

## TLS / SSL security model

1. The host app supplies the HTTPS base URL and host-specific SHA-256 SPKI pins.
2. Android's default system trust manager validates the certificate chain.
3. OkHttp performs hostname verification.
4. OkHttp's certificate pinner validates the configured pins for the base URL host.
5. An optional host-app-supplied private CA is added as an additional trust path; it does not replace system trust.
6. No trust-all manager, permissive hostname verifier, cleartext fallback or automatic SSL bypass is provided.

Supply a current primary pin and a valid backup pin for a planned key/certificate rotation. A backup pin must represent a real public key the server can present; it is not a backup CA certificate. Obtain and verify pins with the backend/PKI owner. A pin mismatch must fail closed. Pinning errors cannot be repaired safely by disabling TLS validation.

## Logging and privacy

Logging is opt-in and controlled by the host app. Keep it disabled in production unless approved by the application's security/privacy policy. Current SDK logs are restricted to request ID, method, host and HTTP status. The SDK must not log authorization headers, cookies, tokens, request/response bodies, query strings or personal data.

## Build and test locally

Use JDK 17 and an installed Android SDK. From the repository root:

```bash
gradle :secure-network-sdk:testReleaseUnitTest
gradle :secure-network-sdk:assembleRelease
```

The project currently uses a system Gradle invocation; a Gradle Wrapper should be generated and committed before the first public release so contributors and CI use a pinned Gradle distribution.

## GitHub repository setup

1. Create a GitHub repository named `SecureNetworkSDK` under the intended owner.
2. Review placeholders in `secure-network-sdk/build.gradle`, Maven coordinates and documentation.
3. Do not commit UAT/production credentials, private keys, access tokens, or real internal URLs if they are confidential.
4. Push the source to the `main` branch.
5. Confirm the GitHub Actions workflow passes before tagging a release.
6. Configure Maven publishing secrets in GitHub Actions if publishing to GitHub Packages.

See [GITHUB_SETUP.md](GITHUB_SETUP.md), [MAVEN_PUBLISHING.md](MAVEN_PUBLISHING.md), [INTEGRATION_GUIDE.md](INTEGRATION_GUIDE.md) and [SECURITY_NOTES.md](SECURITY_NOTES.md).

## Security validation before production

- Test valid primary pin, valid backup pin, invalid pin and pin rotation.
- Test expired certificates, missing intermediates, wrong hostname and private CA paths.
- Reproduce the Android 13-and-below trust-chain behavior on physical/emulated devices.
- Test no connectivity, DNS failure, timeout, cancellation, malformed/empty responses and HTTP error codes.
- Scan dependencies and run static analysis plus an independent mobile security assessment on the consuming application.
- Verify the host app does not enable cleartext traffic or override secure network settings.

A library alone cannot guarantee VAPT compliance. The final result depends on the host application, backend TLS configuration, certificate lifecycle, secrets management and deployment controls.
