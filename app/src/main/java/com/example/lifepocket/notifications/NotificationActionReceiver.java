package com.example.lifepocket.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;

import com.example.lifepocket.data.ItemStore;

/** Handles the "Done" and "Snooze 1h" buttons on a reminder notification. */
public class NotificationActionReceiver extends BroadcastReceiver {
    public static final String ACTION_DONE = "com.example.lifepocket.action.DONE";
    public static final String ACTION_SNOOZE = "com.example.lifepocket.action.SNOOZE";
    public static final String EXTRA_ID = "item_id";
    public static final long SNOOZE_MS = 60 * 60 * 1000L;

    @Override
    public void onReceive(Context c, Intent intent) {
        long id = intent.getLongExtra(EXTRA_ID, 0);
        if (id == 0 || intent.getAction() == null) return;
        NotificationManagerCompat.from(c).cancel((int) id);
        if (ACTION_DONE.equals(intent.getAction())) {
            ItemStore.get(c).setCompleted(id, true);
        } else if (ACTION_SNOOZE.equals(intent.getAction())) {
            ReminderScheduler.snooze(c, id, SNOOZE_MS);
        }
    }
}
