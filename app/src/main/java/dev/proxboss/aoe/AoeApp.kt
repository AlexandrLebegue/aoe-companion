package dev.proxboss.aoe

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Process
import dev.proxboss.aoe.report.ReportConfig
import dev.proxboss.aoe.report.ReportFactory
import dev.proxboss.aoe.report.ReportQueue
import kotlinx.coroutines.launch

class AoeApp : AoEApplication() {
    override fun onCreate() {
        super.onCreate()
        ReportConfig.init(this)
        ReportQueue.init(this)
        installCrashHandler()
        registerLifecycleRetries()
        container.scope.launch {
            container.settings.settings.collect { settings ->
                ReportConfig.updateBaseUrl(settings.reportBaseUrl)
                container.updateController.checkOnLaunch()
            }
        }
        ReportQueue.retryNow()
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                ReportQueue.saveBlocking(ReportFactory.crash(this, thread, throwable))
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    private fun registerLifecycleRetries() {
        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                ReportQueue.retryNow()
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
