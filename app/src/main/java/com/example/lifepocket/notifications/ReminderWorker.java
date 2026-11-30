package com.example.lifepocket.notifications;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.lifepocket.data.ItemStore;
import com.example.lifepocket.model.LifeItem;

public class ReminderWorker extends Worker {
    public static final String KEY_ID = "item_id";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        long id = getInputData().getLong(KEY_ID, 0);
        LifeItem item = ItemStore.get(getApplicationContext()).byId(id);
        // Skip if the item was deleted or completed after the reminder was scheduled.
        if (item != null && !item.isCompleted()) {
            NotificationHelper.show(getApplicationContext(), item);
        }
        return Result.success();
    }
}
