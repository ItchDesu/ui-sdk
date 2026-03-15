# Unified Integrity SDK for Android

Android client SDK for the [Unified Integrity](https://github.com/UnifiedIntegrity) attestation service. Allows any Android app to request a hardware-backed integrity token verified by the Unified Integrity backend.

---

## Requirements

- Android 8.0+ (API 26+)
- The **Unified Integrity service** must be installed on the device (pre-installed in the system image)
- A project registered in the Unified Integrity backend

---

## Installation

Add JitPack to your `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

Add the dependency in your `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.ItchDesu:ui-sdk:v1.0.0")
}
```

---

## Setup

Declare the required permission in your `AndroidManifest.xml`:

```xml
<uses-permission android:name="xyz.buzzster.unified.integrity.ATTEST" />
```

---

## Usage

### 1. Create the client

```kotlin
val client = UnifiedIntegrityClient(context)
```

### 2. Connect to the service

`connect()` is a suspend function — call it from a coroutine or `lifecycleScope`:

```kotlin
lifecycleScope.launch {
    try {
        client.connect()
        // Ready to use
    } catch (e: RuntimeException) {
        // Service not installed or permission missing
    }
}
```

### 3. Get available backends

```kotlin
val backends = client.getProviderSet("my_project_id")
// Example: ["buzzster_primary", "aosp_fallback"]
```

### 4. Request an integrity token

`requestIntegrityToken` requires a SHA-256 hash of your canonical request (exactly 32 bytes):

```kotlin
val requestHash: ByteArray = MessageDigest.getInstance("SHA-256")
    .digest("your_canonical_request".toByteArray())

val token: String = client.requestIntegrityToken(
    backendId = backends.first(),
    projectId = "my_project_id",
    requestHash = requestHash
)

// token is a signed JWT (TTL = 60s)
// Send it to your backend for verification
```

### 5. Disconnect when done

```kotlin
client.disconnect()
```

---

## Complete example

```kotlin
class MyActivity : AppCompatActivity() {

    private val client by lazy { UnifiedIntegrityClient(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            try {
                client.connect()

                val backends = client.getProviderSet("my_project_id")

                val requestHash = MessageDigest.getInstance("SHA-256")
                    .digest("GET|/api/v1/resource|timestamp=1234567890".toByteArray())

                val token = client.requestIntegrityToken(
                    backendId = backends.first(),
                    projectId = "my_project_id",
                    requestHash = requestHash
                )

                // Send token to your backend
                myApi.verifyIntegrity(token)

            } catch (e: Exception) {
                Log.e("Integrity", "Failed: ${e.message}")
            } finally {
                client.disconnect()
            }
        }
    }
}
```

---

## Token verification (backend)

The token is a signed JWT. Verify it on your backend against the Unified Integrity backend public key.

The token contains:
- `project_id` — your project identifier
- `request_hash` — SHA-256 of the canonical request
- `security_level` — `TrustedEnvironment` (TEE) or `Software`
- `exp` — expiration (60 seconds from issuance)

---

## Error reference

| Exception | Cause |
|-----------|-------|
| `RuntimeException` on `connect()` | Service not installed or `ATTEST` permission missing |
| `IllegalStateException` | Called `getProviderSet` or `requestIntegrityToken` before `connect()` |
| `IllegalArgumentException` | `requestHash` is not exactly 32 bytes |

---

## License

Apache 2.0
