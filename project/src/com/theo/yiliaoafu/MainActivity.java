package com.theo.yiliaoafu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 单 Activity 多页面：底部 6 个标签切换，顶部显示当前成员。 */
public class MainActivity extends Activity {
    public interface Page {
        View build();
        void refresh();
    }

    public static final String[] TAB_NAMES = {"档案", "解读", "咨询", "数据", "提醒", "就医"};
    private static final String[] TAB_ICONS = {"👤", "📷", "💬", "📈", "⏰", "🏥"};

    private FrameLayout content;
    private LinearLayout memberBar;
    private LinearLayout navBar;
    private final Page[] pages = new Page[6];
    private View[] tabViews = new View[6];
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(D.PRIMARY_DARK);
        getWindow().setNavigationBarColor(D.PRIMARY_LIGHT);
        DataStore.get(this).members(); // 首次启动预置「我」

        LinearLayout root = D.vbox(this);
        root.setBackgroundColor(D.BG);

        // 顶部标题栏
        LinearLayout header = D.hbox(this);
        header.setBackgroundColor(D.PRIMARY);
        header.setPadding(D.dp(this, 16), D.dp(this, 12), D.dp(this, 12), D.dp(this, 12));
        TextView title = D.tv(this, "医疗阿福", 22, 0xFFFFFFFF, true);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button keyBtn = D.button(this, "⚙ Key", 0x33FFFFFF, 0xFFFFFFFF);
        keyBtn.setTextSize(15);
        keyBtn.setPadding(D.dp(this, 12), D.dp(this, 6), D.dp(this, 12), D.dp(this, 6));
        keyBtn.setMinHeight(0);
        keyBtn.setOnClickListener(v -> showApiKeyDialog(false));
        header.addView(keyBtn);
        root.addView(header);

        // 当前成员条
        memberBar = D.hbox(this);
        memberBar.setBackgroundColor(D.PRIMARY_LIGHT);
        memberBar.setPadding(D.dp(this, 14), D.dp(this, 8), D.dp(this, 14), D.dp(this, 8));
        memberBar.setOnClickListener(v -> showMemberSwitcher());
        root.addView(memberBar);

        // 内容区
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 底部导航
        navBar = D.hbox(this);
        navBar.setBackgroundColor(0xFFFFFFFF);
        navBar.setPadding(0, D.dp(this, 4), 0, D.dp(this, 4));
        navBar.setBackground(D.roundBg(0xFFFFFFFF, 0, D.LINE, 1));
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            LinearLayout item = D.vbox(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, D.dp(this, 4), 0, D.dp(this, 4));
            TextView icon = D.tv(this, TAB_ICONS[i], 20, D.SUB, false);
            icon.setGravity(Gravity.CENTER);
            TextView name = D.tv(this, TAB_NAMES[i], 13, D.SUB, false);
            name.setGravity(Gravity.CENTER);
            item.addView(icon);
            item.addView(name);
            item.setOnClickListener(v -> switchTab(idx));
            tabViews[i] = item;
            navBar.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        root.addView(navBar);

        setContentView(root);

        pages[0] = new ProfilePage(this);
        pages[1] = new InterpretPage(this);
        pages[2] = new ChatPage(this);
        pages[3] = new HealthPage(this);
        pages[4] = new ReminderPage(this);
        pages[5] = new CarePage(this);

        int startTab = getIntent() != null ? getIntent().getIntExtra("tab", 0) : 0;
        if (startTab < 0 || startTab > 5) startTab = 0;
        switchTab(startTab);

        // Android 13+ 通知权限：没有就请求，用户拒绝则提醒页自动降级为仅存列表并提示
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9001);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (pages[1] instanceof InterpretPage) {
            ((InterpretPage) pages[1]).onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 9001 && currentTab == 4 && pages[4] != null) pages[4].refresh();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra("tab")) {
            int t = intent.getIntExtra("tab", 0);
            if (t >= 0 && t < 6) switchTab(t);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshMemberBar();
        if (pages[currentTab] != null) pages[currentTab].refresh();
    }

    public void switchTab(int idx) {
        currentTab = idx;
        for (int i = 0; i < 6; i++) {
            LinearLayout item = (LinearLayout) tabViews[i];
            TextView icon = (TextView) item.getChildAt(0);
            TextView name = (TextView) item.getChildAt(1);
            boolean sel = i == idx;
            icon.setTextColor(sel ? D.PRIMARY : D.SUB);
            name.setTextColor(sel ? D.PRIMARY : D.SUB);
            name.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            item.setBackground(sel ? D.roundBg(D.PRIMARY_LIGHT, 10, D.PRIMARY_LIGHT, 0) : null);
        }
        content.removeAllViews();
        View v = pages[idx].build();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(v, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(sv);
        pages[idx].refresh();
        refreshMemberBar();
    }

    public void refreshMemberBar() {
        Member m = DataStore.get(this).currentMember();
        memberBar.removeAllViews();
        TextView t = D.tv(this, "当前成员：" + m.displayName(), 16, D.PRIMARY_DARK, true);
        memberBar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView hint = D.tv(this, "切换 ▾", 15, D.PRIMARY_DARK, false);
        memberBar.addView(hint);
    }

    /** 成员变化（切换/编辑/删除）后通知所有页面重建与刷新。 */
    public void onMemberChanged() {
        refreshMemberBar();
        if (pages[currentTab] != null) {
            switchTab(currentTab);
        }
    }

    public void refreshCurrent() {
        if (pages[currentTab] != null) pages[currentTab].refresh();
    }

    private void showMemberSwitcher() {
        DataStore ds = DataStore.get(this);
        final java.util.List<Member> list = ds.members();
        String cur = ds.currentMemberId();
        String[] names = new String[list.size() + 1];
        for (int i = 0; i < list.size(); i++) {
            Member m = list.get(i);
            names[i] = (m.id.equals(cur) ? "✓ " : "    ") + m.displayName();
        }
        names[list.size()] = "＋ 管理成员档案";
        new AlertDialog.Builder(this)
                .setTitle("切换当前成员")
                .setItems(names, (d, which) -> {
                    if (which == list.size()) {
                        switchTab(0);
                    } else {
                        ds.setCurrentMember(list.get(which).id);
                        onMemberChanged();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 首次使用 AI 且未填 Key 时弹出。 */
    public void ensureApiKey(Runnable onReady) {
        DataStore ds = DataStore.get(this);
        if (!D.empty(ds.apiKey())) {
            onReady.run();
            return;
        }
        showApiKeyDialog(true, onReady);
    }

    public void showApiKeyDialog(boolean firstTime) {
        showApiKeyDialog(firstTime, null);
    }

    public void showApiKeyDialog(boolean firstTime, Runnable onReady) {
        DataStore ds = DataStore.get(this);
        LinearLayout box = D.vbox(this);
        box.setPadding(D.dp(this, 20), D.dp(this, 8), D.dp(this, 20), D.dp(this, 4));
        TextView tip = D.tv(this, "请填写你的 Gemini API Key（可在 Google AI Studio 免费申请）。Key 只保存在本机，不会上传到其他地方。", 15, D.SUB, false);
        box.addView(tip);
        EditText et = D.edit(this, "粘贴 API Key");
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        et.setText(ds.apiKey());
        box.addView(et);

        TextView modelLabel = D.tv(this, "模型（默认 " + AiClient.MODEL_PRIMARY + "，不可用时自动切换 " + AiClient.MODEL_FALLBACK + "）", 14, D.SUB, false);
        modelLabel.setPadding(0, D.dp(this, 8), 0, 0);
        box.addView(modelLabel);
        EditText modelEt = D.edit(this, AiClient.MODEL_PRIMARY);
        modelEt.setSingleLine(true);
        modelEt.setText(ds.model());
        box.addView(modelEt);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(firstTime ? "首次使用：填写 API Key" : "AI 设置")
                .setView(box)
                .setPositiveButton("保存", null)
                .setNegativeButton(firstTime ? "暂不填写" : "取消", null);
        final AlertDialog dlg = b.create();
        dlg.setOnShowListener(d -> {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String key = D.safe(et.getText().toString());
                String model = D.safe(modelEt.getText().toString());
                if (D.empty(key)) {
                    D.toast(this, "API Key 不能为空");
                    return;
                }
                ds.setApiKey(key);
                ds.setModel(D.empty(model) ? AiClient.MODEL_PRIMARY : model);
                D.toast(this, "已保存到本机");
                dlg.dismiss();
                if (onReady != null) onReady.run();
            });
        });
        dlg.show();
    }
}
