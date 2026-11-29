package com.example.studentappgpm.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.studentappgpm.BuildConfig
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.util.UUID

/** One captured crash, as persisted to disk and later uploaded. */
@Serializable
internal data class CrashReport(
    @SerialName("occurred_at") val occurredAt: String,
    @SerialName("exception_class") val exceptionClass: String,
    @SerialName("stack_trace") val stackTrace: String,
    val message: String? = null,
    @SerialName("user_label") val userLabel: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("device_fingerprint") val deviceFingerprint: String,
    @SerialName("device_manufacturer") val deviceManufacturer: String,
    @SerialName("device_model") val deviceModel: String,
    @SerialName("os_version") val osVersion: String,
    @SerialName("sdk_int") val sdkInt: Int,
    @SerialName("app_version") val appVersion: String,
    @SerialName("build_type") val buildType: String,
    @SerialName("thread_name") val threadName: String,
    val breadcrumbs: List<String> = emptyList(),
    /**
     * False for a handled problem the app recovered from, such as a rejected attendance
     * attempt. The column and the RPC parameter already existed; nothing ever sent false.
     */
    @SerialName("is_fatal") val isFatal: Boolean = true
)

/**
 * Collects fatal crashes for later upload.
 *
 * A crash kills the process, so nothing can be sent over the network at that moment.
 * The handler therefore writes the report to disk synchronously and returns; the next
 * app launch uploads whatever is pending. That is also why the endpoint is reachable
 * without a session: by the time a report is sent the user may have signed out, or the
 * token may have been what crashed.
 *
 * Every path here is wrapped so a failure inside the reporter can never itself crash.
 */
object CrashReporter {

    private const val APP_LABEL = "student"
    private const val PENDING_DIR = "pending-crashes"
    private const val PREFS = "gpm_crash_reporter"
    private const val FINGERPRINT_KEY = "install_fingerprint"
    private const val MAX_PENDING = 20
    private const val MAX_BREADCRUMBS = 40
    private const val MAX_STACK_CHARS = 16000
    private const val TAG = "CrashReporter"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val breadcrumbs = ArrayDeque<String>()

    @Volatile
    private var installed = false

    /** Installs the handler. Safe to call more than once. */
    fun install(context: Context) {
        if (installed) return
        installed = true

        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { persist(appContext, thread, throwable) }
            // Always delegate, so the process still terminates the way the platform
            // expects and any other installed handler still runs.
            previous?.uncaughtException(thread, throwable)
        }
    }

    /**
     * Records a handled, non-fatal event for later upload.
     *
     * Fatal crashes are the narrow case: a whole class failing to mark attendance produces
     * no crashes at all, because every rejection is caught and rendered as a message. This
     * is the only way those failures become visible, and it is what lets a real attendance
     * run be diagnosed from the server afterwards.
     *
     * [message] must never carry the session code or the student's identity. The session
     * code is a live shared secret that authorises marking, and the identity fields are
     * personal data with no place in an error table. Pass the server's own outcome code
     * and measurements instead, which are what you actually need to diagnose a run.
     */
    fun reportNonFatal(context: Context, category: String, message: String) {
        runCatching {
            val appContext = context.applicationContext
            val dir = pendingDir(appContext).apply { mkdirs() }
            val report = CrashReport(
                occurredAt = Instant.now().toString(),
                exceptionClass = category,
                // The column is NOT NULL and no throwable exists for a handled event, so
                // this states plainly that there is no stack rather than inventing one.
                stackTrace = "non-fatal event; no stack trace",
                message = message.take(500),
                userLabel = null,
                userId = null,
                deviceFingerprint = fingerprint(appContext),
                deviceManufacturer = Build.MANUFACTURER.orEmpty().take(80),
                deviceModel = Build.MODEL.orEmpty().take(120),
                osVersion = "Android ${Build.VERSION.RELEASE}".take(40),
                sdkInt = Build.VERSION.SDK_INT,
                appVersion = BuildConfig.VERSION_NAME.take(40),
                buildType = if (BuildConfig.DEBUG) "debug" else "release",
                threadName = "main",
                breadcrumbs = synchronized(breadcrumbs) { breadcrumbs.toList() },
                isFatal = false
            )
            File(dir, "${UUID.randomUUID()}.json").writeText(json.encodeToString(report))
        }.onFailure { Log.w(TAG, "reportNonFatal: could not persist", it) }
    }

    /** Adds a short trail entry for context. Safe to call from anywhere. */
    fun breadcrumb(text: String) {
        synchronized(breadcrumbs) {
            if (breadcrumbs.size >= MAX_BREADCRUMBS) breadcrumbs.removeFirst()
            breadcrumbs.add(text)
        }
    }

    /** Uploads anything captured before. Call once on app start. */
    fun flush(context: Context, scope: CoroutineScope) {
        val appContext = context.applicationContext
        val client = runCatching {
            com.example.studentapp2.data.remote.SupabaseProvider.createClientOrNull()
        }.getOrNull()
        Log.i(TAG, "flush: client=${client != null}")

        if (client == null) return
        val pending = pendingFiles(appContext)
        Log.i(TAG, "flush: ${pending.size} pending report(s)")
        if (pending.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            for (file in pending) {
                val report = runCatching {
                    json.decodeFromString<CrashReport>(file.readText())
                }.getOrNull()

                if (report == null) {
                    Log.w(TAG, "flush: dropping unreadable ${file.name}")
                    file.delete()
                    continue
                }

                val outcome = runCatching {
                    val response = client.postgrest.rpc(
                        function = "report_crash",
                        parameters = report.toParams()
                    ).data
                    isAccepted(response)
                }
                outcome.exceptionOrNull()?.let { Log.e(TAG, "flush: upload failed", it) }

                // The file is dropped only once the server confirms it stored the report.
                if (outcome.getOrDefault(false)) {
                    file.delete()
                    Log.i(TAG, "flush: uploaded and removed ${file.name}")
                } else {
                    Log.w(TAG, "flush: keeping ${file.name} for retry")
                }
            }
        }
    }

    /**
     * Decides whether the server confirmed it stored the report.
     *
     * `report_crash` returns jsonb, and the PostgREST client hands that back as a
     * **String**, not a JsonElement. The value is therefore parsed rather than
     * substring-matched, because the server emits spaces (`{"accepted": true}`) and an
     * exact-text test for `"accepted":true` never matches. Getting this wrong is not
     * loud: the upload succeeds, the pending file is never deleted, and the same report
     * is re-sent on every launch until the rate limit wedges it permanently.
     *
     * A missing or non-true flag is treated as failure so the report is retried.
     */
    internal fun isAccepted(response: Any?): Boolean {
        val element = when (response) {
            is JsonElement -> response
            is String -> runCatching { json.parseToJsonElement(response) }.getOrNull()
            else -> null
        } ?: return false

        return runCatching {
            element.jsonObject["accepted"]?.jsonPrimitive?.booleanOrNull == true
        }.getOrDefault(false)
    }

    // -----------------------------------------------------------------------

    private fun persist(context: Context, thread: Thread, throwable: Throwable) {
        val dir = pendingDir(context).apply { mkdirs() }
        val report = CrashReport(
            occurredAt = Instant.now().toString(),
            exceptionClass = throwable.javaClass.name,
            stackTrace = stackTraceOf(throwable),
            message = throwable.message?.take(500),
            userLabel = null,
            userId = null,
            deviceFingerprint = fingerprint(context),
            deviceManufacturer = Build.MANUFACTURER.orEmpty().take(80),
            deviceModel = Build.MODEL.orEmpty().take(120),
            osVersion = "Android ${Build.VERSION.RELEASE}".take(40),
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = BuildConfig.VERSION_NAME.take(40),
            buildType = if (BuildConfig.DEBUG) "debug" else "release",
            threadName = thread.name.take(120),
            breadcrumbs = synchronized(breadcrumbs) { breadcrumbs.toList() }
        )
        val file = File(dir, "${UUID.randomUUID()}.json")
        file.writeText(json.encodeToString(report))
    }

    /**
     * Includes the cause chain so the root cause survives, not just the wrapper
     * exception the runtime reports.
     *
     * The result is bounded here rather than at the call site, so every caller gets a
     * string that fits the endpoint's limit and cannot accidentally ship an
     * unbounded payload to disk.
     */
    internal fun stackTraceOf(throwable: Throwable): String {
        val buffer = StringWriter()
        PrintWriter(buffer).use { throwable.printStackTrace(it) }
        return buffer.toString().take(MAX_STACK_CHARS)
    }

    internal fun pendingDir(context: Context): File =
        File(context.filesDir, PENDING_DIR).also { it.mkdirs() }

    internal fun pendingFiles(context: Context): List<File> =
        pendingDir(context).listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedBy { it.lastModified() }
            ?.take(MAX_PENDING)
            .orEmpty()

    /** Random per-install id. Deliberately not a hardware identifier. */
    internal fun fingerprint(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(FINGERPRINT_KEY, null)?.let { return it }
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(FINGERPRINT_KEY, generated).apply()
        return generated
    }

    /** Mirrors the parameter list of `public.report_crash`. */
    private fun CrashReport.toParams(): JsonObject = buildJsonObject {
        put("p_app", APP_LABEL)
        put("p_occurred_at", occurredAt)
        put("p_exception_class", exceptionClass)
        put("p_stack_trace", stackTrace)
        message?.let { put("p_message", it) }
        userId?.let { put("p_user_id", it) }
        userLabel?.let { put("p_user_label", it) }
        put("p_device_fingerprint", deviceFingerprint)
        put("p_device_manufacturer", deviceManufacturer)
        put("p_device_model", deviceModel)
        put("p_os_version", osVersion)
        put("p_sdk_int", sdkInt)
        put("p_app_version", appVersion)
        put("p_build_type", buildType)
        put("p_thread_name", threadName)
        put("p_is_fatal", isFatal)
        put("p_breadcrumbs", JsonArray(breadcrumbs.map { JsonPrimitive(it) }))
    }
}
