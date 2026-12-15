package com.kelvin.fasting;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Full-screen ringing screen shown at the target time (auto-stops after 3 minutes). */
public class AlarmActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaPlayer mp;
    private Vibrator vib;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);

        Intent in = getIntent();
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(in.getIntExtra("nid", 0));
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Fasting.THEME);
        root.setPadding((int) (28 * d), 0, (int) (28 * d), 0);

        TextView t = new TextView(this);
        t.setText(in.getStringExtra("title"));
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(30);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        root.addView(t);

        TextView s = new TextView(this);
        s.setText(in.getStringExtra("body"));
        s.setTextColor(0xDDFFFFFF);
        s.setTextSize(17);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, (int) (14 * d), 0, (int) (44 * d));
        root.addView(s);

        root.addView(btn("알람 끄기", 0xFFFFFFFF, Fasting.THEME, d, v -> finish()));
        root.addView(new View(this), new LinearLayout.LayoutParams(1, (int) (12 * d)));
        root.addView(btn("앱 열기", 0x33FFFFFF, 0xFFFFFFFF, d, v -> {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        }));
        setContentView(root);
        start();
        h.postDelayed(this::stop, 180000);
    }

    private Button btn(String text, int bg, int fg, float d, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(16 * d);
        b.setBackground(g);
        b.setOnClickListener(l);
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, (int) (60 * d)));
        return b;
    }

    private void start() {
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            mp.setDataSource(this, Fasting.alarmUri());
            mp.setLooping(true);
            mp.prepare();
            mp.start();
        } catch (Exception e) {
            mp = null;
        }
        try {
            vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vib != null) vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 500}, 0));
        } catch (Exception ignored) {
        }
    }

    private void stop() {
        try {
            if (mp != null) {
                mp.stop();
                mp.release();
            }
        } catch (Exception ignored) {
        }
        mp = null;
        try {
            if (vib != null) vib.cancel();
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        stop();
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
