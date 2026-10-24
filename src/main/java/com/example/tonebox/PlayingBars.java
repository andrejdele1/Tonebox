package com.example.tonebox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

public class PlayingBars extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    boolean active;

    public PlayingBars(Context c) { super(c); }

    public void setActive(boolean a) {
        active = a;
        invalidate();
    }

    protected void onDraw(Canvas cv) {
        p.setColor(UiUtil.ACCENT);
        float w = getWidth(), h = getHeight(), bw = w / 5f;
        long t = SystemClock.uptimeMillis();
        for (int i = 0; i < 3; i++) {
            float f = active ? 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t / (170.0 + i * 55) + i * 2)) : 0.3f;
            float bh = h * f;
            float x = i * 2 * bw;
            cv.drawRoundRect(new RectF(x, h - bh, x + bw, h), bw / 2, bw / 2, p);
        }
        if (active) postInvalidateOnAnimation();
    }
}
