package com.theo.yiliaoafu;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

/** 使用 AlarmManager 为提醒设置到点通知；无权限时返回 false 由界面降级提示。 */
public final class ReminderScheduler {
    private ReminderScheduler() {}

    public static boolean canScheduleExact(Context c) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        }
        return true;
    }

    public static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT >= 33) {
            return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private static PendingIntent pi(Context c, Reminder r) {
        Intent i = new Intent(c, ReminderReceiver.class);
        i.setAction("com.theo.yiliaoafu.REMINDER");
        i.putExtra("id", r.id);
        i.putExtra("title", r.title);
        i.putExtra("type", r.type);
        i.putExtra("note", r.note);
        i.putExtra("time", r.time);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, r.id.hashCode(), i, flags);
    }

    /** 返回 true 表示已设系统闹钟；false 表示权限不足，仅保存列表。 */
    public static boolean schedule(Context c, Reminder r) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;
        PendingIntent p = pi(c, r);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                // 不能精确闹钟：退化为非精确（仍会到点附近提醒）
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.time, p);
                return true;
            }
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.time, p);
            return true;
        } catch (SecurityException e) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, r.time, p);
                return true;
            } catch (Exception e2) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static void cancel(Context c, Reminder r) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pi(c, r));
    }
}
