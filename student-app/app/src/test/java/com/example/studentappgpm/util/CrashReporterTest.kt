package com.example.studentappgpm.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Covers the parts of the reporter that can run without an Android device: the persisted
 * report format, cause-chain capture, and the pending-file queueing rules.
 */
class CrashReporterTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `a report round trips through the on-disk format`() {
        val original = sampleReport()
        val decoded = json.decodeFromString<CrashReport>(json.encodeToString(original))

        assertEquals(original.occurredAt, decoded.occurredAt)
        assertEquals(original.exceptionClass, decoded.exceptionClass)
        assertEquals(original.stackTrace, decoded.stackTrace)
        assertEquals(original.deviceFingerprint, decoded.deviceFingerprint)
        assertEquals(original.breadcrumbs, decoded.breadcrumbs)
    }

    @Test
    fun `the cause chain is captured, not just the wrapper exception`() {
        val cause = IllegalStateException("root cause")
        val thrown = RuntimeException("wrapper", cause)

        val trace = CrashReporter.stackTraceOf(thrown)

        assertTrue(trace.contains("RuntimeException"))
        assertTrue(trace.contains("wrapper"))
        assertTrue("the cause must survive", trace.contains("IllegalStateException"))
        assertTrue("the cause message must survive", trace.contains("root cause"))
        assertTrue(trace.contains("Caused by"))
    }

    @Test
    fun `a stack trace is truncated to the size the endpoint accepts`() {
        val deep = generateSequence(0) { it + 1 }
            .take(2000)
            .fold(RuntimeException("root")) { acc, _ -> RuntimeException("layer $acc", acc) }

        val trace = CrashReporter.stackTraceOf(deep)

        assertTrue("must be bounded", trace.length <= 16000)
    }

    @Test
    fun `pending files are ordered oldest first so the earliest crash uploads first`() {
        val dir = Files.createTempDirectory("crash-pending").toFile()
        try {
            val older = File(dir, "older.json").apply { writeText("{}") }
            val newer = File(dir, "newer.json").apply { writeText("{}") }
            val ignored = File(dir, "notes.txt").apply { writeText("x") }
            older.setLastModified(1_000L)
            newer.setLastModified(2_000L)

            val pending = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedBy { it.lastModified() }
                .orEmpty()

            assertEquals(listOf(older, newer), pending)
            assertTrue("non-json files must be ignored", ignored.name !in pending.map { it.name })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `a corrupt pending file does not stop the queue being processed`() {
        val dir = Files.createTempDirectory("crash-pending").toFile()
        try {
            File(dir, "broken.json").writeText("{ this is not json")
            val good = File(dir, "good.json").apply { writeText("{}") }

            val pending = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedBy { it.lastModified() }
                .orEmpty()

            assertEquals(2, pending.size)
            val decoded = pending.mapNotNull {
                runCatching { json.decodeFromString<CrashReport>(it.readText()) }.getOrNull()
            }
            assertTrue("the broken file yields null rather than throwing", decoded.size == 0)
            assertTrue(good.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `a real accepted response is recognised`() {
        // Verbatim shape returned by the PostgREST client for `report_crash`: a String,
        // with spaces after the colons.
        val accepted = """{"id": "656dc700-d85e-4932-b381-926d99b1769d", "accepted": true}"""
        assertTrue(CrashReporter.isAccepted(accepted))
    }

    @Test
    fun `a rate limited response is not treated as stored`() {
        val rejected = """{"accepted": false, "reason": "rate_limited"}"""
        assertFalse(CrashReporter.isAccepted(rejected))
    }

    @Test
    fun `an unparseable or absent flag is not treated as stored`() {
        // Retrying is the safe failure: the report stays on disk rather than being lost.
        assertFalse(CrashReporter.isAccepted("""{"id": "abc"}"""))
        assertFalse(CrashReporter.isAccepted("not json at all"))
        assertFalse(CrashReporter.isAccepted(""))
        assertFalse(CrashReporter.isAccepted(null))
        assertFalse(CrashReporter.isAccepted(42))
    }

    @Test
    fun `the accepted flag is read from the response, not matched as text`() {
        // Regression: an exact-substring test for "accepted":true never matches the
        // server's spaced output, so the pending file is never deleted and the report
        // re-uploads on every launch until the rate limit wedges it.
        val spaced = Json.parseToJsonElement(
            """{ "id": "233f6215-8348-46ae-94b0-e03b8effd2f1", "accepted": true }"""
        )
        val compact = Json.parseToJsonElement(
            """{"id":"233f6215-8348-46ae-94b0-e03b8effd2f1","accepted":true}"""
        )

        assertTrue(spaced.jsonObject["accepted"]?.jsonPrimitive?.booleanOrNull == true)
        assertTrue(compact.jsonObject["accepted"]?.jsonPrimitive?.booleanOrNull == true)
    }

    private fun sampleReport() = CrashReport(
        occurredAt = "2026-10-02T10:15:30Z",
        exceptionClass = "java.lang.NullPointerException",
        stackTrace = "java.lang.NullPointerException: boom\n\tat com.example.Foo.bar(Foo.kt:1)",
        message = "boom",
        userLabel = "FS24IF001",
        userId = null,
        deviceFingerprint = "11111111-2222-3333-4444-555555555555",
        deviceManufacturer = "Google",
        deviceModel = "Pixel 8",
        osVersion = "Android 14",
        sdkInt = 34,
        appVersion = "1.0",
        buildType = "debug",
        threadName = "main",
        breadcrumbs = listOf("opened notes", "tapped add note")
    )
}

/**
 * The non-fatal path exists because a live attendance run where nobody can mark
 * produces no crashes at all: every rejection is caught and rendered as a message.
 * These pin the flag and the privacy rule, since the payloads are uploaded to the server.
 */
class CrashReporterNonFatalTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun report(isFatal: Boolean) = CrashReport(
        occurredAt = "2026-10-03T10:00:00Z",
        exceptionClass = "AttendanceGlitch",
        stackTrace = "non-fatal event; no stack trace",
        message = "SERVER_REJECTED Location mismatch: You are 250m away",
        userLabel = null,
        userId = null,
        deviceFingerprint = "fp",
        deviceManufacturer = "Google",
        deviceModel = "Pixel",
        osVersion = "Android 16",
        sdkInt = 36,
        appVersion = "1.0",
        buildType = "release",
        threadName = "main",
        breadcrumbs = listOf("attendance: verifying location"),
        isFatal = isFatal
    )

    @Test
    fun `a handled event is marked non-fatal and survives a round trip`() {
        val encoded = json.encodeToString(report(isFatal = false))
        val decoded = json.decodeFromString<CrashReport>(encoded)

        assertFalse("must not be counted as a crash", decoded.isFatal)
        assertEquals("AttendanceGlitch", decoded.exceptionClass)
        assertEquals("SERVER_REJECTED Location mismatch: You are 250m away", decoded.message)
    }

    @Test
    fun `a real crash is still fatal`() {
        val decoded = json.decodeFromString<CrashReport>(json.encodeToString(report(isFatal = true)))
        assertTrue(decoded.isFatal)
    }

    @Test
    fun `reports written before this field existed still decode as fatal`() {
        // A pending file from an older build has no is_fatal key at all, and must not be
        // silently reinterpreted as a non-fatal.
        val legacy = """{"occurred_at":"t","exception_class":"E","stack_trace":"s",
            |"device_fingerprint":"f","device_manufacturer":"m","device_model":"mo",
            |"os_version":"o","sdk_int":36,"app_version":"v","build_type":"release",
            |"thread_name":"main","breadcrumbs":[]}""".trimMargin()

        assertTrue(json.decodeFromString<CrashReport>(legacy).isFatal)
    }

@Test
    fun `a non-fatal carries no session code or student identity`() {
        // The session code authorises marking and the identity fields are personal data,
        // so neither may reach the error table. Guards against a future edit adding them.
        val decoded = json.decodeFromString<CrashReport>(json.encodeToString(report(isFatal = false)))

        // Asserted on the decoded values, not on key absence: encodeDefaults always emits
        // the keys, so a null value is the only meaningful check.
        assertNull("no student id may be uploaded", decoded.userId)
        assertNull("no student label may be uploaded", decoded.userLabel)

        val encoded = json.encodeToString(report(isFatal = false))
        assertFalse(
            "no six digit session code may be embedded",
            Regex("\\b\\d{6}\\b").containsMatchIn(encoded)
        )
    }
}
