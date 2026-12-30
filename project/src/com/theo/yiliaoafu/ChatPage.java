package com.theo.yiliaoafu;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 页面3：健康咨询（聊天，带当前成员档案上下文 + 危险症状提示 + 免责声明）。 */
public class ChatPage implements MainActivity.Page {
    private final MainActivity act;
    private LinearLayout root;
    private LinearLayout msgList;
    private EditText input;
    private Button sendBtn;
    private TextView contextText;
    private boolean busy = false;

    public ChatPage(MainActivity act) {
        this.act = act;
    }

    @Override
    public View build() {
        Context c = act;
        root = D.vbox(c);
        root.setPadding(D.dp(c, 12), 0, D.dp(c, 12), D.dp(c, 20));

        LinearLayout head = D.hbox(c);
        head.setPadding(0, D.dp(c, 12), 0, D.dp(c, 4));
        head.addView(D.tv(c, "健康咨询", 20, D.TEXT, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button clear = D.ghostBtn(c, "清空对话");
        clear.setTextSize(14);
        clear.setOnClickListener(v -> new android.app.AlertDialog.Builder(act)
                .setTitle("清空对话")
                .setMessage("清空当前成员的全部咨询记录？")
                .setPositiveButton("清空", (d, w) -> {
                    DataStore.get(act).clearChats(DataStore.get(act).currentMemberId());
                    refresh();
                })
                .setNegativeButton("取消", null).show());
        head.addView(clear);
        root.addView(head);

        contextText = D.tv(c, "", 14, D.SUB, false);
        contextText.setPadding(0, D.dp(c, 2), 0, D.dp(c, 6));
        root.addView(contextText);

        TextView disc = D.tv(c, "提示：AI 健康咨询仅供参考，不替代医生诊断；如遇胸痛、呼吸困难、昏迷等危急情况请立即拨打 120。", 14, D.PRIMARY_DARK, false);
        disc.setBackground(D.roundBg(D.PRIMARY_LIGHT, 10, D.PRIMARY_LIGHT, 0));
        disc.setPadding(D.dp(c, 10), D.dp(c, 8), D.dp(c, 10), D.dp(c, 8));
        root.addView(disc);

        msgList = D.vbox(c);
        msgList.setPadding(0, D.dp(c, 8), 0, D.dp(c, 8));
        root.addView(msgList);

        input = D.edit(c, "描述症状或想咨询的健康问题…");
        input.setMinLines(2);
        root.addView(input);

        sendBtn = D.primaryBtn(c, "发送");
        sendBtn.setLayoutParams(D.lpMatch(4, c));
        sendBtn.setOnClickListener(v -> send());
        root.addView(sendBtn);
        return root;
    }

    @Override
    public void refresh() {
        if (msgList == null) return;
        DataStore ds = DataStore.get(act);
        Member m = ds.currentMember();
        contextText.setText("已带上「" + m.name + "」的档案摘要作为上下文");
        msgList.removeAllViews();
        List<ChatMessage> list = ds.chatsFor(m.id);
        if (list.isEmpty()) {
            TextView welcome = D.tv(act, "你好，我是医疗阿福。可以问我：\n· 这个症状可能是什么原因\n· 吃药注意事项\n· 体检指标怎么看\n· 就诊前该准备什么", 16, D.SUB, false);
            welcome.setPadding(D.dp(act, 4), D.dp(act, 8), D.dp(act, 4), D.dp(act, 8));
            msgList.addView(welcome);
            return;
        }
        for (ChatMessage msg : list) msgList.addView(bubble(msg));
    }

    private View bubble(ChatMessage msg) {
        Context c = act;
        LinearLayout wrap = D.hbox(c);
        wrap.setPadding(0, D.dp(c, 4), 0, D.dp(c, 4));
        TextView tv = D.tv(c, msg.text, 16, msg.fromUser ? 0xFFFFFFFF : D.TEXT, false);
        boolean danger = !msg.fromUser && msg.text.startsWith("⚠");
        if (msg.fromUser) {
            tv.setBackground(D.roundBg(D.PRIMARY, 14, D.PRIMARY, 0));
        } else if (danger) {
            tv.setBackground(D.roundBg(D.DANGER_LIGHT, 14, D.DANGER, 1));
            tv.setTextColor(D.DANGER);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
        } else {
            tv.setBackground(D.roundBg(ColorUtil.WHITE, 14, D.LINE, 1));
        }
        tv.setPadding(D.dp(c, 12), D.dp(c, 10), D.dp(c, 12), D.dp(c, 10));
        tv.setTextIsSelectable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.88f);
        if (msg.fromUser) {
            wrap.setGravity(Gravity.END);
            wrap.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 0.12f));
            wrap.addView(tv, lp);
        } else {
            wrap.addView(tv, lp);
            wrap.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 0.12f));
        }
        return wrap;
    }

    private void send() {
        if (busy) return;
        final String q = D.safe(input.getText().toString());
        if (q.isEmpty()) {
            D.toast(act, "请输入问题");
            return;
        }
        act.ensureApiKey(() -> doSend(q));
    }

    private void doSend(final String q) {
        if (busy) return;
        final DataStore ds = DataStore.get(act);
        final Member m = ds.currentMember();
        final String memberId = m.id;

        ChatMessage userMsg = new ChatMessage();
        userMsg.memberId = memberId;
        userMsg.fromUser = true;
        userMsg.text = q;
        userMsg.time = System.currentTimeMillis();
        ds.addChat(userMsg);
        input.setText("");
        refresh();

        final boolean danger = Danger.isDangerous(q);
        busy = true;
        sendBtn.setEnabled(false);
        sendBtn.setText("思考中…");
        sendBtn.setAlpha(0.6f);

        // 危险症状立即提示
        ChatMessage warn = new ChatMessage();
        warn.memberId = memberId;
        warn.fromUser = false;
        warn.text = Danger.warningText();
        warn.time = System.currentTimeMillis();
        if (danger) {
            ds.addChat(warn);
            refresh();
        }

        // 组织上下文：成员档案 + 最近几轮对话
        StringBuilder ctx = new StringBuilder();
        ctx.append("你是「医疗阿福」，一位谨慎、友善的家庭健康顾问。请用通俗中文回答，给出可能原因、日常护理建议、何时需要就医；不要开处方、不要编造；不确定就直说建议就医。\n");
        ctx.append("当前咨询对象的健康档案：").append(m.summary()).append("\n");
        List<ChatMessage> history = ds.chatsFor(memberId);
        int start = Math.max(0, history.size() - 9);
        if (history.size() > 0) {
            ctx.append("最近对话：\n");
            for (int i = start; i < history.size(); i++) {
                ChatMessage h = history.get(i);
                if (h.text.equals(Danger.warningText())) continue;
                ctx.append(h.fromUser ? "用户：" : "阿福：").append(h.text).append("\n");
            }
        }
        if (danger) ctx.append("注意：用户描述了可能危急的症状，请第一句就明确建议立即就医或拨打120，并简短说明等待救援时的注意事项。\n");
        ctx.append("请回答下面这个问题，回答末尾另起一行写「以上建议仅供参考，不能替代医生面诊」。\n问题：").append(q);

        final String model = ds.model();
        AiClient.generateText(ds.apiKey(), model, ctx.toString(), new AiClient.Callback() {
            @Override
            public void onSuccess(String text, String modelUsed) {
                busy = false;
                sendBtn.setEnabled(true);
                sendBtn.setText("发送");
                sendBtn.setAlpha(1f);
                if (!text.contains("仅供参考") && !text.contains("不替代")) {
                    text = text + "\n\n以上建议仅供参考，不能替代医生面诊。";
                }
                ChatMessage ai = new ChatMessage();
                ai.memberId = memberId;
                ai.fromUser = false;
                ai.text = text;
                ai.time = System.currentTimeMillis();
                DataStore.get(act).addChat(ai);
                refresh();
            }

            @Override
            public void onError(String chineseMessage) {
                busy = false;
                sendBtn.setEnabled(true);
                sendBtn.setText("发送");
                sendBtn.setAlpha(1f);
                ChatMessage err = new ChatMessage();
                err.memberId = memberId;
                err.fromUser = false;
                err.text = "（咨询失败：" + chineseMessage + "）";
                err.time = System.currentTimeMillis();
                DataStore.get(act).addChat(err);
                refresh();
                D.toast(act, "咨询失败：" + chineseMessage);
            }
        });
    }
}
