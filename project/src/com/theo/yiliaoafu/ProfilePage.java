package com.theo.yiliaoafu;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 页面1：家庭健康档案。 */
public class ProfilePage implements MainActivity.Page {
    private final MainActivity act;
    private LinearLayout root;

    public ProfilePage(MainActivity act) {
        this.act = act;
    }

    @Override
    public View build() {
        Context c = act;
        root = D.vbox(c);
        root.setPadding(0, 0, 0, D.dp(c, 24));

        LinearLayout head = D.hbox(c);
        head.setPadding(D.dp(c, 16), D.dp(c, 12), D.dp(c, 12), 0);
        head.addView(D.tv(c, "家庭健康档案", 20, D.TEXT, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button add = D.primaryBtn(c, "＋ 新增成员");
        add.setOnClickListener(v -> editMember(null));
        head.addView(add);
        root.addView(head);

        TextView tip = D.tv(c, "点成员卡片切换当前成员；所有解读、咨询、数据按成员分开保存。", 15, D.SUB, false);
        tip.setPadding(D.dp(c, 16), D.dp(c, 6), D.dp(c, 16), D.dp(c, 4));
        root.addView(tip);

        LinearLayout list = D.vbox(c);
        list.setTag("list");
        root.addView(list);
        return root;
    }

    @Override
    public void refresh() {
        if (root == null) return;
        LinearLayout list = root.findViewWithTag("list");
        list.removeAllViews();
        DataStore ds = DataStore.get(act);
        List<Member> members = ds.members();
        String cur = ds.currentMemberId();
        for (Member m : members) {
            list.addView(memberCard(m, m.id.equals(cur)));
        }
    }

    private View memberCard(Member m, boolean current) {
        Context c = act;
        LinearLayout card = D.card(c);
        if (current) card.setBackground(D.roundBg(D.PRIMARY_LIGHT, 14, D.PRIMARY, 2));

        LinearLayout top = D.hbox(c);
        TextView name = D.tv(c, m.displayName(), 20, D.TEXT, true);
        top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (current) {
            TextView badge = D.tv(c, "当前", 14, 0xFFFFFFFF, true);
            badge.setBackground(D.roundBg(D.PRIMARY, 8, D.PRIMARY, 0));
            badge.setPadding(D.dp(c, 8), D.dp(c, 3), D.dp(c, 8), D.dp(c, 3));
            top.addView(badge);
        }
        card.addView(top);

        card.addView(field(c, "出生年", m.birthYear));
        card.addView(field(c, "血型", m.bloodType));
        card.addView(field(c, "过敏史", m.allergy));
        card.addView(field(c, "慢性病", m.chronic));
        card.addView(field(c, "长期用药", m.meds));
        card.addView(field(c, "备注", m.note));

        LinearLayout btns = D.hbox(c);
        btns.setPadding(0, D.dp(c, 8), 0, 0);
        if (!current) {
            Button sw = D.ghostBtn(c, "设为当前");
            sw.setOnClickListener(v -> {
                DataStore.get(act).setCurrentMember(m.id);
                act.onMemberChanged();
            });
            btns.addView(sw);
            btns.addView(D.spacer(c, 1));
        }
        Button ed = D.blueBtn(c, "编辑");
        ed.setOnClickListener(v -> editMember(m));
        btns.addView(ed);
        btns.addView(D.spacer(c, 1));
        Button del = D.dangerGhostBtn(c, "删除");
        del.setOnClickListener(v -> confirmDelete(m));
        btns.addView(del);
        card.addView(btns);
        return card;
    }

    private View field(Context c, String label, String value) {
        LinearLayout row = D.hbox(c);
        row.setPadding(0, D.dp(c, 3), 0, D.dp(c, 3));
        TextView l = D.tv(c, label + "：", 17, D.SUB, true);
        l.setWidth(D.dp(c, 84));
        row.addView(l);
        TextView v = D.tv(c, D.empty(value) ? "—" : value, 17, D.TEXT, false);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private void confirmDelete(Member m) {
        List<Member> all = DataStore.get(act).members();
        if (all.size() <= 1) {
            D.toast(act, "至少保留一位成员");
            return;
        }
        new AlertDialog.Builder(act)
                .setTitle("删除成员")
                .setMessage("确定删除「" + m.displayName() + "」吗？\n该成员的解读记录、咨询记录和健康数据将一并删除，不可恢复。")
                .setPositiveButton("删除", (d, w) -> {
                    DataStore.get(act).deleteMember(m.id);
                    D.toast(act, "已删除");
                    act.onMemberChanged();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void editMember(Member existing) {
        Context c = act;
        boolean isNew = existing == null;
        Member m = isNew ? new Member() : existing;

        LinearLayout box = D.vbox(c);
        box.setPadding(D.dp(c, 20), D.dp(c, 8), D.dp(c, 20), D.dp(c, 4));

        EditText eName = D.edit(c, "姓名（必填）");
        eName.setSingleLine(true);
        eName.setText(m.name);
        EditText eRel = D.edit(c, "关系，如：本人 / 父亲 / 母亲 / 子女");
        eRel.setSingleLine(true);
        eRel.setText(m.relation);
        EditText eYear = D.numEdit(c, "出生年份，如 1962");
        eYear.setText(m.birthYear);
        EditText eBlood = D.edit(c, "血型，如 A / B / O / AB");
        eBlood.setSingleLine(true);
        eBlood.setText(m.bloodType);
        EditText eAllergy = D.edit(c, "过敏史（药物/食物），没有可填「无」");
        eAllergy.setText(m.allergy);
        EditText eChronic = D.edit(c, "慢性病，如 高血压、糖尿病");
        eChronic.setText(m.chronic);
        EditText eMeds = D.edit(c, "长期用药，如 氨氯地平 5mg 每日一次");
        eMeds.setText(m.meds);
        EditText eNote = D.edit(c, "备注");
        eNote.setText(m.note);

        box.addView(D.label(c, "姓名"));
        box.addView(eName);
        box.addView(D.label(c, "关系"));
        box.addView(eRel);
        box.addView(D.label(c, "出生年"));
        box.addView(eYear);
        box.addView(D.label(c, "血型"));
        box.addView(eBlood);
        box.addView(D.label(c, "过敏史"));
        box.addView(eAllergy);
        box.addView(D.label(c, "慢性病"));
        box.addView(eChronic);
        box.addView(D.label(c, "长期用药"));
        box.addView(eMeds);
        box.addView(D.label(c, "备注"));
        box.addView(eNote);

        android.widget.ScrollView sv = new android.widget.ScrollView(c);
        sv.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(c)
                .setTitle(isNew ? "新增成员" : "编辑成员")
                .setView(sv)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null);
        if (!isNew) {
            // 同按钮布局，简化：保留保存与取消即可
        }
        AlertDialog dlg = b.create();
        dlg.setOnShowListener(d -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nm = D.safe(eName.getText().toString());
            if (nm.isEmpty()) {
                D.toast(c, "请填写姓名");
                return;
            }
            m.name = nm;
            m.relation = D.safe(eRel.getText().toString());
            m.birthYear = D.safe(eYear.getText().toString());
            m.bloodType = D.safe(eBlood.getText().toString());
            m.allergy = D.safe(eAllergy.getText().toString());
            m.chronic = D.safe(eChronic.getText().toString());
            m.meds = D.safe(eMeds.getText().toString());
            m.note = D.safe(eNote.getText().toString());
            DataStore ds = DataStore.get(c);
            if (isNew) {
                ds.addMember(m);
                D.toast(c, "已新增成员");
            } else {
                ds.updateMember(m);
                D.toast(c, "已保存");
            }
            dlg.dismiss();
            act.onMemberChanged();
        }));
        dlg.show();
    }
}
