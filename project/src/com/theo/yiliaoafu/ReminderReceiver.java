package com.theo.yiliaoafu;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 到点弹出提醒通知。 */
public class ReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "yiliaoafu_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        String type = intent.getStringExtra("type");
        String note = intent.getStringExtra("note");
        if (title == null || title.isEmpty()) title = "健康提醒";
        String body = (type == null || type.isEmpty() ? "" : "【" + type + "】") + title
                + (note == null || note.isEmpty() ? "" : "：" + note);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "健康提醒", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("吃药、复查、体检等到点提醒");
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("tab", 4);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) piFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content = PendingIntent.getActivity(context, 1, open, piFlags);

        android.app.Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new android.app.Notification.Builder(context, CHANNEL_ID);
        } else {
            b = new android.app.Notification.Builder(context);
        }
        b.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("医疗阿福 · " + (type == null || type.isEmpty() ? "健康提醒" : type))
                .setContentText(body)
                .setStyle(new android.app.Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(content);
        try {
            nm.notify(title.hashCode(), b.build());
        } catch (SecurityException ignore) {
            // 没有通知权限，静默失败
        }
    }
}
