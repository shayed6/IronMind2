# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep BroadcastReceiver, Foreground Service, WorkManager Workers, and Hilt EntryPoints for reminder reliability
-keep class com.ironmind.shayed.app.service.reminder.IronAlarmReceiver { *; }
-keep class com.ironmind.shayed.app.service.FocusTimerService { *; }
-keep class com.ironmind.shayed.app.util.faith.PrayerReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.ironmind.shayed.app.util.faith.FaithReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.ironmind.shayed.app.util.faith.FaithDailyRecomputeWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep interface com.ironmind.shayed.app.service.reminder.ReminderReceiverEntryPoint { *; }
-keep interface com.ironmind.shayed.app.util.faith.FaithWorkerEntryPoint { *; }
