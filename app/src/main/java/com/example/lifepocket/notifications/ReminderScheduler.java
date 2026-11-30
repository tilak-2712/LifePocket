package com.example.lifepocket.notifications;

import android.content.Context;

import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.lifepocket.model.LifeItem;

import java.util.concurrent.TimeUnit;

/**
 * Schedules one local notification per item with WorkManager (unique work per item id).
 * WorkManager delivery is approximate (not exact-to-the-minute) and survives reboots.
 */
public final class ReminderScheduler {
    private static final String TAG = "reminder";

    private ReminderScheduler() {}

    private static String name(long id) {
        return "reminder_" + id;
    }

    /** Make the schedule match the item: enqueue if it needs a reminder, otherwise cancel. */
    public static void sync(Context c, LifeItem i) {
        try {
            long now = System.currentTimeMillis();
            if (i.isReminderEnabled && !i.isCompleted() && i.hasTime
                    && i.dueAtMillis != null && i.dueAtMillis > now) {
                enqueue(c, i.id, i.dueAtMillis - now);
            } else {
                cancel(c, i.id);
            }
        } catch (Exception ignored) {
            // Scheduling must never crash the UI.
        }
    }

    public static void snooze(Context c, long id, long delayMs) {
        try {
            enqueue(c, id, delayMs);
        } catch (Exception ignored) {
        }
    }

    public static void cancel(Context c, long id) {
        try {
            WorkManager.getInstance(c).cancelUniqueWork(name(id));
        } catch (Exception ignored) {
        }
    }

    public static void cancelAll(Context c) {
        try {
            WorkManager.getInstance(c).cancelAllWorkByTag(TAG);
        } catch (Exception ignored) {
        }
    }

    private static void enqueue(Context c, long id, long delayMs) {
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(Math.max(0, delayMs), TimeUnit.MILLISECONDS)
                .setInputData(new Data.Builder().putLong(ReminderWorker.KEY_ID, id).build())
                .addTag(TAG)
                .build();
        WorkManager.getInstance(c).enqueueUniqueWork(name(id),
                androidx.work.ExistingWorkPolicy.REPLACE, req);
    }
}
