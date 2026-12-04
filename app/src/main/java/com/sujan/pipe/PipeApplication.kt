package com.sujan.pipe

import android.app.Application
import com.sujan.pipe.service.YouTubeMediaSessionTracker

class PipeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Attach passive MediaSession listener on process start without calling startForegroundService()
        // from background wakeups (which throws ForegroundServiceStartNotAllowedException on API 31+).
        // YouTubeWatchKeepAliveService is synced from MainActivity, NotificationListener, and BootReceiver.
        YouTubeMediaSessionTracker.start(this)
    }
}
