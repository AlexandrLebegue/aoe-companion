package dev.proxboss.aoe.report

import java.time.Instant
import java.util.ArrayDeque

data class LastAction(
    val at: String,
    val action: String,
)

/**
 * Ring buffer en mémoire des dernières actions applicatives. Il est alimenté
 * par la navigation, les appels réseau et les erreurs attrapées, puis joint au
 * prochain rapport de bug.
 */
object ActionRecorder {
    private const val MAX_ENTRIES = 30
    private const val MAX_ACTION_LENGTH = 240

    private val lock = Any()
    private val entries = ArrayDeque<LastAction>(MAX_ENTRIES)

    @Volatile
    var currentScreen: String? = null
        private set

    fun navigation(route: String?) {
        val safeRoute = route.orEmpty().trim()
        if (safeRoute.isNotEmpty()) {
            currentScreen = safeRoute.take(MAX_ACTION_LENGTH)
        }
        record("navigation " + safeRoute.ifBlank { "(inconnue)" })
    }

    fun http(method: String, path: String, status: Int) {
        record("http $method ${sanitizePath(path)} -> $status")
    }

    fun networkError(method: String, path: String, reason: String) {
        record("http $method ${sanitizePath(path)} !! ${reason.take(120)}")
    }

    fun record(action: String) {
        if (action.isBlank()) return
        val entry = LastAction(
            at = Instant.now().toString(),
            action = action.replace(Regex("\\s+"), " ").take(MAX_ACTION_LENGTH),
        )
        synchronized(lock) {
            if (entries.size >= MAX_ENTRIES) entries.removeFirst()
            entries.addLast(entry)
        }
    }

    fun snapshot(): List<LastAction> = synchronized(lock) { entries.toList() }

    private fun sanitizePath(path: String): String {
        val withoutQuery = path.substringBefore('?').substringBefore('#')
        return withoutQuery.ifBlank { "/" }
    }
}
