package kr.squat100.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.Settings;
import android.webkit.JavascriptInterface;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Bridge {
    final Context c;
    final MainActivity act;

    Bridge(MainActivity a) {
        this.act = a;
        this.c = a.getApplicationContext();
    }

    SharedPreferences p() {
        return c.getSharedPreferences("sq", Context.MODE_PRIVATE);
    }

    @JavascriptInterface
    public void copy(String text) {
        ((ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("backup", text));
    }

    @JavascriptInterface
    public void openExactSettings() {
        start(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + c.getPackageName())), true);
    }

    @JavascriptInterface
    public void openNotifSettings() {
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        i.putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
        start(i, true);
    }

    @JavascriptInterface
    public void setAlarm(int h, int m, boolean on) {
        p().edit().putInt("h", h).putInt("m", m).putBoolean("on", on).putBoolean("init", true).commit();
        Alarm.schedule(c);
    }

    @JavascriptInterface
    public void setPlan(String json) {
        p().edit().putString("plan", json).apply();
    }

    @JavascriptInterface
    public String status() {
        try {
            SharedPreferences s = p();
            JSONObject o = new JSONObject();
            o.put("init", s.getBoolean("init", false));
            o.put("on", s.getBoolean("on", true));
            o.put("h", s.getInt("h", 21));
            o.put("m", s.getInt("m", 0));
            o.put("notif", Alarm.notifEnabled(c));
            o.put("exact", Alarm.canExact(c));
            o.put("next", new SimpleDateFormat("M월 d일 (E) HH:mm", Locale.KOREA).format(new Date(Alarm.next(c))));
            return o.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    @JavascriptInterface
    public void test() {
        Alarm.notify(c, true);
    }

    /** Natural break in the flow (daily goal reached). The native side decides whether an ad is shown. */
    @JavascriptInterface
    public void adBreak() {
        if (act.ads != null) act.ads.adBreak();
    }

    void start(Intent i, boolean fallback) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(i);
        } catch (Exception e) {
            if (fallback) {
                start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + c.getPackageName())), false);
            }
        }
    }
}
