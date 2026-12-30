package com.theo.yiliaoafu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 自绘折线趋势图（纯 Canvas 手写，无第三方库）。 */
public class LineChartView extends View {
    private final List<Float> values = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public LineChartView(Context c) {
        super(c);
        linePaint.setColor(D.PRIMARY);
        linePaint.setStrokeWidth(D.dp(c, 2.5f));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        dotPaint.setColor(D.BLUE);
        dotPaint.setStyle(Paint.Style.FILL);
        gridPaint.setColor(D.LINE);
        gridPaint.setStrokeWidth(D.dp(c, 1));
        textPaint.setColor(D.SUB);
        textPaint.setTextSize(D.dp(c, 11));
        fillPaint.setColor(0x33128C7A);
        fillPaint.setStyle(Paint.Style.FILL);
    }

    public void setValues(List<Float> v) {
        values.clear();
        values.addAll(v);
        invalidate();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, D.dp(getContext(), 150));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float padL = D.dp(getContext(), 38), padR = D.dp(getContext(), 12);
        float padT = D.dp(getContext(), 12), padB = D.dp(getContext(), 18);
        float plotW = w - padL - padR, plotH = h - padT - padB;
        if (plotW <= 0 || plotH <= 0) return;

        // 网格
        for (int i = 0; i <= 2; i++) {
            float y = padT + plotH * i / 2f;
            canvas.drawLine(padL, y, w - padR, y, gridPaint);
        }
        if (values.isEmpty()) {
            canvas.drawText("暂无数据", padL, padT + plotH / 2, textPaint);
            return;
        }
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float v : values) { if (v < min) min = v; if (v > max) max = v; }
        if (max - min < 0.0001f) { max = min + 1; min = min - 1; }
        float span = max - min;
        min -= span * 0.1f;
        max += span * 0.1f;
        span = max - min;

        // Y 轴刻度
        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(fmt(max), padL - 4, padT + 10, textPaint);
        canvas.drawText(fmt((max + min) / 2), padL - 4, padT + plotH / 2 + 4, textPaint);
        canvas.drawText(fmt(min), padL - 4, padT + plotH, textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);

        int n = values.size();
        float[] xs = new float[n], ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = n == 1 ? padL + plotW / 2 : padL + plotW * i / (n - 1);
            ys[i] = padT + plotH * (1 - (values.get(i) - min) / span);
            canvas.drawCircle(xs[i], ys[i], D.dp(getContext(), 3.5f), dotPaint);
        }
        if (n >= 2) {
            Path p = new Path();
            p.moveTo(xs[0], ys[0]);
            for (int i = 1; i < n; i++) p.lineTo(xs[i], ys[i]);
            canvas.drawPath(p, linePaint);
            Path fill = new Path(p);
            fill.lineTo(xs[n - 1], padT + plotH);
            fill.lineTo(xs[0], padT + plotH);
            fill.close();
            canvas.drawPath(fill, fillPaint);
        }
    }

    private String fmt(float v) {
        if (Math.abs(v - Math.round(v)) < 0.05f) return String.valueOf(Math.round(v));
        return String.format(java.util.Locale.CHINA, "%.1f", v);
    }
}
