# Keep model classes & enums referenced by name or serialization
-keep class com.sujan.pipe.model.** { *; }

# Keep WorkManager CoroutineWorker instantiated via reflection
-keep class com.sujan.pipe.data.HourlyFileIndexWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep Android manifest components (services, receivers, widgets)
-keep class com.sujan.pipe.widget.PipeWidgetProvider { *; }
-keep class com.sujan.pipe.tile.PipeTileService { *; }
-keep class com.sujan.pipe.service.YouTubeWatchListenerService { *; }
-keep class com.sujan.pipe.service.YouTubeWatchKeepAliveService { *; }
-keep class com.sujan.pipe.service.PipeBootRebindReceiver { *; }
