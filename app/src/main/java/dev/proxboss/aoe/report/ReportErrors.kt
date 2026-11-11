package dev.proxboss.aoe.report

/**
 * Helper à appeler depuis les ViewModels lorsqu'une erreur est attrapée.
 * L'enregistrement est asynchrone et ne bloque jamais l'appelant.
 *
 * Exemple :
 *   runCatching { chargerSession(id) }
 *       .onFailure { reportError(it, "SessionDetail/chargerSession") }
 */
fun reportError(throwable: Throwable, context: String) {
    ReportQueue.reportError(throwable, context)
}
