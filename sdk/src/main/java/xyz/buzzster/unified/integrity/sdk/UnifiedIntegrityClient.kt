package xyz.buzzster.unified.integrity.sdk

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import xyz.buzzster.unified.integrity.IUnifiedIntegrityManager
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * UnifiedIntegrityClient
 *
 * SDK client for the Unified Integrity attestation service.
 * Requires the app to declare:
 *   <uses-permission android:name="xyz.buzzster.unified.integrity.ATTEST" />
 *
 * Usage:
 * ```kotlin
 * val client = UnifiedIntegrityClient(context)
 * client.connect()
 *
 * val backends = client.getProviderSet("my_project_id")
 * val requestHash = sha256(canonicalRequest) // 32 bytes
 * val token = client.requestIntegrityToken(backends.first(), "my_project_id", requestHash)
 *
 * client.disconnect()
 * ```
 */
class UnifiedIntegrityClient(private val context: Context) {

    companion object {
        private const val TAG = "UnifiedIntegrityClient"
        private const val SERVICE_PACKAGE = "xyz.buzzster.unified.integrity"
        private const val SERVICE_CLASS = "$SERVICE_PACKAGE.UnifiedIntegrityService"
        private const val SERVICE_ACTION = "xyz.buzzster.unified.integrity.IUnifiedIntegrityManager"
    }

    @Volatile private var manager: IUnifiedIntegrityManager? = null
    @Volatile private var connectionCallback: ((IUnifiedIntegrityManager?) -> Unit)? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            Log.i(TAG, "Connected: $name")
            manager = IUnifiedIntegrityManager.Stub.asInterface(service)
            connectionCallback?.invoke(manager)
        }

        override fun onServiceDisconnected(name: ComponentName) {
            Log.w(TAG, "Disconnected: $name")
            manager = null
        }
    }

    /**
     * Binds to the UnifiedIntegrityService asynchronously.
     * Must be called before any other method.
     *
     * @throws RuntimeException if binding fails (missing ATTEST permission or service not installed).
     */
    suspend fun connect(): Unit = suspendCancellableCoroutine { cont ->
        connectionCallback = { mgr ->
            if (mgr != null) {
                cont.resume(Unit)
            } else {
                cont.resumeWithException(
                    RuntimeException(
                        "Failed to bind to UnifiedIntegrityService. " +
                        "Ensure the app declares <uses-permission android:name=\"xyz.buzzster.unified.integrity.ATTEST\"/> " +
                        "and the service is installed on the device."
                    )
                )
            }
        }

        val intent = Intent(SERVICE_ACTION).apply {
            setClassName(SERVICE_PACKAGE, SERVICE_CLASS)
        }

        val bound = context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        if (!bound) {
            Log.e(TAG, "bindService returned false")
            connectionCallback?.invoke(null)
        }

        cont.invokeOnCancellation { disconnect() }
    }

    /**
     * Unbinds from the service. Call when done.
     */
    fun disconnect() {
        try { context.unbindService(serviceConnection) } catch (_: Exception) {}
        manager = null
    }

    /**
     * Returns the list of available backend IDs for the given project.
     *
     * @param projectId Application project identifier.
     * @return List of backendId strings available for attestation.
     * @throws IllegalStateException if [connect] has not been called.
     */
    fun getProviderSet(projectId: String): List<String> {
        val mgr = manager ?: throw IllegalStateException("Not connected. Call connect() first.")
        return mgr.getProviderSet(projectId)
    }

    /**
     * Requests an integrity token from the specified backend.
     *
     * @param backendId   Identifier of the attestation backend.
     * @param projectId   Application project identifier.
     * @param requestHash SHA-256 of the canonical request (exactly 32 bytes).
     * @return Opaque JWT token (TTL = 60s).
     * @throws IllegalArgumentException if requestHash is not 32 bytes.
     * @throws IllegalStateException if [connect] has not been called.
     */
    suspend fun requestIntegrityToken(
        backendId: String,
        projectId: String,
        requestHash: ByteArray
    ): String {
        require(requestHash.size == 32) { "requestHash must be exactly 32 bytes (SHA-256)" }
        val mgr = manager ?: throw IllegalStateException("Not connected. Call connect() first.")

        return suspendCancellableCoroutine { cont ->
            try {
                cont.resume(mgr.requestIntegrityToken(backendId, projectId, requestHash))
            } catch (e: Exception) {
                cont.resumeWithException(e)
            }
        }
    }
}
