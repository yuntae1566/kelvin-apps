package com.kelvin.fasting;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Fasting.ACT_REPOST.equals(a)) {
            Fasting.postStatus(c);
        } else if (Fasting.ACT_DISMISS.equals(a)) {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(i.getIntExtra("nid", 0));
        } else {
            String item = i.getStringExtra("item");
            if (item == null) return;
            try {
                Fasting.fire(c, new JSONObject(item));
            } catch (Exception ignored) {
            }
        }
    }
}
