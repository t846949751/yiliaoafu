package com.theo.yiliaoafu;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 页面5：提醒（吃药/复查/体检），AlarmManager + Notification；权限不足时降级只存列表并提示。 */
public class ReminderPage implements MainActivity.Page {
    private static final String[] TYPES = {"吃药", "复查", "体检"};

    private final MainActivity act;
    private LinearLayout root;
    private LinearLayout listBox;
    private TextView permBanner;
    private int selectedType = 0;
    private LinearLayout typeRow;

    public ReminderPage(MainActivity act) {
        this.act = act;
    }

    @Override
    public View build() {
        Context c = act;
        root = D.vbox(c);
        root.setPadding(0, 0, 0, D.dp(c, 24));
        root.addView(D.title(c, "健康提醒"));

        permBanner = D.tv(c, "", 15, D.WARN, false);
        permBanner.setBackground(D.roundBg(0xFFFFF4E0, 10, D.WARN, 1));
        permBanner.setPadding(D.dp(c, 12), D.dp(c, 10), D.dp(c, 12), D.dp(c, 10));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(D.dp(c, 12), D.dp(c, 4), D.dp(c, 12), D.dp(c, 4));
        permBanner.setLayoutParams(blp);
        permBanner.setOnClickListener(v -> openNotificationSettings());
        root.addView(permBanner);

        LinearLayout addCard = D.card(c);
        addCard.addView(D.tv(c, "新增提醒", 18, D.TEXT, true));
        typeRow = D.hbox(c);
        typeRow.setPadding(0, D.dp(c, 4), 0, D.dp(c, 4));
        for (int i = 0; i < TYPES.length; i++) {
            final int idx = i;
            TextView chip = D.tv(c, TYPES[i], 16, D.PRIMARY_DARK, false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(D.dp(c, 4), D.dp(c, 10), D.dp(c, 4), D.dp(c, 10));
            chip.setOnClickListener(v -> { selectedType = idx; styleChips(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(D.dp(c, 3), 0, D.dp(c, 3), 0);
            typeRow.addView(chip, lp);
        }
        addCard.addView(typeRow);

        Button add = D.primaryBtn(c, "＋ 新增提醒");
        add.setLayoutParams(D.lpMatch(10, c));
        add.setOnClickListener(v -> showAddDialog());
        addCard.addView(add);
        root.addView(addCard);

        LinearLayout listCard = D.card(c);
        listCard.addView(D.tv(c, "提醒列表", 18, D.TEXT, true));
        listBox = D.vbox(c);
        listBox.setPadding(0, D.dp(c, 6), 0, 0);
        listCard.addView(listBox);
        root.addView(listCard);

        styleChips();
        return root;
    }

    private void styleChips() {
        for (int i = 0; i < typeRow.getChildCount(); i++) {
            TextView chip = (TextView) typeRow.getChildAt(i);
            boolean sel = i == selectedType;
            chip.setBackground(D.roundBg(sel ? D.PRIMARY : D.PRIMARY_LIGHT, 10, sel ? D.PRIMARY : D.LINE, 1));
            chip.setTextColor(sel ? 0xFFFFFFFF : D.PRIMARY_DARK);
            chip.setTypeface(sel ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
        }
    }

    private boolean canPostNotification() {
        return ReminderScheduler.canNotify(act);
    }

    private void openNotificationSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, act.getPackageName());
            act.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                i.setData(Uri.parse("package:" + act.getPackageName()));
                act.startActivity(i);
            } catch (Exception ignore) {}
        }
    }

    @Override
    public void refresh() {
        if (listBox == null) return;
        Context c = act;
        if (!ReminderScheduler.canNotify(c)) {
            permBanner.setText("未授予通知权限：提醒只会保存在列表里，到点不会弹出通知。点此去开启通知权限。");
            permBanner.setVisibility(View.VISIBLE);
        } else if (Build.VERSION.SDK_INT >= 31 && !ReminderScheduler.canScheduleExact(c)) {
            permBanner.setText("未授予精确闹钟权限：提醒可能延迟几分钟弹出。点此去开启权限。");
            permBanner.setVisibility(View.VISIBLE);
        } else {
            permBanner.setVisibility(View.GONE);
        }

        List<Reminder> list = DataStore.get(c).reminders();
        listBox.removeAllViews();
        if (list.isEmpty()) {
            listBox.addView(D.tv(c, "暂无提醒。可以新增吃药、复查、体检提醒。", 16, D.SUB, false));
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        long now = System.currentTimeMillis();
        for (Reminder r : list) {
            LinearLayout row = D.hbox(c);
            row.setPadding(0, D.dp(c, 8), 0, D.dp(c, 8));
            LinearLayout left = D.vbox(c);
            boolean past = r.time < now;
            String statusTag = past ? "（已过期）" : "（待提醒）";
            left.addView(D.tv(c, "【" + r.type + "】" + r.title + statusTag, 17, past ? D.SUB : D.TEXT, true));
            left.addView(D.tv(c, fmt.format(new Date(r.time)), 15, D.PRIMARY_DARK, true));
            if (!r.note.isEmpty()) left.addView(D.tv(c, r.note, 15, D.SUB, false));
            row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button del = D.dangerGhostBtn(c, "删除");
            del.setTextSize(14);
            del.setOnClickListener(v -> new AlertDialog.Builder(c)
                    .setTitle("删除提醒")
                    .setMessage("确定删除「" + r.title + "」吗？")
                    .setPositiveButton("删除", (d, w) -> {
                        ReminderScheduler.cancel(c, r);
                        DataStore.get(c).deleteReminder(r.id);
                        refresh();
                    })
                    .setNegativeButton("取消", null).show());
            row.addView(del);
            listBox.addView(row);
            View line = new View(c);
            line.setBackgroundColor(D.LINE);
            listBox.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, D.dp(c, 1)));
        }
    }

    private void showAddDialog() {
        Context c = act;
        LinearLayout box = D.vbox(c);
        box.setPadding(D.dp(c, 20), D.dp(c, 8), D.dp(c, 20), D.dp(c, 4));
        box.addView(D.label(c, "提醒标题"));
        EditText eTitle = D.edit(c, "如 吃降压药 / 复查血糖 / 年度体检");
        eTitle.setSingleLine(true);
        box.addView(eTitle);

        box.addView(D.label(c, "提醒时间"));
        final Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, 1);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        Button timeBtn = D.ghostBtn(c, fmt.format(cal.getTime()));
        box.addView(timeBtn);
        timeBtn.setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            new DatePickerDialog(c, (dp, y, mo, d) -> {
                cal.set(Calendar.YEAR, y);
                cal.set(Calendar.MONTH, mo);
                cal.set(Calendar.DAY_OF_MONTH, d);
                new TimePickerDialog(c, (tp, hh, mm) -> {
                    cal.set(Calendar.HOUR_OF_DAY, hh);
                    cal.set(Calendar.MINUTE, mm);
                    cal.set(Calendar.SECOND, 0);
                    timeBtn.setText(fmt.format(cal.getTime()));
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        box.addView(D.label(c, "备注（可选）"));
        EditText eNote = D.edit(c, "如 饭后半小时 / 市一医院内科");
        box.addView(eNote);

        AlertDialog.Builder b = new AlertDialog.Builder(c)
                .setTitle("新增提醒")
                .setView(box)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null);
        AlertDialog dlg = b.create();
        dlg.setOnShowListener(d -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = D.safe(eTitle.getText().toString());
            if (title.isEmpty()) { D.toast(c, "请填写提醒标题"); return; }
            long time = cal.getTimeInMillis();
            if (time <= System.currentTimeMillis()) { D.toast(c, "提醒时间需要晚于现在"); return; }
            Reminder r = new Reminder();
            r.id = DataStore.newId();
            r.title = title;
            r.type = TYPES[selectedType];
            r.time = time;
            r.note = D.safe(eNote.getText().toString());
            r.enabled = true;
            DataStore.get(c).addReminder(r);
            dlg.dismiss();
            boolean canNotify = canPostNotification();
            boolean scheduled = ReminderScheduler.schedule(c, r);
            if (!canNotify) {
                D.toast(c, "已保存到列表，但未授予通知权限，到点不会弹出通知");
            } else if (!scheduled) {
                D.toast(c, "已保存到列表，但无法设置系统闹钟（权限不足），到点可能不会通知");
            } else {
                D.toast(c, "已保存，将在 " + fmt.format(new Date(r.time)) + " 提醒你");
            }
            refresh();
        }));
        dlg.show();
    }
}
