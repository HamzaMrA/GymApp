package com.hamza.gymapp.rest;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Dinlenme sayacının sistem olayları: hedef süre alarmı ve bildirimdeki "Durdur" butonu.
 * Sadece uygulamanın kendi açık Intent'leriyle tetiklenir (manifest'te exported = false).
 */
public class RestAlarmReceiver extends BroadcastReceiver {

    static final String ACTION_TARGET = "com.hamza.gymapp.rest.TARGET";
    static final String ACTION_STOP = "com.hamza.gymapp.rest.STOP";
    /** Alarmın hangi sayaca ait olduğu (eski bir alarm yeni sayacı uyarmasın) */
    static final String EXTRA_STARTED_AT = "started_at";

    @Override
    public void onReceive(Context context, Intent intent) {
        RestTimerManager manager = RestTimerManager.get(context);
        if (ACTION_TARGET.equals(intent.getAction())) {
            manager.onTargetReached(intent.getLongExtra(EXTRA_STARTED_AT, -1));
        } else if (ACTION_STOP.equals(intent.getAction())) {
            manager.stop();
        }
    }
}
