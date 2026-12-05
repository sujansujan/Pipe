package com.sujan.pipe

import android.app.Application
import com.sujan.pipe.data.DeviceIntegrationManager
import com.sujan.pipe.service.YouTubeMediaSessionTracker

class PipeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Attach passive MediaSession listener on process start without calling startForegroundService()
        // from background wakeups (which throws ForegroundServiceStartNotAllowedException on API 31+).
        // YouTubeWatchKeepAliveService is synced from MainActivity, NotificationListener, and BootReceiver.
        YouTubeMediaSessionTracker.start(this)
        // Watch MediaStore changes passively (1.5s debounced) so newly saved Downloads/DCIM/Documents appear immediately.
        DeviceIntegrationManager.registerMediaStoreDeltaObserver(this)
    }
}
