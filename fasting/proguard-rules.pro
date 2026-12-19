# R8/ProGuard keep rules for 단식 타이머 (com.kelvin.fasting)
#
# The apps are mostly a WebView (assets/index.html) with a thin Java shell, so the
# things R8 must not rename or strip are small and listed here explicitly.

# Keep runtime annotations (needed for @JavascriptInterface reflection) and metadata
# that libraries read reflectively.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# WebView JavaScript bridge: index.html calls window.Android.<method>() by name
# (info, openBattery, openExact, openFsi, openNotif, schedule, setStatus, share,
# testAlarm, adBreak). Method names and signatures must survive obfuscation.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.kelvin.fasting.MainActivity$Bridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Manifest-declared components. Android Gradle Plugin also generates keep rules
# from AndroidManifest.xml; these are repeated here so a manifest edit can never
# leave an alarm receiver/activity renamed (alarms would fail quietly).
-keep class com.kelvin.fasting.MainActivity { <init>(); }
-keep class com.kelvin.fasting.AlarmActivity { <init>(); }
-keep class com.kelvin.fasting.AlarmReceiver { <init>(); }
-keep class com.kelvin.fasting.BootReceiver { <init>(); }
