package com.example.tonebox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.widget.SeekBar;

// a SeekBar that draws the song's waveform as bars; played part in the accent color
public class WaveSeek extends SeekBar {
    byte[] wave;
    boolean onSkin;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();
    final int barW, gap, minH, height;

    public WaveSeek(Context c) {
        super(c);
        barW = UiUtil.dp(c, 3);
        gap = UiUtil.dp(c, 2);
        minH = UiUtil.dp(c, 3);
        height = UiUtil.dp(c, 52);
        setPadding(UiUtil.dp(c, 4), 0, UiUtil.dp(c, 4), 0);
    }

    public void setWave(byte[] w) {
        wave = w;
        invalidate();
    }

    @Override
    protected synchronized void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(), wSpec), resolveSize(height, hSpec));
    }

    float amp(int i, int n) {
        if (wave == null || wave.length == 0) return 0.18f;
        int a = (int) ((long) i * wave.length / n);
        int b = Math.max(a + 1, (int) ((long) (i + 1) * wave.length / n));
        int m = 0;
        for (int k = a; k < b && k < wave.length; k++) m = Math.max(m, wave[k] & 0xFF);
        return m / 255f;
    }

    @Override
    protected void onDraw(Canvas cv) {
        int l = getPaddingLeft();
        int span = getWidth() - getPaddingRight() - l;
        int h = getHeight();
        if (span <= 0 || h <= 0) return;
        int n = Math.max(8, span / (barW + gap));
        float step = span / (float) n;
        float frac = getMax() > 0 ? getProgress() / (float) getMax() : 0f;
        int rest = onSkin ? 0x55FFFFFF : UiUtil.LINE;
        int done = UiUtil.ACCENT;
        float mid = h / 2f;
        float maxH = h * 0.9f;
        float rad = barW / 2f;
        for (int i = 0; i < n; i++) {
            float bh = Math.max(minH, amp(i, n) * maxH);
            float x = l + i * step + (step - barW) / 2f;
            p.setColor((i + 0.5f) / n <= frac ? done : rest);
            r.set(x, mid - bh / 2f, x + barW, mid + bh / 2f);
            cv.drawRoundRect(r, rad, rad, p);
        }
    }
}
