# WorkManager's Room database is instantiated reflectively at startup.
-keepclassmembers class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}
