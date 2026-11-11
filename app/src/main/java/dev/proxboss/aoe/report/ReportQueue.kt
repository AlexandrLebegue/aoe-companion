package dev.proxboss.aoe.report

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * File d'attente locale des rapports de bug.
 *
 * Un fichier JSON par rapport dans filesDir/reports/. L'écriture est atomique
 * (fichier temporaire + rename) pour qu'un crash ne laisse jamais un rapport
 * tronqué. Les envois HTTP sont sérialisés hors du thread principal.
 */
object ReportQueue {
    private const val REPORTS_DIR = "reports"
    private const val MAX_ATTEMPTS = 20
    private const val RETRY_DELAY_MS = 30_000L
    private val MAX_AGE: Duration = Duration.ofDays(7)
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var retryJob: Job? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        reportsDir()?.mkdirs()
    }

    /** Écriture synchrone, utilisée par le handler de crash avant de déléguer. */
    fun saveBlocking(report: BugReport) {
        val dir = reportsDir() ?: return
        dir.mkdirs()
        val target = File(dir, "${safeName(report.id)}.json")
        val temp = File(dir, "${safeName(report.id)}.json.tmp")
        val bytes = report.truncatedCopy().toJsonString().toByteArray(StandardCharsets.UTF_8)
        FileOutputStream(temp).use { output ->
            output.write(bytes)
            output.flush()
            output.fd.sync()
        }
        if (!temp.renameTo(target)) {
            target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                throw IllegalStateException("Impossible d'écrire le rapport local")
            }
        }
    }

    fun capture(report: BugReport) {
        scope.launch {
            runCatching { saveBlocking(report) }
            drain()
        }
    }

    fun reportError(throwable: Throwable, context: String) {
        val app = appContext ?: return
        capture(ReportFactory.error(app, throwable, context))
    }

    fun captureManual(message: String) {
        val app = appContext ?: return
        capture(ReportFactory.manual(app, message))
    }

    /** Déclenché au démarrage, à chaque retour au premier plan et en réessai. */
    fun retryNow() {
        scope.launch { drain() }
    }

    private suspend fun drain() {
        mutex.withLock {
            val dir = reportsDir() ?: return
            if (!ReportConfig.sendingEnabled()) {
                purge(dir)
                return
            }
            purge(dir)
            var failed = false
            dir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".json") }
                ?.forEach { file ->
                    val report = runCatching {
                        BugReport.fromJson(file.readText(StandardCharsets.UTF_8))
                    }.getOrNull()
                    if (report == null) {
                        file.delete()
                        return@forEach
                    }
                    when {
                        report.attempts >= MAX_ATTEMPTS -> file.delete()
                        send(report) -> file.delete()
                        else -> {
                            failed = true
                            runCatching { saveBlocking(report.copy(attempts = report.attempts + 1)) }
                        }
                    }
                }
            if (failed) scheduleRetry()
        }
    }

    private fun scheduleRetry() {
        if (retryJob?.isActive == true) return
        retryJob = scope.launch {
            delay(RETRY_DELAY_MS)
            drain()
        }
    }

    private fun send(report: BugReport): Boolean {
        val base = ReportConfig.baseUrl()
        val key = ReportConfig.reportKey()
        if (base.isBlank() || key.isBlank()) return false
        val url = base.trimEnd('/') + "/api/bugreports"
        val request = runCatching {
            Request.Builder()
                .url(url)
                .header("X-Report-Key", key)
                .post(report.toJsonString().toRequestBody(JSON_MEDIA))
                .build()
        }.getOrNull() ?: return false
        return runCatching {
            http.newCall(request).execute().use { response ->
                ActionRecorder.http("POST", "/api/bugreports", response.code)
                response.isSuccessful
            }
        }.getOrElse { error ->
            ActionRecorder.networkError("POST", "/api/bugreports", error.javaClass.simpleName)
            false
        }
    }

    private fun purge(dir: File) {
        val cutoff = Instant.now().minus(MAX_AGE)
        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val createdAt = runCatching {
                BugReport.fromJson(file.readText(StandardCharsets.UTF_8))?.createdAt
            }.getOrNull()
            val expired = if (createdAt.isNullOrBlank()) {
                file.lastModified() < cutoff.toEpochMilli()
            } else {
                runCatching { Instant.parse(createdAt).isBefore(cutoff) }.getOrDefault(false)
            }
            if (expired) file.delete()
        }
    }

    private fun reportsDir(): File? = appContext?.let { File(it.filesDir, REPORTS_DIR) }

    private fun safeName(value: String): String {
        val cleaned = value.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return cleaned.ifBlank { java.util.UUID.randomUUID().toString() }
    }
}
