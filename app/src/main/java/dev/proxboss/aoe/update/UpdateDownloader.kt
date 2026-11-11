package dev.proxboss.aoe.update

import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class UpdateDownloader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build(),
) {
    sealed interface Result {
        data class Ok(val file: File) : Result
        data class Error(val message: String) : Result
    }

    suspend fun download(
        baseUrl: String,
        info: UpdateInfo,
        directory: File,
    ): Result = withContext(Dispatchers.IO) {
        try {
            if (info.sizeBytes <= 0) {
                return@withContext Result.Error("Taille de mise à jour inconnue.")
            }
            if (!directory.exists() && !directory.mkdirs()) {
                return@withContext Result.Error("Dossier de téléchargement indisponible.")
            }
            val target = File(directory, "aoe-companion-${info.version}.apk")
            if (target.isFile && sizeMatches(info.sizeBytes, target.length())) {
                return@withContext Result.Ok(target)
            }
            val normalizedBase = baseUrl.trim().trimEnd('/')
            if (normalizedBase.isBlank()) {
                return@withContext Result.Error("URL du store non configurée.")
            }
            val part = File(directory, "${target.name}.part")
            val request = Request.Builder()
                .url("$normalizedBase/api/apps/aoe-companion/versions/${info.version}/download")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.Error("Téléchargement impossible (HTTP ${response.code}).")
                }
                val body = response.body
                    ?: return@withContext Result.Error("Réponse vide du store.")
                part.delete()
                var received = 0L
                body.byteStream().use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            received += read
                        }
                    }
                }
                if (!sizeMatches(info.sizeBytes, received)) {
                    part.delete()
                    return@withContext Result.Error(
                        "Téléchargement incomplet ($received octets reçus, ${info.sizeBytes} attendus).",
                    )
                }
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                Result.Ok(target)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error("Téléchargement impossible : ${e.message ?: "erreur réseau"}")
        }
    }

    companion object {
        fun sizeMatches(expectedBytes: Long, actualBytes: Long): Boolean =
            expectedBytes > 0 && expectedBytes == actualBytes
    }
}
