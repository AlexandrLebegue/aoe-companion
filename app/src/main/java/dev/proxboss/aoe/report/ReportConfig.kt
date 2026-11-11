package dev.proxboss.aoe.report

import android.content.Context
import dev.proxboss.aoe.BuildConfig

/**
 * Configuration de la remontée de bugs.
 *
 * - [baseUrl] provient des réglages existants (URL du serveur AoE).
 * - La clé vient de [BuildConfig.REPORT_KEY] (vide = envoi désactivé) et peut
 *   être surchargée dans les préférences dédiées du paquet report.
 *
 * L'écran Settings n'étant pas dans la zone de l'agent report, le champ UI
 * correspondant est demandé dans docs/icd/REQUESTS-report.md.
 */
object ReportConfig {
    private const val PREFS_NAME = "aoe_report"
    private const val KEY_REPORT = "report_key"

    @Volatile
    private var key: String = BuildConfig.REPORT_KEY.trim()

    @Volatile
    private var baseUrl: String = ""

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_REPORT, null)?.trim().orEmpty()
        if (stored.isNotEmpty()) {
            key = stored
        } else if (BuildConfig.REPORT_KEY.isNotBlank()) {
            prefs.edit().putString(KEY_REPORT, BuildConfig.REPORT_KEY).apply()
        }
    }

    fun updateBaseUrl(url: String) {
        baseUrl = url.trim().trimEnd('/')
    }

    fun setReportKey(value: String, context: Context? = null) {
        val normalized = value.trim()
        key = normalized
        if (context != null) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_REPORT, normalized)
                .apply()
        }
    }

    fun baseUrl(): String = baseUrl

    fun reportKey(): String = key

    fun sendingEnabled(): Boolean = baseUrl.isNotBlank() && key.isNotBlank()
}
