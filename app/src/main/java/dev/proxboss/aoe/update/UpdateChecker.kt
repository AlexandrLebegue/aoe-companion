package dev.proxboss.aoe.update

import dev.proxboss.aoe.BuildConfig
import dev.proxboss.aoe.report.ReportConfig
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class UpdateInfo(
    val version: String,
    val versionCode: Int,
    val sizeBytes: Long,
    val publishedAt: String?,
)

fun isUpdateAvailable(localVersionCode: Int, remoteVersionCode: Int): Boolean =
    remoteVersionCode > localVersionCode

class UpdateChecker(
    private val baseUrlProvider: () -> String = { ReportConfig.baseUrl() },
    private val localVersionCode: Int = BuildConfig.VERSION_CODE,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .build(),
) {
    sealed interface Result {
        data object UpToDate : Result
        data class Available(val info: UpdateInfo) : Result
        data class Error(val message: String) : Result
    }

    suspend fun check(): Result = withContext(Dispatchers.IO) {
        try {
            val baseUrl = baseUrlProvider().trim().trimEnd('/')
            if (baseUrl.isBlank()) {
                return@withContext Result.Error("URL du store non configurée.")
            }
            val request = Request.Builder()
                .url("$baseUrl/api/apps/aoe-companion")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.Error("Le store a répondu ${response.code}.")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.Error("Réponse vide du store.")
                }
                val latest = runCatching { JSONObject(body).optJSONObject("latestVersion") }
                    .getOrNull()
                    ?: return@withContext Result.Error("Réponse du store illisible.")
                val version = latest.optString("version").trim()
                val versionCode = latest.optInt("versionCode", 0)
                val sizeBytes = latest.optLong("sizeBytes", 0L)
                val publishedAt = latest.optString("publishedAt").takeIf { it.isNotBlank() }
                if (version.isBlank() || versionCode <= 0 || sizeBytes <= 0) {
                    return@withContext Result.Error("Version distante invalide.")
                }
                val info = UpdateInfo(version, versionCode, sizeBytes, publishedAt)
                if (isUpdateAvailable(localVersionCode, versionCode)) {
                    Result.Available(info)
                } else {
                    Result.UpToDate
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error("Impossible de joindre le store : ${e.message ?: "erreur réseau"}")
        }
    }
}
