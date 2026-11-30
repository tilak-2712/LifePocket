package com.example.lifepocket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Looper;
import android.view.View;
import android.widget.CheckBox;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;
import androidx.work.testing.WorkManagerTestInitHelper;

import com.example.lifepocket.data.ItemStore;
import com.example.lifepocket.ui.MainActivity;
import com.example.lifepocket.util.Prefs;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Taps real views the way a user does, to catch "button does nothing" bugs. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w393dp-h852dp-xhdpi")
public class BehaviorTest {
    private Context ctx;
    private ItemStore store;

    @Before
    public void setUp() {
        ctx = ApplicationProvider.getApplicationContext();
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx);
        shadowOf((Application) ctx).grantPermissions("android.permission.POST_NOTIFICATIONS");
        Prefs.setOnboarded(ctx, true);
        store = ItemStore.get(ctx);
        store.clear();
        store.loadSamples();
    }

    private static void layout(MainActivity a) {
        shadowOf(Looper.getMainLooper()).idle();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(root.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(root.getHeight(), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, root.getWidth(), root.getHeight());
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static CheckBox firstCheckbox(MainActivity a) {
        RecyclerView rv = a.findViewById(R.id.list);
        for (int i = 0; i < rv.getChildCount(); i++) {
            CheckBox cb = rv.getChildAt(i).findViewById(R.id.check);
            if (cb != null) return cb;
        }
        return null;
    }

    private static void tap(MainActivity a, int rowId) {
        View row = a.findViewById(rowId);
        assertNotNull("row " + rowId, row);
        assertTrue("row clickable " + rowId, row.isClickable());
        row.performClick();
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static int adapterCount(MainActivity a) {
        RecyclerView rv = a.findViewById(R.id.list);
        return rv.getAdapter().getItemCount();
    }

    @Test
    public void tickingCheckboxCompletesAndRemovesFromToday() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        layout(a);
        int active = store.activeCount();
        int rowsBefore = adapterCount(a);
        CheckBox cb = firstCheckbox(a);
        assertNotNull(cb);
        cb.performClick();
        layout(a);
        assertEquals("store: one item completed", active - 1, store.activeCount());
        assertTrue("Today list shrank", adapterCount(a) < rowsBefore);
    }

    @Test
    public void settingsRowsRespondToTaps() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ((BottomNavigationView) a.findViewById(R.id.bottom_nav)).setSelectedItemId(R.id.nav_settings);
        layout(a);

        tap(a, R.id.s_clear);
        android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull("clear dialog shown", d);
        ((androidx.appcompat.app.AlertDialog) d).getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("all cleared", 0, store.all().size());

        tap(a, R.id.s_samples);
        assertEquals("samples loaded", 8, store.all().size());

        tap(a, R.id.s_test);
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        assertEquals("test reminder posted", 1, shadowOf(nm).getAllNotifications().size());

        tap(a, R.id.s_theme);
        androidx.appcompat.app.AlertDialog td = (androidx.appcompat.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull("theme dialog shown", td);
        td.getListView().performItemClick(null, 2, 2);   // "Dark"
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES, Prefs.getTheme(ctx));
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
