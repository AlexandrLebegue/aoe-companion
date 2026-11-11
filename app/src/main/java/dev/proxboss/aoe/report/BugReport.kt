package dev.proxboss.aoe.report

import android.content.Context
import android.os.Build
import dev.proxboss.aoe.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Locale
import java.util.UUID

enum class BugReportKind(val wireValue: String) {
    CRASH("crash"),
    ERROR("error"),
    MANUAL("manual"),
}

data class BugReport(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: String = Instant.now().toString(),
    val kind: String,
    val message: String,
    val stacktrace: String = "",
    val threadName: String = "",
    val screen: String? = null,
    val appVersion: String = "",
    val androidVersion: String = "",
    val deviceModel: String = "",
    val locale: String = "",
    val lastActions: List<LastAction> = emptyList(),
    val serverUrl: String = "",
    val attempts: Int = 0,
) {
    fun truncatedCopy(): BugReport = copy(
        message = truncateUtf8(message, MAX_MESSAGE_BYTES),
        stacktrace = truncateUtf8(stacktrace, MAX_STACKTRACE_BYTES),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("createdAt", createdAt)
        put("kind", kind)
        put("message", truncateUtf8(message, MAX_MESSAGE_BYTES))
        put("stacktrace", truncateUtf8(stacktrace, MAX_STACKTRACE_BYTES))
        put("threadName", threadName)
        put("screen", screen ?: JSONObject.NULL)
        put("appVersion", appVersion)
        put("androidVersion", androidVersion)
        put("deviceModel", deviceModel)
        put("locale", locale)
        put("lastActions", JSONArray().apply {
            lastActions.forEach { entry ->
                put(JSONObject().apply {
                    put("at", entry.at)
                    put("action", entry.action)
                })
            }
        })
        put("serverUrl", serverUrl)
        put("attempts", attempts)
    }

    fun toJsonString(): String = toJson().toString()

    companion object {
        const val MAX_STACKTRACE_BYTES = 16 * 1024
        const val MAX_MESSAGE_BYTES = 4 * 1024

        fun truncateUtf8(value: String, maxBytes: Int): String {
            val bytes = value.toByteArray(StandardCharsets.UTF_8)
            if (bytes.size <= maxBytes) return value
            var end = maxBytes
            while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) {
                end -= 1
            }
            return String(bytes, 0, end, StandardCharsets.UTF_8)
        }

        fun fromJson(raw: String): BugReport? = runCatching {
            val root = JSONObject(raw)
            BugReport(
                id = root.optString("id"),
                createdAt = root.optString("createdAt"),
                kind = root.optString("kind"),
                message = root.optString("message"),
                stacktrace = root.optString("stacktrace"),
                threadName = root.optString("threadName"),
                screen = if (root.isNull("screen")) null else {
                    root.optString("screen").ifBlank { null }
                },
                appVersion = root.optString("appVersion"),
                androidVersion = root.optString("androidVersion"),
                deviceModel = root.optString("deviceModel"),
                locale = root.optString("locale"),
                lastActions = parseActions(root.optJSONArray("lastActions")),
                serverUrl = root.optString("serverUrl"),
                attempts = root.optInt("attempts", 0),
            )
        }.getOrNull()?.takeIf { it.id.isNotBlank() && it.kind.isNotBlank() }

        private fun parseActions(array: JSONArray?): List<LastAction> {
            if (array == null) return emptyList()
            return buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val action = item.optString("action")
                    if (action.isNotBlank()) {
                        add(LastAction(at = item.optString("at"), action = action))
                    }
                }
            }
        }
    }
}

object ReportFactory {
    fun crash(context: Context, thread: Thread, throwable: Throwable): BugReport =
        build(
            context = context,
            kind = BugReportKind.CRASH,
            message = describeThrowable(throwable),
            throwable = throwable,
            threadName = thread.name,
        )

    fun error(
        context: Context,
        throwable: Throwable,
        label: String,
    ): BugReport = build(
        context = context,
        kind = BugReportKind.ERROR,
        message = label.ifBlank { describeThrowable(throwable) },
        throwable = throwable,
        threadName = Thread.currentThread().name,
    )

    fun manual(
        context: Context,
        message: String,
    ): BugReport = build(
        context = context,
        kind = BugReportKind.MANUAL,
        message = message,
        throwable = null,
        threadName = Thread.currentThread().name,
    )

    private fun build(
        context: Context,
        kind: BugReportKind,
        message: String,
        throwable: Throwable?,
        threadName: String,
    ): BugReport = BugReport(
        kind = kind.wireValue,
        message = message,
        stacktrace = throwable?.stackTraceText().orEmpty(),
        threadName = threadName,
        screen = ActionRecorder.currentScreen,
        appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        locale = Locale.getDefault().toLanguageTag(),
        lastActions = ActionRecorder.snapshot(),
        serverUrl = ReportConfig.baseUrl(),
    ).truncatedCopy()

    private fun describeThrowable(throwable: Throwable): String {
        val type = throwable.javaClass.name
        val detail = throwable.message.orEmpty().trim()
        return if (detail.isBlank()) type else "$type: $detail"
    }

    private fun Throwable.stackTraceText(): String {
        val writer = StringWriter()
        PrintWriter(writer).use { printWriter ->
            printStackTrace(printWriter)
        }
        return writer.toString()
    }
}
