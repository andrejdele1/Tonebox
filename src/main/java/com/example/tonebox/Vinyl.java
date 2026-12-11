package com.example.tonebox;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

// draws a record on top of the cover: the cover becomes the label in the middle
public class Vinyl extends Drawable {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rc = new RectF();

    public void draw(Canvas c) {
        Rect b = getBounds();
        float cx = b.exactCenterX(), cy = b.exactCenterY();
        float r = Math.min(b.width(), b.height()) / 2f;
        // the black part of the record
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * 0.38f);
        p.setColor(0xF2111114);
        c.drawCircle(cx, cy, r * 0.81f, p);
        // grooves
        p.setStrokeWidth(Math.max(1f, r * 0.006f));
        for (int k = 0; k < 9; k++) {
            p.setColor(k % 2 == 0 ? 0x33000000 : 0x1CFFFFFF);
            c.drawCircle(cx, cy, r * (0.97f - k * 0.04f), p);
        }
        // light shine
        rc.set(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f);
        p.setStrokeWidth(r * 0.1f);
        p.setColor(0x16FFFFFF);
        c.drawArc(rc, 200, 38, false, p);
        c.drawArc(rc, 20, 38, false, p);
        // edge of the label and the hole
        p.setStrokeWidth(Math.max(1.5f, r * 0.012f));
        p.setColor(0x55FFFFFF);
        c.drawCircle(cx, cy, r * 0.62f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0E0E11);
        c.drawCircle(cx, cy, r * 0.055f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x66FFFFFF);
        c.drawCircle(cx, cy, r * 0.055f, p);
    }

    public void setAlpha(int a) { p.setAlpha(a); }
    public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
    public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
