# Keep API models for kotlinx.serialization.
-keep class com.quranapp.android.api.models.** { *; }

# Keep TaskWorker implementations instantiated via reflection.
-keep class * implements com.quranapp.android.task.TaskWorker { public <init>(); }
