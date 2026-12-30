package com.theo.yiliaoafu;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 页面6：就医服务（挂号平台外链 + 云陪诊准备清单）。 */
public class CarePage implements MainActivity.Page {
    private static final String[][] HOSPITALS = {
            {"全国挂号平台（微医 guahao.com）", "https://www.guahao.com/", "全国三甲医院预约挂号"},
            {"广西 12320 预约挂号", "https://www.gx12320.com/", "广西壮族自治区预约诊疗平台"},
            {"南宁市第一人民医院", "https://www.nn1yy.com/", "官网，可查门诊安排"},
            {"广西医科大学第一附属医院", "https://www.gxmuyfy.cn/", "官网，可查门诊与预约"},
    };

    private final MainActivity act;
    private LinearLayout root;
    private LinearLayout listBox;
    private EditText input;

    public CarePage(MainActivity act) {
        this.act = act;
    }

    @Override
    public View build() {
        Context c = act;
        root = D.vbox(c);
        root.setPadding(0, 0, 0, D.dp(c, 24));
        root.addView(D.title(c, "就医服务"));

        // 挂号入口
        LinearLayout regCard = D.card(c);
        regCard.addView(D.tv(c, "🏥 预约挂号（打开浏览器）", 18, D.TEXT, true));
        regCard.addView(D.tv(c, "点击后跳转到浏览器打开对应平台的挂号页面，挂号与付费均在官方平台完成。", 14, D.SUB, false));
        for (int i = 0; i < HOSPITALS.length; i++) {
            final String[] h = HOSPITALS[i];
            LinearLayout row = D.vbox(c);
            row.setPadding(0, D.dp(c, 8), 0, 0);
            Button b = i < 2 ? D.primaryBtn(c, "打开 " + h[0]) : D.blueBtn(c, "打开 " + h[0]);
            b.setOnClickListener(v -> openUrl(h[1]));
            row.addView(b);
            TextView sub = D.tv(c, h[2] + " · " + h[1], 13, D.SUB, false);
            sub.setPadding(D.dp(c, 4), D.dp(c, 4), 0, 0);
            row.addView(sub);
            regCard.addView(row);
        }
        root.addView(regCard);

        // 云陪诊清单
        LinearLayout listCard = D.card(c);
        listCard.addView(D.tv(c, "📋 云陪诊清单（就诊前准备）", 18, D.TEXT, true));
        listCard.addView(D.tv(c, "勾选已准备好的事项，可自行添加或删除。", 14, D.SUB, false));

        LinearLayout addRow = D.hbox(c);
        addRow.setPadding(0, D.dp(c, 8), 0, 0);
        input = D.edit(c, "添加准备事项…");
        input.setSingleLine(true);
        addRow.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addRow.addView(D.spacer(c, 1));
        Button add = D.primaryBtn(c, "添加");
        add.setOnClickListener(v -> {
            String s = D.safe(input.getText().toString());
            if (s.isEmpty()) { D.toast(act, "请输入事项内容"); return; }
            List<ChecklistItem> list = DataStore.get(act).checklist();
            ChecklistItem it = new ChecklistItem();
            it.id = DataStore.newId();
            it.text = s;
            it.done = false;
            list.add(it);
            DataStore.get(act).saveChecklist(list);
            input.setText("");
            refresh();
        });
        addRow.addView(add);
        listCard.addView(addRow);

        listBox = D.vbox(c);
        listBox.setPadding(0, D.dp(c, 8), 0, 0);
        listCard.addView(listBox);
        root.addView(listCard);
        return root;
    }

    private void openUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            act.startActivity(i);
        } catch (Exception e) {
            D.toast(act, "无法打开浏览器，请手动访问：" + url);
        }
    }

    @Override
    public void refresh() {
        if (listBox == null) return;
        Context c = act;
        DataStore ds = DataStore.get(c);
        List<ChecklistItem> list = ds.checklist();
        listBox.removeAllViews();
        if (list.isEmpty()) {
            listBox.addView(D.tv(c, "清单为空，可在上方添加。", 16, D.SUB, false));
            return;
        }
        for (final ChecklistItem it : list) {
            LinearLayout row = D.hbox(c);
            row.setPadding(0, D.dp(c, 4), 0, D.dp(c, 4));
            CheckBox cb = new CheckBox(c);
            cb.setChecked(it.done);
            cb.setTextSize(17);
            cb.setTextColor(it.done ? D.SUB : D.TEXT);
            cb.setText(it.text);
            cb.setPadding(D.dp(c, 4), D.dp(c, 6), D.dp(c, 4), D.dp(c, 6));
            if (it.done) cb.setPaintFlags(cb.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            cb.setOnCheckedChangeListener((bv, checked) -> {
                it.done = checked;
                List<ChecklistItem> cur = ds.checklist();
                for (ChecklistItem x : cur) if (x.id.equals(it.id)) x.done = checked;
                ds.saveChecklist(cur);
                refresh();
            });
            row.addView(cb, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button del = D.dangerGhostBtn(c, "删除");
            del.setTextSize(14);
            del.setOnClickListener(v -> {
                List<ChecklistItem> cur = ds.checklist();
                for (int i = cur.size() - 1; i >= 0; i--) if (cur.get(i).id.equals(it.id)) cur.remove(i);
                ds.saveChecklist(cur);
                refresh();
            });
            row.addView(del);
            listBox.addView(row);
        }
    }
}
