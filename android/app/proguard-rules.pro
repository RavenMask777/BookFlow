# BookFlow 2.0 Release R8 / ProGuard Rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep BuildConfig metadata read by diagnostics and benchmark headers
-keep class app.bookflow.reader.BuildConfig { *; }

# Keep WebViewClient subclass public callbacks invoked by Chromium/Android framework
-keepclassmembers class * extends android.webkit.WebViewClient {
    public *;
}

# Keep only WebViewCompat reflection/Chromium proxy interfaces instead of all androidx.webkit.**
# NOTE: Verify full release R8 shrinking (assembleRelease) in GitHub Actions CI.
-keep interface androidx.webkit.WebViewCompat$WebMessageListener { *; }
-keep class org.chromium.support_lib_boundary.** { *; }

# Preserve enum value lookup helpers used for persisted JSON wire names (no blanket model keeps needed)
-keepclassmembers enum app.bookflow.core.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep enum app.bookflow.migration.MigrationPhase { *; }

# Strip verbose/debug logs in release APK builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
