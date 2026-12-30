package com.theo.yiliaoafu;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 界面工具：统一配色、字号、常用控件工厂。全部纯代码手写。 */
public final class D {
    private D() {}

    public static final int BG = Color.parseColor("#F2F8F6");
    public static final int PRIMARY = Color.parseColor("#128C7A");
    public static final int PRIMARY_DARK = Color.parseColor("#0C6B5D");
    public static final int PRIMARY_LIGHT = Color.parseColor("#E0F2EE");
    public static final int BLUE = Color.parseColor("#1F7AD8");
    public static final int BLUE_LIGHT = Color.parseColor("#E3F0FC");
    public static final int TEXT = Color.parseColor("#1C2C2A");
    public static final int SUB = Color.parseColor("#5E716E");
    public static final int CARD = Color.WHITE;
    public static final int DANGER = Color.parseColor("#D6453D");
    public static final int DANGER_LIGHT = Color.parseColor("#FCE9E7");
    public static final int WARN = Color.parseColor("#D9861A");
    public static final int LINE = Color.parseColor("#DCE7E4");

    public static final String DISCLAIMER = "AI 解读仅供参考，不替代医生诊断";

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static TextView tv(Context c, String text, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(c, 4), 1f);
        return t;
    }

    public static TextView title(Context c, String text) {
        TextView t = tv(c, text, 21, TEXT, true);
        t.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 6));
        return t;
    }

    public static TextView label(Context c, String text) {
        TextView t = tv(c, text, 15, SUB, true);
        t.setPadding(0, dp(c, 8), 0, dp(c, 4));
        return t;
    }

    public static EditText edit(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(Color.parseColor("#9AAAA7"));
        e.setTextSize(17);
        e.setTextColor(TEXT);
        e.setSingleLine(false);
        e.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        e.setBackground(roundBg(Color.WHITE, 10, LINE, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 6);
        lp.bottomMargin = dp(c, 6);
        e.setLayoutParams(lp);
        return e;
    }

    public static EditText numEdit(Context c, String hint) {
        EditText e = edit(c, hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setSingleLine(true);
        return e;
    }

    public static GradientDrawable roundBg(int fill, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        float density = android.content.res.Resources.getSystem().getDisplayMetrics().density;
        g.setCornerRadius(radiusDp * density);
        if (strokeDp > 0) g.setStroke(Math.max(1, (int) (strokeDp * density)), strokeColor);
        return g;
    }

    public static Button button(Context c, String text, int bg, int fg) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextSize(17);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundBg(bg, 12, bg, 0));
        b.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        b.setMinHeight(dp(c, 48));
        b.setStateListAnimator(null);
        return b;
    }

    public static Button primaryBtn(Context c, String text) {
        return button(c, text, PRIMARY, Color.WHITE);
    }

    public static Button blueBtn(Context c, String text) {
        return button(c, text, BLUE, Color.WHITE);
    }

    public static Button ghostBtn(Context c, String text) {
        Button b = button(c, text, PRIMARY_LIGHT, PRIMARY_DARK);
        return b;
    }

    public static Button dangerGhostBtn(Context c, String text) {
        return button(c, text, DANGER_LIGHT, DANGER);
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        l.setBackground(roundBg(CARD, 14, LINE, 1));
        l.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        l.setLayoutParams(lp);
        return l;
    }

    public static LinearLayout.LayoutParams lpMatch(int topDp, Context c) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, topDp);
        return lp;
    }

    public static LinearLayout.LayoutParams lpWeight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static View spacer(Context c, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dp)));
        return v;
    }

    public static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    public static boolean empty(String s) {
        return TextUtils.isEmpty(safe(s));
    }

    public static int parseColorSafe(String s, int def) {
        try { return Color.parseColor(s); } catch (Exception e) { return def; }
    }

    public static void toast(Context c, String msg) {
        if (c instanceof Activity && ((Activity) c).isFinishing()) return;
        android.widget.Toast.makeText(c, msg, android.widget.Toast.LENGTH_SHORT).show();
    }
}
