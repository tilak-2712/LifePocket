package com.example.lifepocket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.testing.WorkManagerTestInitHelper;

import com.example.lifepocket.data.ItemStore;
import com.example.lifepocket.model.ItemType;
import com.example.lifepocket.model.LifeItem;
import com.example.lifepocket.notifications.NotificationHelper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/** Proves the reminder pipeline: save -> WorkManager job -> notification with actions. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReminderTest {
    private Context ctx;
    private ItemStore store;

    @Before
    public void setUp() {
        ctx = ApplicationProvider.getApplicationContext();
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx);
        shadowOf((Application) ctx).grantPermissions("android.permission.POST_NOTIFICATIONS");
        store = ItemStore.get(ctx);
        store.clear();
    }

    private LifeItem reminderItem(long dueInMs) {
        LifeItem i = new LifeItem();
        i.title = "Pay hostel fee";
        i.itemType = ItemType.PAYMENT_DEADLINE;
        i.dueAtMillis = System.currentTimeMillis() + dueInMs;
        i.hasTime = true;
        i.isReminderEnabled = true;
        return store.save(i);
    }

    private WorkInfo.State state(long id) throws Exception {
        List<WorkInfo> infos = WorkManager.getInstance(ctx).getWorkInfosForUniqueWork("reminder_" + id).get();
        return infos.isEmpty() ? null : infos.get(0).getState();
    }

    @Test
    public void savingFutureReminderSchedulesWork() throws Exception {
        LifeItem i = reminderItem(3_600_000L);
        assertEquals(WorkInfo.State.ENQUEUED, state(i.id));
    }

    @Test
    public void completingOrDeletingCancelsWork() throws Exception {
        LifeItem a = reminderItem(3_600_000L);
        store.setCompleted(a.id, true);
        assertEquals(WorkInfo.State.CANCELLED, state(a.id));
        store.setCompleted(a.id, false);          // undo re-schedules
        assertEquals(WorkInfo.State.ENQUEUED, state(a.id));
        store.delete(a.id);
        assertEquals(WorkInfo.State.CANCELLED, state(a.id));
    }

    @Test
    public void pastOrDisabledRemindersAreNotScheduled() throws Exception {
        LifeItem past = reminderItem(-60_000L);
        assertTrue(state(past.id) == null || state(past.id) == WorkInfo.State.CANCELLED);
        LifeItem off = new LifeItem();
        off.title = "No reminder";
        off.dueAtMillis = System.currentTimeMillis() + 3_600_000L;
        off.hasTime = true;
        store.save(off);
        assertTrue(state(off.id) == null || state(off.id) == WorkInfo.State.CANCELLED);
    }

    @Test
    public void notificationHasOpenDoneAndSnooze() {
        LifeItem i = reminderItem(3_600_000L);
        assertTrue(NotificationHelper.show(ctx, i));
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        List<Notification> all = shadowOf(nm).getAllNotifications();
        assertEquals(1, all.size());
        Notification n = all.get(0);
        assertNotNull(n.contentIntent);
        assertEquals(2, n.actions.length);
        assertEquals("Done", n.actions[0].title.toString());
        assertEquals("Snooze 1h", n.actions[1].title.toString());
        assertTrue(shadowOf(n).getContentTitle().toString().contains("Pay hostel fee"));
        assertFalse(all.isEmpty());
    }
}
