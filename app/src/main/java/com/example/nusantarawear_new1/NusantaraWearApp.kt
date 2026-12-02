package com.example.nusantarawear_new1

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.utils.SoundManager

class NusantaraWearApp : Application(), Application.ActivityLifecycleCallbacks {

    private var startedActivityCount = 0

    override fun onCreate() {
        super.onCreate()
        SessionManager.init(this)
        SoundManager.init(this)
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityStarted(activity: Activity) {
        if (startedActivityCount == 0) {
            SoundManager.startOrResume(this)
        }
        startedActivityCount++
    }

    override fun onActivityResumed(activity: Activity) {
        SoundManager.startOrResume(this)
    }

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivityStopped(activity: Activity) {
        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
        if (startedActivityCount == 0 && !activity.isChangingConfigurations) {
            SoundManager.pause()
        }
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {}
}

