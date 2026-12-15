package com.kelvin.fasting;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends ComponentActivity {
    private static final int REQ_FILE = 11;
    private ValueCallback<Uri[]> fileCb;
    private WebView web;
    private Ads ads;
    private LinearLayout root;
    private View statusBg;
    private FrameLayout adBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Fasting.channels(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        statusBg = new View(this);
        statusBg.setBackgroundColor(Fasting.THEME);
        root.addView(statusBg, new LinearLayout.LayoutParams(-1, 0));

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT)
                            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));

        adBox = new FrameLayout(this);
        root.addView(adBox, new LinearLayout.LayoutParams(-1, -2));

        applyInsets();
        applyColors();
        setContentView(root);
        web.loadDataWithBaseURL("https://fasting.app/", readAsset("index.html"), "text/html", "utf-8", null);

        // Back keeps the timer running in the background instead of closing the app.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Fasting.reschedule(this, true);
        Fasting.postStatus(this);

        ads = new Ads(this, adBox);
        ads.start();
    }

    private void applyInsets() {
        root.setOnApplyWindowInsetsListener((v, in) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets sys = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Insets ime = in.getInsets(WindowInsets.Type.ime());
                top = sys.top; left = sys.left; right = sys.right;
                bottom = Math.max(sys.bottom, ime.bottom);
            } else {
                top = in.getSystemWindowInsetTop(); left = in.getSystemWindowInsetLeft();
                right = in.getSystemWindowInsetRight(); bottom = in.getSystemWindowInsetBottom();
            }
            statusBg.getLayoutParams().height = top;
            statusBg.requestLayout();
            v.setPadding(left, 0, right, bottom);
            return in;
        });
    }

    private void applyColors() {
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        int bg = dark ? 0xFF141112 : 0xFFF7F4F4;
        root.setBackgroundColor(bg);
        adBox.setBackgroundColor(bg);
    }

    private String readAsset(String name) {
        try (InputStream is = getAssets().open(name)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } catch (Exception e) {
            return "<h3>앱 파일을 읽을 수 없습니다</h3>";
        }
    }

    private void open(Intent i) {
        runOnUiThread(() -> {
            try {
                startActivity(i);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName())));
                } catch (Exception ignored) {
                }
            }
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_FILE && fileCb != null) {
            Uri[] r = (res == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{data.getData()} : null;
            fileCb.onReceiveValue(r);
            fileCb = null;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        applyColors();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (web != null) web.evaluateJavascript("window.onNativeResume&&onNativeResume()", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript("window.onNativeResume&&onNativeResume()", null);
        if (ads != null) ads.resume();
    }

    @Override
    protected void onPause() {
        if (ads != null) ads.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (ads != null) ads.destroy();
        super.onDestroy();
    }

    class Bridge {
        @JavascriptInterface
        public String info() {
            JSONObject o = new JSONObject();
            try {
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                o.put("notif", nm.areNotificationsEnabled());
                o.put("exact", Fasting.canExact(MainActivity.this));
                o.put("fsi", Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent());
                o.put("battery", ((PowerManager) getSystemService(POWER_SERVICE))
                        .isIgnoringBatteryOptimizations(getPackageName()));
                AlarmManager.AlarmClockInfo next = ((AlarmManager) getSystemService(ALARM_SERVICE)).getNextAlarmClock();
                o.put("next", next != null ? next.getTriggerTime() : 0);
            } catch (Exception ignored) {
            }
            return o.toString();
        }

        /** Opens the system battery-optimization list (no restricted permission needed). */
        @JavascriptInterface
        public void openBattery() {
            open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }

        @JavascriptInterface
        public void openExact() {
            if (Build.VERSION.SDK_INT >= 31) {
                open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
            }
        }

        @JavascriptInterface
        public void openFsi() {
            if (Build.VERSION.SDK_INT >= 34) {
                open(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName())));
            }
        }

        @JavascriptInterface
        public void openNotif() {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));
            } else {
                open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
        }

        @JavascriptInterface
        public void schedule(String json) {
            Fasting.schedule(MainActivity.this, json);
        }

        @JavascriptInterface
        public void setStatus(String json) {
            Fasting.saveStatus(MainActivity.this, json);
        }

        @JavascriptInterface
        public void share(String subject, String text) {
            open(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, subject)
                    .putExtra(Intent.EXTRA_TEXT, text), subject));
        }

        @JavascriptInterface
        public void testAlarm(int sec) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", "test");
                o.put("kind", "ring");
                o.put("title", "알람 테스트");
                o.put("body", "알람이 정상적으로 울립니다.");
                long at = System.currentTimeMillis() + sec * 1000L;
                o.put("at", at);
                Fasting.setExact(MainActivity.this, (AlarmManager) getSystemService(ALARM_SERVICE), at,
                        Fasting.alarmPi(MainActivity.this, 25, o.toString(), true));
            } catch (Exception ignored) {
            }
        }

        /** Natural break (a fast just finished). The native side decides whether an ad is shown. */
        @JavascriptInterface
        public void adBreak() {
            if (ads != null) ads.adBreak();
        }
    }
}
