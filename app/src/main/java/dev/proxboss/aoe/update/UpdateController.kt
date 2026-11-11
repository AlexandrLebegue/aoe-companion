package dev.proxboss.aoe.update

import android.content.Context
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo) : UpdateState
    data class Installing(val info: UpdateInfo) : UpdateState
    data class NeedsInstallPermission(val info: UpdateInfo, val apk: File) : UpdateState
    data class Error(val message: String) : UpdateState
}

class UpdateController(
    context: Context,
    private val scope: CoroutineScope,
    private val checker: UpdateChecker = UpdateChecker(),
    private val downloader: UpdateDownloader = UpdateDownloader(),
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _banner = MutableStateFlow<UpdateState?>(null)
    val banner: StateFlow<UpdateState?> = _banner.asStateFlow()

    private var checkedThisLaunch = false

    fun checkOnLaunch() {
        if (checkedThisLaunch) return
        checkedThisLaunch = true
        check()
    }

    fun check() {
        if (_state.value is UpdateState.Checking || _state.value is UpdateState.Downloading) return
        scope.launch {
            _state.value = UpdateState.Checking
            updateBanner()
            _state.value = when (val result = checker.check()) {
                UpdateChecker.Result.UpToDate -> UpdateState.UpToDate
                is UpdateChecker.Result.Available -> UpdateState.Available(result.info)
                is UpdateChecker.Result.Error -> UpdateState.Error(result.message)
            }
            updateBanner()
        }
    }

    fun install() {
        val current = _state.value
        when (current) {
            is UpdateState.NeedsInstallPermission -> {
                if (ApkInstaller.canInstall(appContext)) {
                    openInstaller(current.info, current.apk)
                } else {
                    ApkInstaller.openUnknownSourcesSettings(appContext)
                }
            }
            is UpdateState.Available -> download(current.info)
            else -> Unit
        }
    }

    fun openInstallPermission() {
        ApkInstaller.openUnknownSourcesSettings(appContext)
    }

    fun postpone() {
        val until = System.currentTimeMillis() + POSTPONE_MILLIS
        prefs.edit().putLong(KEY_POSTPONED_UNTIL, until).apply()
        updateBanner()
    }

    private fun download(info: UpdateInfo) {
        if (_state.value is UpdateState.Downloading) return
        scope.launch {
            _state.value = UpdateState.Downloading(info)
            updateBanner()
            val directory = File(appContext.cacheDir, "updates")
            when (val result = downloader.download(baseUrl(), info, directory)) {
                is UpdateDownloader.Result.Ok -> {
                    if (ApkInstaller.canInstall(appContext)) {
                        openInstaller(info, result.file)
                    } else {
                        _state.value = UpdateState.NeedsInstallPermission(info, result.file)
                        updateBanner()
                    }
                }
                is UpdateDownloader.Result.Error -> {
                    _state.value = UpdateState.Error(result.message)
                    updateBanner()
                }
            }
        }
    }

    private fun openInstaller(info: UpdateInfo, apk: File) {
        _state.value = if (ApkInstaller.install(appContext, apk)) {
            UpdateState.Installing(info)
        } else {
            UpdateState.Error("Impossible d'ouvrir l'installateur Android.")
        }
        updateBanner()
    }

    private fun baseUrl(): String = dev.proxboss.aoe.report.ReportConfig.baseUrl()

    private fun updateBanner() {
        val postponedUntil = prefs.getLong(KEY_POSTPONED_UNTIL, 0L)
        val current = _state.value
        _banner.value = when {
            System.currentTimeMillis() < postponedUntil -> null
            current is UpdateState.Available ||
                current is UpdateState.Downloading ||
                current is UpdateState.NeedsInstallPermission -> current
            else -> null
        }
    }

    private companion object {
        const val PREFS_NAME = "aoe_update"
        const val KEY_POSTPONED_UNTIL = "postponed_until"
        const val POSTPONE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
