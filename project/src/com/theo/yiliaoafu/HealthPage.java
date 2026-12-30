package com.theo.yiliaoafu;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 页面4：健康数据（血压/血糖/体重/心率），按成员分开，带自绘折线趋势。 */
public class HealthPage implements MainActivity.Page {
    private static final String[] KINDS = {"血压", "血糖", "体重", "心率"};
    private static final String[] UNITS = {"mmHg", "mmol/L", "kg", "次/分"};

    private final MainActivity act;
    private LinearLayout root;
    private LinearLayout listBox;
    private LinearLayout chartBox;
    private TextView summary;
    private int selectedKind = 0;
    private LinearLayout chipRow;

    public HealthPage(MainActivity act) {
        this.act = act;
    }

    @Override
    public View build() {
        Context c = act;
        root = D.vbox(c);
        root.setPadding(0, 0, 0, D.dp(c, 24));
        root.addView(D.title(c, "健康数据"));

        // 类型切换
        LinearLayout typeCard = D.card(c);
        typeCard.addView(D.tv(c, "选择数据类型", 16, D.SUB, true));
        chipRow = D.hbox(c);
        chipRow.setPadding(0, D.dp(c, 6), 0, 0);
        for (int i = 0; i < KINDS.length; i++) {
            final int idx = i;
            TextView chip = D.tv(c, KINDS[i], 16, D.PRIMARY_DARK, false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(D.dp(c, 4), D.dp(c, 10), D.dp(c, 4), D.dp(c, 10));
            chip.setOnClickListener(v -> { selectedKind = idx; styleChips(); refresh(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(D.dp(c, 2), 0, D.dp(c, 2), 0);
            chipRow.addView(chip, lp);
        }
        typeCard.addView(chipRow);

        Button add = D.primaryBtn(c, "＋ 新增一条记录");
        add.setLayoutParams(D.lpMatch(10, c));
        add.setOnClickListener(v -> showAddDialog());
        typeCard.addView(add);
        root.addView(typeCard);

        // 趋势图
        LinearLayout chartCard = D.card(c);
        chartCard.addView(D.tv(c, "趋势（自左向右，越新越靠右）", 16, D.SUB, true));
        chartBox = D.vbox(c);
        chartBox.setTag("chart");
        chartCard.addView(chartBox);
        summary = D.tv(c, "", 14, D.SUB, false);
        chartCard.addView(summary);
        root.addView(chartCard);

        // 记录列表
        LinearLayout listCard = D.card(c);
        listCard.addView(D.tv(c, "历史记录", 18, D.TEXT, true));
        listBox = D.vbox(c);
        listBox.setPadding(0, D.dp(c, 6), 0, 0);
        listCard.addView(listBox);
        root.addView(listCard);

        styleChips();
        return root;
    }

    private void styleChips() {
        for (int i = 0; i < chipRow.getChildCount(); i++) {
            TextView chip = (TextView) chipRow.getChildAt(i);
            boolean sel = i == selectedKind;
            chip.setBackground(D.roundBg(sel ? D.PRIMARY : D.PRIMARY_LIGHT, 10, sel ? D.PRIMARY : D.LINE, 1));
            chip.setTextColor(sel ? 0xFFFFFFFF : D.PRIMARY_DARK);
            chip.setTypeface(sel ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
        }
    }

    @Override
    public void refresh() {
        if (listBox == null) return;
        Context c = act;
        DataStore ds = DataStore.get(c);
        Member m = ds.currentMember();
        String kind = KINDS[selectedKind];
        String unit = UNITS[selectedKind];
        List<HealthRecord> recs = ds.healthFor(m.id, kind); // 时间倒序

        // 趋势图：按时间正序取最近 12 条
        List<HealthRecord> asc = new ArrayList<>(recs);
        asc.sort((a, b) -> Long.compare(a.time, b.time));
        int from = Math.max(0, asc.size() - 12);
        List<Float> vals = new ArrayList<>();
        for (int i = from; i < asc.size(); i++) vals.add((float) asc.get(i).value);

        chartBox.removeAllViews();
        LineChartView chart = new LineChartView(c);
        chart.setValues(vals);
        chartBox.addView(chart, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, D.dp(c, 150)));

        if (asc.isEmpty()) {
            summary.setText(m.name + " 暂无" + kind + "数据。");
        } else {
            HealthRecord first = asc.get(from), last = asc.get(asc.size() - 1);
            String trend;
            if (asc.size() < 2) trend = "仅有 1 条记录，暂无法判断趋势";
            else if (last.value > first.value) trend = "整体呈上升趋势";
            else if (last.value < first.value) trend = "整体呈下降趋势";
            else trend = "整体基本平稳";
            summary.setText(formatShort(m.name + " · " + kind, first) + " → " + formatShort("最近", last) + "，" + trend + "。");
        }
        summary.setPadding(0, D.dp(c, 6), 0, 0);

        listBox.removeAllViews();
        if (recs.isEmpty()) {
            listBox.addView(D.tv(c, "暂无记录，点上方「新增一条记录」开始记录。", 16, D.SUB, false));
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        for (HealthRecord r : recs) {
            LinearLayout row = D.hbox(c);
            row.setPadding(0, D.dp(c, 8), 0, D.dp(c, 8));
            LinearLayout left = D.vbox(c);
            String val = kind.equals("血压")
                    ? String.format(Locale.CHINA, "收缩压 %.0f / 舒张压 %.0f %s", r.value, r.value2, unit)
                    : String.format(Locale.CHINA, "%.1f %s", r.value, unit);
            left.addView(D.tv(c, val, 18, D.TEXT, true));
            String line2 = fmt.format(new Date(r.time)) + (r.note.isEmpty() ? "" : " · " + r.note);
            left.addView(D.tv(c, line2, 14, D.SUB, false));
            String eval = evaluate(selectedKind, r);
            if (!eval.isEmpty()) left.addView(D.tv(c, eval, 14, eval.startsWith("⚠") ? D.DANGER : D.PRIMARY, true));
            row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button del = D.dangerGhostBtn(c, "删除");
            del.setTextSize(14);
            del.setOnClickListener(v -> new AlertDialog.Builder(c)
                    .setTitle("删除记录")
                    .setMessage("确定删除这条" + kind + "记录吗？")
                    .setPositiveButton("删除", (d, w) -> { ds.deleteHealth(r.id); refresh(); })
                    .setNegativeButton("取消", null).show());
            row.addView(del);
            listBox.addView(row);
            View line = new View(c);
            line.setBackgroundColor(D.LINE);
            listBox.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, D.dp(c, 1)));
        }
    }

    private String formatShort(String prefix, HealthRecord r) {
        if (selectedKind == 0) return prefix + " " + String.format(Locale.CHINA, "%.0f/%.0f", r.value, r.value2);
        return prefix + " " + String.format(Locale.CHINA, "%.1f", r.value);
    }

    private String evaluate(int kind, HealthRecord r) {
        switch (kind) {
            case 0: // 血压
                if (r.value >= 180 || r.value2 >= 120) return "⚠ 血压很高，如伴头痛胸闷请尽快就医";
                if (r.value >= 140 || r.value2 >= 90) return "偏高（≥140/90）";
                if (r.value < 90 || r.value2 < 60) return "偏低（<90/60）";
                return "在正常范围内";
            case 1: // 血糖 mmol/L
                if (r.value >= 11.1) return "⚠ 明显偏高，建议就医复查";
                if (r.value >= 6.1) return "偏高（空腹≥6.1）";
                if (r.value < 3.9) return "⚠ 偏低，注意低血糖";
                return "正常范围";
            case 2: // 体重
                return "";
            case 3: // 心率
                if (r.value > 100) return "偏快（>100）";
                if (r.value < 60) return "偏慢（<60）";
                return "正常范围（60-100）";
            default:
                return "";
        }
    }

    private void showAddDialog() {
        Context c = act;
        String kind = KINDS[selectedKind];
        String unit = UNITS[selectedKind];
        LinearLayout box = D.vbox(c);
        box.setPadding(D.dp(c, 20), D.dp(c, 8), D.dp(c, 20), D.dp(c, 4));

        EditText e1, e2 = null;
        if (selectedKind == 0) {
            box.addView(D.label(c, "收缩压（高压）mmHg"));
            e1 = D.numEdit(c, "如 120");
            box.addView(e1);
            box.addView(D.label(c, "舒张压（低压）mmHg"));
            e2 = D.numEdit(c, "如 80");
            box.addView(e2);
        } else {
            box.addView(D.label(c, kind + "（" + unit + "）"));
            e1 = D.numEdit(c, "数值");
            box.addView(e1);
        }

        // 时间：默认现在，可点按钮改
        final Calendar cal = Calendar.getInstance();
        box.addView(D.label(c, "测量时间"));
        Button timeBtn = D.ghostBtn(c, "现在  " + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(cal.getTime()));
        box.addView(timeBtn);
        final EditText[] holder = {null};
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
                    timeBtn.setText(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(cal.getTime()));
                }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
            }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
        });

        box.addView(D.label(c, "备注（可选）"));
        EditText note = D.edit(c, "如 晨起空腹 / 饭后2小时 / 服药后");
        box.addView(note);

        AlertDialog.Builder b = new AlertDialog.Builder(c)
                .setTitle("新增" + kind + "记录（" + DataStore.get(c).currentMember().name + "）")
                .setView(box)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null);
        AlertDialog dlg = b.create();
        final EditText fe1 = e1, fe2 = e2;
        dlg.setOnShowListener(d -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double v1, v2 = 0;
            try {
                v1 = Double.parseDouble(D.safe(fe1.getText().toString()));
            } catch (Exception e) {
                D.toast(c, "请输入有效数值");
                return;
            }
            if (selectedKind == 0) {
                try {
                    v2 = Double.parseDouble(D.safe(fe2.getText().toString()));
                } catch (Exception e) {
                    D.toast(c, "请输入有效舒张压");
                    return;
                }
                if (v1 < 50 || v1 > 300 || v2 < 30 || v2 > 200) { D.toast(c, "血压数值超出合理范围"); return; }
                if (v2 >= v1) { D.toast(c, "舒张压应低于收缩压"); return; }
            } else if (selectedKind == 1) {
                if (v1 <= 0 || v1 > 40) { D.toast(c, "血糖数值超出合理范围"); return; }
            } else if (selectedKind == 2) {
                if (v1 <= 2 || v1 > 400) { D.toast(c, "体重数值超出合理范围"); return; }
            } else {
                if (v1 <= 20 || v1 > 260) { D.toast(c, "心率数值超出合理范围"); return; }
            }
            HealthRecord r = new HealthRecord();
            r.id = DataStore.newId();
            r.memberId = DataStore.get(c).currentMemberId();
            r.kind = kind;
            r.value = v1;
            r.value2 = v2;
            r.time = cal.getTimeInMillis();
            r.note = D.safe(note.getText().toString());
            DataStore.get(c).addHealth(r);
            dlg.dismiss();
            refresh();
            D.toast(c, "已保存");
        }));
        dlg.show();
    }
}
