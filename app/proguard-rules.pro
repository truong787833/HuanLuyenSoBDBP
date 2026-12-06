# ProGuard rules
-keep class fi.iki.elonen.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
