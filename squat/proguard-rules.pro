# R8/ProGuard keep rules for 100일 스쿼트 (kr.squat100.app)
#
# The apps are mostly a WebView (assets/index.html) with a thin Java shell, so the
# things R8 must not rename or strip are small and listed here explicitly.

# Keep runtime annotations (needed for @JavascriptInterface reflection) and metadata
# that libraries read reflectively.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# WebView JavaScript bridge: index.html calls window.Android.<method>() by name
# (status, setAlarm, setPlan, test, copy, adBreak, openNotifSettings,
# openExactSettings). Method names and signatures must survive obfuscation.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class kr.squat100.app.Bridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Manifest-declared components. Android Gradle Plugin also generates keep rules
# from AndroidManifest.xml; these are repeated here so a manifest edit can never
# leave the alarm receiver renamed (a missing receiver fails quietly).
-keep class kr.squat100.app.MainActivity { <init>(); }
-keep class kr.squat100.app.Alarm { <init>(); }
