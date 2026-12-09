package com.r3ap3redit.anisurgex.platform

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/** Public lifecycle callbacks replace reflection into ActivityThread's private fields. */
internal object AndroidActivityTracker : Application.ActivityLifecycleCallbacks {
    private var resumed = WeakReference<Activity>(null)
    val current: Activity? get() = resumed.get()

    override fun onActivityResumed(activity: Activity) { resumed = WeakReference(activity) }
    override fun onActivityPaused(activity: Activity) { clear(activity) }
    override fun onActivityDestroyed(activity: Activity) { clear(activity) }
    private fun clear(activity: Activity) {
        if (resumed.get() === activity) resumed.clear()
    }
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
