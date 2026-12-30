package com.theo.yiliaoafu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 页面2：图片解读（相册/拍照 → 选类型 → Gemini 解读 → 存档记录）。 */
public class InterpretPage implements MainActivity.Page {
    private static final int REQ_PICK = 1001;
    private static final int REQ_CAMERA = 1002;

    private static final String[] TYPES = {"检查报告", "病历", "处方", "药盒"};

    private final MainActivity act;
    private LinearLayout root;
    private LinearLayout recordList;
    private ImageView preview;
    private TextView previewTip;
    private TextView status;
    private Button interpretBtn;
    private int selectedType = 0;
    private byte[] pendingImage;
    private String pendingPath = "";
    private boolean busy = false;
    private Uri cameraUri;

    public InterpretPage(MainActivity act) {
        this.act = act;
    }

    @Override
    public View build() {
        Context c = act;
        root = D.vbox(c);
        root.setPadding(0, 0, 0, D.dp(c, 24));

        root.addView(D.title(c, "图片解读"));

        // 选图卡片
        LinearLayout pickCard = D.card(c);
        LinearLayout pickRow = D.hbox(c);
        Button album = D.primaryBtn(c, "🖼 从相册选图");
        album.setOnClickListener(v -> pickFromAlbum());
        pickRow.addView(album, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pickRow.addView(D.spacer(c, 1));
        Button cam = D.blueBtn(c, "📷 拍照");
        cam.setOnClickListener(v -> takePhoto());
        pickRow.addView(cam, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pickCard.addView(pickRow);

        preview = new ImageView(c);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, D.dp(c, 200));
        pvLp.topMargin = D.dp(c, 10);
        preview.setLayoutParams(pvLp);
        preview.setVisibility(View.GONE);
        pickCard.addView(preview);

        previewTip = D.tv(c, "尚未选择图片。可拍检查报告、病历、处方或药盒。", 15, D.SUB, false);
        previewTip.setPadding(0, D.dp(c, 8), 0, 0);
        pickCard.addView(previewTip);
        root.addView(pickCard);

        // 类型选择
        LinearLayout typeCard = D.card(c);
        typeCard.addView(D.tv(c, "选择图片类型", 17, D.TEXT, true));
        LinearLayout typeRow = D.hbox(c);
        typeRow.setPadding(0, D.dp(c, 8), 0, 0);
        for (int i = 0; i < TYPES.length; i++) {
            final int idx = i;
            TextView chip = D.tv(c, TYPES[i], 16, D.PRIMARY_DARK, false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(D.dp(c, 6), D.dp(c, 9), D.dp(c, 6), D.dp(c, 9));
            chip.setTag("chip" + i);
            chip.setOnClickListener(v -> { selectedType = idx; styleChips(typeRow); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(D.dp(c, 2), 0, D.dp(c, 2), 0);
            typeRow.addView(chip, lp);
        }
        typeCard.addView(typeRow);

        interpretBtn = D.primaryBtn(c, "开始 AI 解读");
        LinearLayout.LayoutParams blp = D.lpMatch(10, c);
        interpretBtn.setLayoutParams(blp);
        interpretBtn.setOnClickListener(v -> startInterpret());
        typeCard.addView(interpretBtn);

        status = D.tv(c, "", 15, D.SUB, false);
        status.setPadding(0, D.dp(c, 8), 0, 0);
        status.setVisibility(View.GONE);
        typeCard.addView(status);
        root.addView(typeCard);

        // 记录列表
        LinearLayout recCard = D.card(c);
        recCard.addView(D.tv(c, "当前成员的解读记录", 18, D.TEXT, true));
        recordList = D.vbox(c);
        recordList.setPadding(0, D.dp(c, 6), 0, 0);
        recCard.addView(recordList);
        root.addView(recCard);

        styleChips(typeRow);
        return root;
    }

    private void styleChips(LinearLayout typeRow) {
        Context c = act;
        for (int i = 0; i < typeRow.getChildCount(); i++) {
            TextView chip = (TextView) typeRow.getChildAt(i);
            boolean sel = i == selectedType;
            chip.setBackground(D.roundBg(sel ? D.PRIMARY : D.PRIMARY_LIGHT, 10, sel ? D.PRIMARY : D.LINE, 1));
            chip.setTextColor(sel ? 0xFFFFFFFF : D.PRIMARY_DARK);
            chip.setTypeface(sel ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
        }
    }

    private void setStatus(String msg, int color) {
        status.setText(msg);
        status.setTextColor(color);
        status.setVisibility(msg.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void refresh() {
        if (recordList == null) return;
        DataStore ds = DataStore.get(act);
        Member m = ds.currentMember();
        List<InterpretRecord> list = ds.recordsFor(m.id);
        recordList.removeAllViews();
        if (list.isEmpty()) {
            recordList.addView(D.tv(act, "暂无解读记录。", 16, D.SUB, false));
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        for (InterpretRecord r : list) {
            LinearLayout row = D.vbox(act);
            row.setPadding(0, D.dp(act, 8), 0, D.dp(act, 8));
            TextView t = D.tv(act, r.type + " · " + fmt.format(new Date(r.time)), 17, D.TEXT, true);
            row.addView(t);
            String previewText = r.result == null ? "" : r.result.replace('\n', ' ');
            if (previewText.length() > 50) previewText = previewText.substring(0, 50) + "…";
            TextView sub = D.tv(act, previewText, 15, D.SUB, false);
            row.addView(sub);
            LinearLayout btns = D.hbox(act);
            Button view = D.ghostBtn(act, "查看结果");
            view.setOnClickListener(v -> showResultDialog(r));
            btns.addView(view);
            btns.addView(D.spacer(act, 1));
            Button del = D.dangerGhostBtn(act, "删除");
            del.setOnClickListener(v -> new AlertDialog.Builder(act)
                    .setTitle("删除记录")
                    .setMessage("确定删除这条解读记录吗？")
                    .setPositiveButton("删除", (d, w) -> {
                        ds.deleteRecord(r.id);
                        if (r.imagePath != null && !r.imagePath.isEmpty()) {
                            try { new java.io.File(r.imagePath).delete(); } catch (Exception ignore) {}
                        }
                        refresh();
                    })
                    .setNegativeButton("取消", null).show());
            btns.addView(del);
            row.addView(btns);
            View line = new View(act);
            line.setBackgroundColor(D.LINE);
            row.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, D.dp(act, 1)));
            recordList.addView(row);
        }
    }

    private void pickFromAlbum() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            act.startActivityForResult(Intent.createChooser(i, "选择图片"), REQ_PICK);
        } catch (Exception e) {
            D.toast(act, "没有可用的相册应用");
        }
    }

    private void takePhoto() {
        try {
            String name = "cam_" + System.currentTimeMillis() + ".jpg";
            cameraUri = FileStoreProvider.uriFor(name);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
            i.setClipData(android.content.ClipData.newRawUri("photo", cameraUri));
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (i.resolveActivity(act.getPackageManager()) == null) {
                D.toast(act, "没有找到相机应用");
                return;
            }
            act.startActivityForResult(i, REQ_CAMERA);
        } catch (Exception e) {
            D.toast(act, "打开相机失败：" + e.getMessage());
        }
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK) return;
        if (requestCode == REQ_PICK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            byte[] raw = ImageUtil.readBytes(act, uri);
            handlePicked(raw, "从相册读取图片失败，请换一张试试");
        } else if (requestCode == REQ_CAMERA) {
            Uri uri = cameraUri != null ? cameraUri : (data != null ? data.getData() : null);
            if (uri == null) return;
            byte[] raw = ImageUtil.readBytes(act, uri);
            handlePicked(raw, "拍照结果读取失败，请重拍");
        }
    }

    private void handlePicked(byte[] raw, String failMsg) {
        if (raw == null || raw.length == 0) {
            D.toast(act, failMsg);
            return;
        }
        byte[] jpeg = ImageUtil.compressJpeg(raw);
        if (jpeg == null) {
            D.toast(act, failMsg);
            return;
        }
        pendingImage = jpeg;
        pendingPath = ImageUtil.saveFile(act, jpeg, "img_" + System.currentTimeMillis() + ".jpg");
        Bitmap bmp = ImageUtil.decodePreview(pendingPath);
        if (bmp != null) {
            preview.setImageBitmap(bmp);
            preview.setVisibility(View.VISIBLE);
        }
        previewTip.setText("已选择图片（约 " + Math.max(1, jpeg.length / 1024) + " KB），请选择类型后点「开始 AI 解读」。");
        setStatus("", D.SUB);
    }

    private void startInterpret() {
        if (busy) return;
        if (pendingImage == null) {
            D.toast(act, "请先从相册选图或拍照");
            return;
        }
        act.ensureApiKey(this::doInterpret);
    }

    private void doInterpret() {
        if (busy) return;
        DataStore ds = DataStore.get(act);
        final Member member = ds.currentMember();
        final String type = TYPES[selectedType];
        final String model = ds.model();
        final String key = ds.apiKey();
        final byte[] img = pendingImage;
        final String imgPath = pendingPath;
        final String memberId = member.id;

        busy = true;
        interpretBtn.setEnabled(false);
        interpretBtn.setText("AI 正在解读，请稍候…");
        interpretBtn.setAlpha(0.6f);
        setStatus("正在上传图片并请求 AI 解读，请稍候…", D.BLUE);

        String prompt = "你是一位三甲医院的临床医生助理，请用通俗易懂的中文帮普通家庭解读这张「" + type + "」图片。\n"
                + "患者档案：" + member.summary() + "\n"
                + "请按以下结构回答：\n"
                + "1. 图片内容概述（这是什么报告/单据，包含哪些检查项或药物）\n"
                + "2. 关键指标/信息解读（异常项用 ⚠ 标出，并说明可能含义）\n"
                + "3. 需要注意的事项与建议（饮食、复查、就诊科室）\n"
                + "4. 如需就医，建议挂什么科、带上什么资料\n"
                + "要求：语言通俗，重点清晰，不要编造图片里没有的数据；看不清的地方直接说明。最后另起一行写：AI 解读仅供参考，不替代医生诊断。";

        AiClient.generateWithImage(key, model, img, "image/jpeg", prompt, new AiClient.Callback() {
            @Override
            public void onSuccess(String text, String modelUsed) {
                busy = false;
                interpretBtn.setEnabled(true);
                interpretBtn.setText("开始 AI 解读");
                interpretBtn.setAlpha(1f);
                InterpretRecord r = new InterpretRecord();
                r.id = DataStore.newId();
                r.memberId = memberId;
                r.type = type;
                r.imagePath = imgPath;
                r.result = text;
                r.time = System.currentTimeMillis();
                r.modelUsed = modelUsed;
                ds.addRecord(r);
                setStatus("解读完成，已保存到「" + member.name + "」的记录中（模型：" + modelUsed + "）", D.PRIMARY);
                pendingImage = null;
                pendingPath = "";
                preview.setVisibility(View.GONE);
                previewTip.setText("解读完成，可继续选择下一张图片。");
                refresh();
                showResultDialog(r);
            }

            @Override
            public void onError(String chineseMessage) {
                busy = false;
                interpretBtn.setEnabled(true);
                interpretBtn.setText("开始 AI 解读");
                interpretBtn.setAlpha(1f);
                setStatus("解读失败：" + chineseMessage, D.DANGER);
                new AlertDialog.Builder(act)
                        .setTitle("解读失败")
                        .setMessage(chineseMessage + "\n\n可以检查网络或点右上角「⚙ Key」确认 API Key 与模型。")
                        .setPositiveButton("知道了", null)
                        .show();
            }
        });
    }

    private void showResultDialog(InterpretRecord r) {
        LinearLayout box = D.vbox(act);
        box.setPadding(D.dp(act, 18), D.dp(act, 8), D.dp(act, 18), D.dp(act, 4));
        TextView meta = D.tv(act, "类型：" + r.type + " · 模型：" + (D.empty(r.modelUsed) ? "—" : r.modelUsed), 14, D.SUB, false);
        box.addView(meta);
        TextView content = D.tv(act, r.result, 17, D.TEXT, false);
        content.setTextIsSelectable(true);
        content.setPadding(0, D.dp(act, 8), 0, D.dp(act, 8));
        box.addView(content);
        TextView disc = D.tv(act, D.DISCLAIMER, 15, D.DANGER, true);
        disc.setBackground(D.roundBg(D.DANGER_LIGHT, 8, D.DANGER_LIGHT, 0));
        disc.setPadding(D.dp(act, 10), D.dp(act, 8), D.dp(act, 10), D.dp(act, 8));
        box.addView(disc);
        android.widget.ScrollView sv = new android.widget.ScrollView(act);
        sv.addView(box);
        new AlertDialog.Builder(act)
                .setTitle("解读结果")
                .setView(sv)
                .setPositiveButton("关闭", null)
                .show();
    }
}
