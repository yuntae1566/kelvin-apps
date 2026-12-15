package com.kelvin.fasting;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Fasting.channels(c);
        Fasting.reschedule(c, true);
        Fasting.postStatus(c);
    }
}
