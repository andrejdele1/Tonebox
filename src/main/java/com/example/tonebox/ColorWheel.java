package com.example.tonebox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

public class ColorWheel extends View {
    public interface Pick {
        void onPick(float hue, float sat);
    }

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float dens;
    float hue, sat = 1f, val = 1f;
    float cx, cy, rad;
    Shader sweep, fade;
    Pick pick;

    public ColorWheel(Context c) {
        super(c);
        dens = c.getResources().getDisplayMetrics().density;
    }

    public void setPick(Pick l) { pick = l; }

    public void setHsv(float h, float s, float v) {
        hue = h;
        sat = s;
        val = v;
        invalidate();
    }

    public void setValue(float v) {
        val = v;
        invalidate();
    }

    public float hue() { return hue; }

    public float sat() { return sat; }

    protected void onSizeChanged(int w, int h, int ow, int oh) {
        cx = w / 2f;
        cy = h / 2f;
        rad = Math.min(w, h) / 2f - 6 * dens;
        int[] cols = new int[7];
        for (int i = 0; i < 7; i++) {
            cols[i] = Color.HSVToColor(new float[]{i == 6 ? 0f : i * 60f, 1f, 1f});
        }
        sweep = new SweepGradient(cx, cy, cols, null);
        fade = new RadialGradient(cx, cy, rad, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
    }

    protected void onDraw(Canvas cv) {
        if (sweep == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setShader(sweep);
        cv.drawCircle(cx, cy, rad, p);
        p.setShader(fade);
        cv.drawCircle(cx, cy, rad, p);
        p.setShader(null);
        int dark = Math.max(0, Math.min(255, (int) ((1f - val) * 255)));
        p.setColor(dark << 24);
        cv.drawCircle(cx, cy, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * dens);
        p.setColor(0x55FFFFFF);
        cv.drawCircle(cx, cy, rad, p);
        double a = Math.toRadians(hue);
        float mx = cx + (float) Math.cos(a) * sat * rad;
        float my = cy + (float) Math.sin(a) * sat * rad;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.HSVToColor(new float[]{hue, sat, Math.max(0.04f, val)}));
        cv.drawCircle(mx, my, 12 * dens, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3 * dens);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(mx, my, 12 * dens, p);
        p.setStrokeWidth(1 * dens);
        p.setColor(0x66000000);
        cv.drawCircle(mx, my, 14 * dens, p);
        p.setStyle(Paint.Style.FILL);
    }

    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            float dx = e.getX() - cx;
            float dy = e.getY() - cy;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            float deg = (float) Math.toDegrees(Math.atan2(dy, dx));
            if (deg < 0) deg += 360f;
            hue = deg;
            sat = Math.min(1f, d / Math.max(1f, rad));
            invalidate();
            if (pick != null) pick.onPick(hue, sat);
            return true;
        }
        return true;
    }
}
