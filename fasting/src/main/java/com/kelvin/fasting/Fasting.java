package com.kelvin.fasting;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

final class Fasting {
    static final String ACT_ALARM = "com.kelvin.fasting.ALARM";
    static final String ACT_DISMISS = "com.kelvin.fasting.DISMISS";
    static final String ACT_REPOST = "com.kelvin.fasting.REPOST";
    static final String CH_ALARM = "alarm_v1";
    static final String CH_REMIND = "remind_v1";
    static final String CH_STATUS = "status_v1";
    static final int MAX_SLOTS = 24;
    static final int STATUS_ID = 1;
    static final int THEME = 0xFF6E1A2A;
    private static final int IMM = PendingIntent.FLAG_IMMUTABLE;

    private Fasting() { }

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("fasting", Context.MODE_PRIVATE);
    }

    static Uri alarmUri() {
        Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        return u;
    }

    static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        return ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).canScheduleExactAlarms();
    }

    static void channels(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel a = new NotificationChannel(CH_ALARM, "단식 알람 (목표 시각)", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("목표 시각과 식사 마감에 알람음으로 울립니다");
        a.setSound(alarmUri(), new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        a.enableVibration(true);
        a.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 600});
        a.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(a);

        NotificationChannel r = new NotificationChannel(CH_REMIND, "단식 사전 알림 (1시간·30분 전)", NotificationManager.IMPORTANCE_HIGH);
        r.enableVibration(true);
        r.setVibrationPattern(new long[]{0, 400, 200, 400});
        r.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(r);

        NotificationChannel s = new NotificationChannel(CH_STATUS, "진행 상태 (상단 고정)", NotificationManager.IMPORTANCE_LOW);
        s.setShowBadge(false);
        s.setSound(null, null);
        s.enableVibration(false);
        s.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(s);
    }

    static PendingIntent openApp(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | IMM);
    }

    static PendingIntent alarmPi(Context c, int slot, String item, boolean create) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACT_ALARM)
                .setData(Uri.parse("fasting://slot/" + slot));
        if (item != null) i.putExtra("item", item);
        int flags = (create ? PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_NO_CREATE) | IMM;
        return PendingIntent.getBroadcast(c, slot + 1000, i, flags);
    }

    static void setExact(Context c, AlarmManager am, long at, PendingIntent pi) {
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, openApp(c)), pi);
        } catch (SecurityException e) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } catch (SecurityException e2) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        }
    }

    static void schedule(Context c, String json) {
        sp(c).edit().putString("alarms", json == null ? "[]" : json).apply();
        reschedule(c, false);
    }

    /** Re-arm every future alarm. With restoreStatus, also restore the latest past status (after reboot). */
    static void reschedule(Context c, boolean restoreStatus) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < MAX_SLOTS; i++) {
            PendingIntent old = alarmPi(c, i, null, false);
            if (old != null) {
                am.cancel(old);
                old.cancel();
            }
        }
        try {
            JSONArray arr = new JSONArray(sp(c).getString("alarms", "[]"));
            long now = System.currentTimeMillis();
            String lastStatus = null;
            long lastAt = 0;
            int slot = 0;
            for (int k = 0; k < arr.length() && slot < MAX_SLOTS; k++) {
                JSONObject it = arr.getJSONObject(k);
                long at = it.getLong("at");
                if (at > now) {
                    setExact(c, am, at, alarmPi(c, slot++, it.toString(), true));
                } else if (restoreStatus && it.has("status") && !it.isNull("status") && at >= lastAt) {
                    lastStatus = it.getJSONObject("status").toString();
                    lastAt = at;
                }
            }
            if (lastStatus != null) saveStatus(c, lastStatus);
        } catch (Exception ignored) {
        }
    }

    static void saveStatus(Context c, String json) {
        sp(c).edit().putString("status", json == null ? "" : json).apply();
        postStatus(c);
    }

    static void postStatus(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        String raw = sp(c).getString("status", "");
        if (raw == null || raw.length() < 2) {
            nm.cancel(STATUS_ID);
            return;
        }
        try {
            channels(c);
            JSONObject o = new JSONObject(raw);
            Notification.Builder b = new Notification.Builder(c, CH_STATUS)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(THEME)
                    .setContentTitle(o.optString("title"))
                    .setContentText(o.optString("text"))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(true)
                    .setWhen(o.optLong("when", System.currentTimeMillis()))
                    .setUsesChronometer(true)
                    .setChronometerCountDown(o.optBoolean("countdown", false))
                    .setContentIntent(openApp(c))
                    .setDeleteIntent(PendingIntent.getBroadcast(c, 2,
                            new Intent(c, AlarmReceiver.class).setAction(ACT_REPOST),
                            PendingIntent.FLAG_UPDATE_CURRENT | IMM))
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setCategory(Notification.CATEGORY_STATUS);
            Notification n = b.build();
            n.flags |= Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
            nm.notify(STATUS_ID, n);
        } catch (Exception ignored) {
        }
    }

    static void fire(Context c, JSONObject it) {
        channels(c);
        if (it.has("status") && !it.isNull("status")) {
            try {
                saveStatus(c, it.getJSONObject("status").toString());
            } catch (Exception ignored) {
            }
        }
        String kind = it.optString("kind", "notify");
        if ("silent".equals(kind)) return;
        String title = it.optString("title");
        String body = it.optString("body");
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        int nid = Math.abs(it.optString("id", "x").hashCode() % 800) + 100;

        if ("ring".equals(kind)) {
            PendingIntent full = PendingIntent.getActivity(c, 3, new Intent(c, AlarmActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                            .putExtra("title", title).putExtra("body", body).putExtra("nid", nid),
                    PendingIntent.FLAG_UPDATE_CURRENT | IMM);
            PendingIntent dismiss = PendingIntent.getBroadcast(c, 4, new Intent(c, AlarmReceiver.class)
                            .setAction(ACT_DISMISS).putExtra("nid", nid),
                    PendingIntent.FLAG_UPDATE_CURRENT | IMM);
            Notification n = new Notification.Builder(c, CH_ALARM)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(THEME)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setFullScreenIntent(full, true)
                    .setContentIntent(full)
                    .setAutoCancel(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .addAction(new Notification.Action.Builder(null, "알람 끄기", dismiss).build())
                    .build();
            n.flags |= Notification.FLAG_INSISTENT;
            nm.notify(nid, n);
        } else {
            nm.notify(nid, new Notification.Builder(c, CH_REMIND)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(THEME)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setCategory(Notification.CATEGORY_REMINDER)
                    .setContentIntent(openApp(c))
                    .setAutoCancel(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .build());
        }
    }
}
