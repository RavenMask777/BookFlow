# BookFlow 2.0 Release R8 / ProGuard Rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep BuildConfig metadata
-keep class app.bookflow.reader.BuildConfig { *; }

# Android WebView / androidx.webkit classes used by ReaderWebViewOwner
-keepclassmembers class * extends android.webkit.WebViewClient {
    public *;
}
-keep class androidx.webkit.** { *; }

# Keep offline model enums and data classes intact for reflection-free deterministic state
-keep class app.bookflow.core.model.** { *; }
-keep class app.bookflow.core.epub.** { *; }
-keep class app.bookflow.reader.data.** { *; }

# Strip verbose/debug logs in release APK builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
