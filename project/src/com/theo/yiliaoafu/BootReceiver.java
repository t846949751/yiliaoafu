package com.theo.yiliaoafu;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

/** 开机后重新为未来的提醒设置闹钟。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        List<Reminder> list = DataStore.get(context).reminders();
        long now = System.currentTimeMillis();
        for (Reminder r : list) {
            if (r.enabled && r.time > now) ReminderScheduler.schedule(context, r);
        }
    }
}
