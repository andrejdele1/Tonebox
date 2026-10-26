package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

public class BgView extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final Matrix mx = new Matrix();
    final RectF rect = new RectF();
    final float dens;
    Bitmap pic;
    boolean active;
    RadialGradient smoke;
    int smokeColor;
    float smokeR;

    public BgView(Context c) {
        super(c);
        dens = c.getResources().getDisplayMetrics().density;
    }

    public void setPicture(Bitmap b) {
        pic = b;
        invalidate();
    }

    public void setActive(boolean a) {
        boolean was = active;
        active = a;
        if (a && !was) invalidate();
    }

    // the accent color with the given opacity (0 to 255)
    int a(int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (UiUtil.ACCENT & 0xFFFFFF);
    }

    protected void onDraw(Canvas cv) {
        int mode = Beat.mode;
        if (mode == 0) return;
        float w = getWidth(), h = getHeight();
        long now = SystemClock.uptimeMillis();
        float lv = Beat.level(now, active);
        if (mode == 3) picture(cv, w, h, lv);
        if (mode == 2 || mode == 3) beams(cv, w, h, now, lv);
        if (mode == 1) speakers(cv, w, h, now, lv);
        if (mode == 2) crowd(cv, w, h, now, lv);
        if (mode == 2 || mode == 3) smoke(cv, w, h, now);
        if (active) postInvalidateDelayed(33);
    }

    void picture(Canvas cv, float w, float h, float lv) {
        if (pic == null) return;
        float s = Math.max(w / pic.getWidth(), h / pic.getHeight()) * (1.05f + 0.05f * lv);
        mx.reset();
        mx.postScale(s, s);
        mx.postTranslate((w - pic.getWidth() * s) / 2f, (h - pic.getHeight() * s) / 2f);
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(110);
        cv.drawBitmap(pic, mx, p);
        p.setAlpha(255);
    }

    void beams(Canvas cv, float w, float h, long now, float lv) {
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 3; i++) {
            float x0 = w * (0.2f + 0.3f * i);
            float sway = (float) Math.sin(now / 1500.0 + i * 2.1) * w * 0.25f;
            float half = w * 0.10f;
            path.reset();
            path.moveTo(x0 - 6 * dens, 0);
            path.lineTo(x0 + 6 * dens, 0);
            path.lineTo(x0 + sway + half, h * 0.78f);
            path.lineTo(x0 + sway - half, h * 0.78f);
            path.close();
            p.setColor(a((int) (26 + 40 * lv)));
            cv.drawPath(path, p);
        }
    }

    void smoke(Canvas cv, float w, float h, long now) {
        float r = w * 0.55f;
        if (smoke == null || smokeColor != UiUtil.ACCENT || smokeR != r) {
            smoke = new RadialGradient(0, 0, r, a(70), a(0), Shader.TileMode.CLAMP);
            smokeColor = UiUtil.ACCENT;
            smokeR = r;
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(smoke);
        for (int i = 0; i < 4; i++) {
            float fx = (float) ((now / (14000.0 + i * 3500) + i * 0.27) % 1.0);
            float x = w * (-0.1f + 1.2f * fx);
            float y = h * (0.62f + 0.12f * (float) Math.sin(now / 3000.0 + i * 1.7));
            cv.save();
            cv.translate(x, y);
            cv.drawCircle(0, 0, r, p);
            cv.restore();
        }
        p.setShader(null);
    }

    void speakers(Canvas cv, float w, float h, long now, float lv) {
        float r = Math.min(w * 0.30f, h * 0.20f);
        float cy = h * 0.80f;
        float[] cx = {w * 0.24f, w * 0.76f};
        for (int i = 0; i < 2; i++) {
            for (int k = 0; k < 3; k++) {
                float ph = ((now % 1800L) / 1800f + k / 3f) % 1f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * dens);
                p.setColor(a((int) (90 * (1f - ph) * (0.35f + lv))));
                cv.drawCircle(cx[i], cy, r * (1f + ph * 1.1f), p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6 * dens);
            p.setColor(a(110));
            cv.drawCircle(cx[i], cy, r, p);
            float cone = r * (0.72f + 0.10f * lv);
            p.setStyle(Paint.Style.FILL);
            p.setColor(a(50 + (int) (60 * lv)));
            cv.drawCircle(cx[i], cy, cone, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * dens);
            p.setColor(a(130));
            cv.drawCircle(cx[i], cy, cone, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(a(150 + (int) (80 * lv)));
            cv.drawCircle(cx[i], cy, r * (0.30f + 0.12f * lv), p);
        }
    }

    void crowd(Canvas cv, float w, float h, long now, float lv) {
        for (int row = 0; row < 2; row++) {
            int n = row == 0 ? 8 : 6;
            float hr = w * (row == 0 ? 0.052f : 0.075f);
            float baseY = h * (row == 0 ? 0.885f : 0.95f);
            int base = row == 0 ? Theme.blend(UiUtil.BG, UiUtil.ACCENT, 0.30f) : Theme.blend(0xFF000000, UiUtil.ACCENT, 0.08f);
            int col = (base & 0xFFFFFF) | 0xC8000000;
            for (int i = 0; i < n; i++) {
                float x = w * (i + 0.5f + (row == 0 ? 0f : 0.35f)) / n;
                float ph = i * 1.7f + row * 0.9f;
                float bob = -(float) Math.abs(Math.sin(now / 250.0 + ph)) * hr * (0.25f + 0.9f * lv);
                float cy = baseY + bob;
                p.setStyle(Paint.Style.FILL);
                p.setColor(col);
                rect.set(x - hr * 1.5f, cy + hr * 0.9f, x + hr * 1.5f, h + hr);
                cv.drawRoundRect(rect, hr, hr, p);
                cv.drawCircle(x, cy, hr, p);
                if ((i + row) % 3 == 0) {
                    float up = (float) (0.6 + 0.4 * Math.sin(now / 200.0 + ph));
                    float hy = cy - hr * (1.2f + 1.6f * up);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(hr * 0.55f);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    cv.drawLine(x + hr * 1.2f, cy + hr * 1.3f, x + hr * 2.0f, hy, p);
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(x + hr * 2.0f, hy, hr * 0.42f, p);
                }
            }
        }
    }
}
