# TaskWorker implementations are created by Class.forName from names persisted
# in WorkManager input data. Keep class names and no-arg constructors.
-keep class * implements com.quranapp.android.task.TaskWorker {
    public <init>();
}
