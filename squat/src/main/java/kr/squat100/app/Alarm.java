package kr.squat100.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Alarm extends BroadcastReceiver {
    static final String FIRE = "kr.squat100.app.FIRE";
    static final String DEFAULT_MSG = "오늘의 스쿼트·팔굽혀펴기를 기록하세요";

    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("sq", Context.MODE_PRIVATE);
    }

    static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            return ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).canScheduleExactAlarms();
        } catch (Exception e) {
            return true;
        }
    }

    static boolean notifEnabled(Context c) {
        try {
            return ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).areNotificationsEnabled();
        } catch (Exception e) {
            return true;
        }
    }

    static PendingIntent firePi(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, Alarm.class).setAction(FIRE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static long next(Context c) {
        SharedPreferences s = p(c);
        Calendar k = Calendar.getInstance();
        k.set(Calendar.HOUR_OF_DAY, s.getInt("h", 21));
        k.set(Calendar.MINUTE, s.getInt("m", 0));
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= System.currentTimeMillis() + 1000) k.add(Calendar.DAY_OF_MONTH, 1);
        return k.getTimeInMillis();
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = firePi(c);
        am.cancel(pi);
        if (!p(c).getBoolean("on", true)) return;
        long at = next(c);
        try {
            if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static void notify(Context c, boolean test) {
        String msg = DEFAULT_MSG;
        try {
            JSONObject day = new JSONObject(p(c).getString("plan", "{}"))
                    .optJSONObject(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
            if (day != null) {
                if (day.optBoolean("done") && !test) return;   // already done today: stay quiet
                String m = day.optString("msg", "");
                if (m.length() > 0) msg = m;
            }
        } catch (Exception ignored) {
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("workout", "운동 알림", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 600, 300, 600});
            nm.createNotificationChannel(ch);
            b = new Notification.Builder(c, "workout");
        } else {
            b = new Notification.Builder(c);
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        PendingIntent open = PendingIntent.getActivity(c, 1,
                new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(R.drawable.ic_stat)
                .setColor(MainActivity.THEME)
                .setContentTitle(test ? "테스트 알림 · 운동할 시간입니다" : "운동할 시간입니다")
                .setContentText(msg)
                .setStyle(new Notification.BigTextStyle().bigText(msg))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(open);
        nm.notify(1, b.build());
    }

    @Override
    public void onReceive(Context c, Intent i) {
        if (FIRE.equals(i.getAction())) notify(c, false);
        schedule(c);
    }
}
