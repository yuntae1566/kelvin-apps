package kr.squat100.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.activity.ComponentActivity;

public class MainActivity extends ComponentActivity {
    static final int THEME = 0xFFFF5B1F;
    WebView wv;
    Ads ads;
    private LinearLayout root;
    private View statusBg;
    private FrameLayout adBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        statusBg = new View(this);
        statusBg.setBackgroundColor(THEME);
        root.addView(statusBg, new LinearLayout.LayoutParams(-1, 0));

        wv = new WebView(this);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);
        wv.addJavascriptInterface(new Bridge(this), "Android");
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.startsWith("file:")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) {
                }
                return true;
            }
        });
        root.addView(wv, new LinearLayout.LayoutParams(-1, 0, 1f));

        adBox = new FrameLayout(this);
        root.addView(adBox, new LinearLayout.LayoutParams(-1, -2));

        applyInsets();
        applyColors();
        setContentView(root);
        wv.loadUrl("file:///android_asset/index.html");

        Alarm.schedule(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        ads = new Ads(this, adBox);
        ads.start();
    }

    /** targetSdk 35+ draws edge-to-edge: pad the content so it stays clear of the status, navigation and keyboard areas. */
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
        int bg = dark ? 0xFF111214 : 0xFFFFFFFF;
        root.setBackgroundColor(bg);
        adBox.setBackgroundColor(bg);
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        applyColors();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (wv != null) wv.evaluateJavascript("window.onNative&&onNative()", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wv != null) wv.evaluateJavascript("window.onNative&&onNative()", null);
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
}
