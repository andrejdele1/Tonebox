package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.view.View;
import java.util.HashMap;

public class SceneView extends View implements SensorEventListener {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF rc = new RectF();
    final Matrix mx = new Matrix();
    final float dens;
    final HashMap<Integer, RadialGradient> glows = new HashMap<>();
    SensorManager sm;
    Sensor acc;
    Bitmap backdrop;
    int skin;
    boolean active, reg;
    float tx, ty, ox, oy, arm, lv, w, h;
    long now, lastNow;
    // animation clock: only moves while music plays, and runs faster on loud parts
    float phase;
    RadialGradient vig;
    float vigW, vigH;

    public SceneView(Context c) {
        super(c);
        dens = c.getResources().getDisplayMetrics().density;
        p.setFilterBitmap(true);
        sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        acc = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    public void setSkin(int s) {
        skin = s;
        arm = 0;
        syncSensor();
        invalidate();
    }

    // the person's own picture for this style (null = use the drawn scene)
    public void setBackdrop(Bitmap b) {
        backdrop = b;
        invalidate();
    }

    public void setActive(boolean a) {
        boolean was = active;
        active = a;
        syncSensor();
        if (a && !was) invalidate();
    }

    void syncSensor() {
        boolean want = isAttachedToWindow() && skin != 0 && active && !Skin.reduce() && acc != null;
        if (want && !reg) {
            sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI);
            reg = true;
        } else if (!want && reg) {
            sm.unregisterListener(this);
            reg = false;
        }
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        syncSensor();
    }

    protected void onDetachedFromWindow() {
        if (reg && sm != null) {
            sm.unregisterListener(this);
            reg = false;
        }
        super.onDetachedFromWindow();
    }

    public void onSensorChanged(SensorEvent e) {
        float nx = Math.max(-1f, Math.min(1f, -e.values[0] / 5f));
        float ny = Math.max(-1f, Math.min(1f, (e.values[2] - 4f) / 5f));
        tx += (nx - tx) * 0.12f;
        ty += (ny - ty) * 0.12f;
    }

    public void onAccuracyChanged(Sensor s, int a) { }

    // ---------- helpers ----------
    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    int al(int c, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (c & 0xFFFFFF);
    }

    float hh(int a, int b) {
        double s = Math.sin(a * 12.9898 + b * 78.233) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    float cx(int id) {
        float[] f = Skin.r(skin, id);
        return (f[0] + f[2] / 2f) * w;
    }

    float cy(int id) {
        float[] f = Skin.r(skin, id);
        return (f[1] + f[3] / 2f) * h;
    }

    float rw(int id) { return Skin.r(skin, id)[2] * w; }

    float rh(int id) { return Skin.r(skin, id)[3] * h; }

    float sq() { return Math.min(rw(Skin.COVER), rh(Skin.COVER)); }

    void glow(Canvas cv, float x, float y, float r, int color, int alpha) {
        int key = color | 0xFF000000;
        RadialGradient g = glows.get(key);
        if (g == null) {
            if (glows.size() > 24) glows.clear();
            g = new RadialGradient(0, 0, 1f, key, color & 0xFFFFFF, Shader.TileMode.CLAMP);
            glows.put(key, g);
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(g);
        p.setAlpha(Math.max(0, Math.min(255, alpha)));
        cv.save();
        cv.translate(x, y);
        cv.scale(r, r);
        cv.drawCircle(0, 0, 1f, p);
        cv.restore();
        p.setShader(null);
        p.setAlpha(255);
    }

    void fillGrad(Canvas cv, int top, int bot) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, top, bot, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    void rr(Canvas cv, float l, float t, float r, float b, float rad, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        rc.set(l, t, r, b);
        cv.drawRoundRect(rc, rad, rad, p);
    }

    void rs(Canvas cv, float l, float t, float r, float b, float rad, int color, float sw) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(color);
        rc.set(l, t, r, b);
        cv.drawRoundRect(rc, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
    }

    void circ(Canvas cv, float x, float y, float r, int fill, int stroke, float sw) {
        if (fill != 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            cv.drawCircle(x, y, r, p);
        }
        if (stroke != 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setColor(stroke);
            cv.drawCircle(x, y, r, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    // the person's picture, covering the screen, with a dark layer so the controls stay readable
    void drawBackdrop(Canvas cv) {
        float s = Math.max(w / backdrop.getWidth(), h / backdrop.getHeight()) * 1.1f;
        mx.reset();
        mx.postScale(s, s);
        mx.postTranslate((w - backdrop.getWidth() * s) / 2f + ox * 8f, (h - backdrop.getHeight() * s) / 2f + oy * 8f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setAlpha(255);
        cv.drawBitmap(backdrop, mx, p);
        p.setColor(0x9905040A);
        cv.drawRect(0, 0, w, h, p);
    }

    // ---------- drawing ----------
    protected void onDraw(Canvas cv) {
        if (skin == 0) return;
        w = getWidth();
        h = getHeight();
        boolean red = Skin.reduce();
        now = red ? 0 : SystemClock.uptimeMillis();
        lv = red ? 0.15f : Beat.level(now, active);
        long dt = (lastNow == 0 || now < lastNow) ? 0 : Math.min(100, now - lastNow);
        lastNow = now;
        if (active && !red) phase += dt * (1f + lv);
        ox = red ? 0 : tx * dens;
        oy = red ? 0 : ty * dens;
        if (skin == 1) roof(cv);
        else if (skin == 2) club(cv);
        else if (skin == 3) stage(cv);
        else alley(cv);
        vignette(cv);
        boolean busy = !red && (active || (skin == 2 && Math.abs((active ? 1f : 0f) - arm) > 0.01f));
        if (busy) postInvalidateDelayed(33);
    }

    void vignette(Canvas cv) {
        if (vig == null || vigW != w || vigH != h) {
            vig = new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.78f,
                    new int[]{0x00000000, 0x00000000, 0xB0000000}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            vigW = w;
            vigH = h;
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(vig);
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    // ===== 1: rooftop with the boombox =====
    void roof(Canvas cv) {
        int ac = UiUtil.ACCENT;
        if (backdrop != null) {
            drawBackdrop(cv);
        } else {
            fillGrad(cv, mix(0xFF05040A, ac, 0.22f), 0xFF0C0914);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 26; i++) {
                float sx = hh(i, 1) * w + ox * 2f;
                float sy = hh(i, 2) * h * 0.38f;
                int a = (int) (90 + 90 * Math.sin(now / 900.0 + i));
                p.setColor(al(0xFFFFFFFF, a));
                cv.drawCircle(sx, sy, (0.6f + hh(i, 3)) * dens, p);
            }
            glow(cv, w * 0.82f + ox * 3f, h * 0.12f, w * 0.35f, ac, 70);
            for (int layer = 0; layer < 3; layer++) skyline(cv, layer);
        }
        for (int i = 0; i < 7; i++) {
            float bx = w * (hh(i, 5) + 0.03f * (float) Math.sin(now / 4000.0 + i)) + ox * 14f;
            float by = h * (0.86f + 0.1f * hh(i, 6));
            float br = w * (0.05f + 0.05f * hh(i, 7)) * (1f + 0.25f * lv);
            glow(cv, bx, by, br, i % 2 == 0 ? ac : 0xFFFFC66B, 60);
        }
        boombox(cv);
    }

    void skyline(Canvas cv, int layer) {
        float baseY = h * (0.60f + 0.07f * layer);
        int col = mix(0xFF0C0914, UiUtil.ACCENT, 0.16f - 0.05f * layer);
        float x = -w * 0.1f + ox * (5 + 9 * layer);
        int i = 0;
        p.setStyle(Paint.Style.FILL);
        while (x < w * 1.1f) {
            float bw = w * (0.07f + 0.09f * hh(i, layer + 10));
            float bh = h * (0.10f + 0.16f * hh(i, layer + 20));
            p.setColor(col);
            cv.drawRect(x, baseY - bh, x + bw, h, p);
            if (layer > 0) {
                int cols = (int) (bw / (9 * dens));
                int rows = (int) (bh / (14 * dens));
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        if (hh(i * 31 + r, c + layer * 7) > 0.72f) {
                            p.setColor(al(0xFFFFD27F, (int) (150 + 60 * Math.sin(now / 1200.0 + r + c))));
                            float wx = x + 3 * dens + c * 9 * dens;
                            float wy = baseY - bh + 5 * dens + r * 14 * dens;
                            cv.drawRect(wx, wy, wx + 3 * dens, wy + 5 * dens, p);
                        }
                    }
                }
            }
            x += bw + w * 0.01f;
            i++;
        }
    }

    // the strip under the boombox: two spinning cassette reels and a VU meter
    void deckStrip(Canvas cv, float top) {
        int ac = UiUtil.ACCENT;
        float stripH = h - top;
        float cyy = top + stripH * 0.42f;
        float r = Math.min(stripH * 0.30f, w * 0.07f);
        float[] xs = {w * 0.22f, w * 0.78f};
        for (int k = 0; k < 2; k++) {
            float x = xs[k];
            circ(cv, x, cyy, r, 0xFF120D1A, al(ac, 150), 1.5f * dens);
            float a = (float) Math.toRadians(phase / 9f * (k == 0 ? 1f : 0.8f));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * dens);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFB9AECB);
            for (int s = 0; s < 3; s++) {
                float an = a + s * 2.0944f;
                cv.drawLine(x, cyy, x + (float) Math.cos(an) * r * 0.82f, cyy + (float) Math.sin(an) * r * 0.82f, p);
            }
            circ(cv, x, cyy, r * 0.22f, 0xFF3A3048, 0, 0);
        }
        float mxx = w * 0.5f;
        float my = cyy + r * 0.9f;
        float nr = r * 1.7f;
        rc.set(mxx - nr, my - nr, mxx + nr, my + nr);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * dens);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(al(0xFFFFFFFF, 70));
        cv.drawArc(rc, 200f, 140f, false, p);
        p.setColor(al(0xFFFF5C5C, 190));
        cv.drawArc(rc, 310f, 30f, false, p);
        float level = Math.min(1f, 0.08f + lv * 0.95f);
        float ang = (float) Math.toRadians(200f + 140f * level);
        p.setStrokeWidth(2.5f * dens);
        p.setColor(ac);
        cv.drawLine(mxx, my, mxx + (float) Math.cos(ang) * nr * 0.95f, my + (float) Math.sin(ang) * nr * 0.95f, p);
        circ(cv, mxx, my, 4 * dens, 0xFF3A3048, 0, 0);
        p.setStyle(Paint.Style.FILL);
    }

    void boombox(Canvas cv) {
        int ac = UiUtil.ACCENT;
        float bt = h * 0.115f, bb = h * 0.905f, bl = w * 0.04f, br = w * 0.96f;
        rr(cv, 0, bb, w, h, 0, 0xFF0A0710);
        rr(cv, 0, bb, w, bb + 2 * dens, 0, al(ac, 120));
        deckStrip(cv, bb);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7 * dens);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF3A3048);
        path.reset();
        path.moveTo(w * 0.27f, bt + 3 * dens);
        path.lineTo(w * 0.27f, h * 0.088f);
        path.lineTo(w * 0.73f, h * 0.088f);
        path.lineTo(w * 0.73f, bt + 3 * dens);
        cv.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        rr(cv, bl, bt, br, bb, 16 * dens, 0xEB1C1626);
        rs(cv, bl, bt, br, bb, 16 * dens, al(ac, 90), 1.5f * dens);
        float ccx = cx(Skin.COVER), ccy = cy(Skin.COVER), sq = sq();
        rr(cv, ccx - sq * 0.62f, ccy - sq * 0.56f, ccx + sq * 0.62f, ccy + sq * 0.56f, 8 * dens, 0xFF0F0B15);
        rs(cv, ccx - sq * 0.62f, ccy - sq * 0.56f, ccx + sq * 0.62f, ccy + sq * 0.56f, 8 * dens, al(ac, 160), 1.2f * dens);
        glow(cv, ccx, ccy, sq * 0.85f, ac, (int) (40 + 70 * lv));
        for (int k = 0; k < 2; k++) {
            int id = k == 0 ? Skin.SHUF : Skin.REP;
            float sx = cx(id), sy = cy(id), r = w * 0.18f;
            glow(cv, sx, sy, r * 1.5f, ac, (int) (25 + 90 * lv));
            circ(cv, sx, sy, r, 0xFF120D1A, 0xFF4A3D5E, 2 * dens);
            circ(cv, sx, sy, r * (0.70f + 0.05f * lv), al(ac, 70 + (int) (70 * lv)), al(ac, 200), 1.5f * dens);
            circ(cv, sx, sy, r * 0.30f, 0xFF0F0B15, 0, 0);
        }
        int[] pads = {Skin.SOUND, Skin.SLEEP};
        for (int id : pads) circ(cv, cx(id), cy(id), w * 0.065f, 0xFF2A2238, al(ac, 150), 1.2f * dens);
        int[] keys = {Skin.B15, Skin.PREV, Skin.PLAY, Skin.NEXT, Skin.F15};
        for (int id : keys) {
            float[] f = Skin.r(skin, id);
            float l = f[0] * w, t = f[1] * h, r2 = (f[0] + f[2]) * w, b = (f[1] + f[3]) * h;
            if (id == Skin.PLAY) {
                rr(cv, l, t, r2, b + 3 * dens, 10 * dens, 0xFF2A2238);
            } else {
                rr(cv, l, t + 3 * dens, r2, b + 4 * dens, 6 * dens, 0xFF8F86A3);
                rr(cv, l, t, r2, b, 6 * dens, 0xFFE9E4F2);
            }
        }
    }

    // ===== 2: club with the DJ deck =====
    void club(Canvas cv) {
        int ac = UiUtil.ACCENT;
        if (backdrop != null) drawBackdrop(cv);
        else fillGrad(cv, 0xFF07050C, mix(0xFF0C0814, ac, 0.14f));
        glow(cv, w * 0.5f + ox * 4f, h * 0.28f, w * 0.85f, ac, (int) (34 + 40 * lv));
        float gx = w * (0.5f + 0.35f * (float) Math.sin(now / 3100.0));
        glow(cv, gx, h * 0.52f, w * 0.4f, ac, (int) (26 + 30 * lv));
        glow(cv, w - gx, h * 0.52f, w * 0.35f, 0xFF5CE1E6, (int) (20 + 26 * lv));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * dens);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 6; i++) {
            boolean left = i % 2 == 0;
            float x0 = (left ? w * 0.06f : w * 0.94f) + ox * 6f;
            float ang = (float) Math.sin(now / 2300.0 + i * 1.3) * 0.5f + (left ? 0.3f : -0.3f);
            float x1 = x0 + (float) Math.tan(ang) * h * 0.47f;
            p.setColor(al(left ? ac : 0xFF5CE1E6, (int) (50 + 80 * lv)));
            cv.drawLine(x0, 0, x1, h * 0.47f, p);
        }
        p.setStyle(Paint.Style.FILL);
        rr(cv, w * 0.04f, h * 0.075f, w * 0.96f, h * 0.465f, 16 * dens, 0xE61C1626);
        rs(cv, w * 0.04f, h * 0.075f, w * 0.96f, h * 0.465f, 16 * dens, al(ac, 90), 1.5f * dens);
        float pcx = cx(Skin.COVER), pcy = cy(Skin.COVER), pr = w * 0.40f;
        circ(cv, pcx, pcy, pr, 0xFF120D1A, 0xFF3A3048, 2 * dens);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1 * dens);
        for (int k = 0; k < 7; k++) {
            p.setColor(al(0xFFFFFFFF, 12 + (k % 2) * 6));
            cv.drawCircle(pcx, pcy, pr * (0.93f - k * 0.06f), p);
        }
        rc.set(pcx - pr * 0.88f, pcy - pr * 0.88f, pcx + pr * 0.88f, pcy + pr * 0.88f);
        p.setStrokeWidth(10 * dens);
        p.setColor(al(0xFFFFFFFF, 22));
        float a0 = (phase / 18f) % 360f;
        cv.drawArc(rc, a0, 34f, false, p);
        cv.drawArc(rc, a0 + 180f, 34f, false, p);
        // a small marker that spins on the platter edge
        float ma = (float) Math.toRadians(a0 + 90f);
        circ(cv, pcx + (float) Math.cos(ma) * pr * 0.97f, pcy + (float) Math.sin(ma) * pr * 0.97f, 3.5f * dens, al(ac, 230), 0, 0);
        glow(cv, pcx, pcy, pr * 0.6f, ac, (int) (30 + 60 * lv));
        float target = active ? 1f : 0f;
        if (Skin.reduce()) arm = target;
        else arm += (target - arm) * 0.10f;
        float px0 = w * 0.88f + ox * 3f, py0 = h * 0.10f;
        float restX = w * 0.93f, restY = h * 0.30f;
        float playX = pcx + pr * 0.52f, playY = pcy - pr * 0.30f;
        float ex = restX + (playX - restX) * arm;
        float ey = restY + (playY - restY) * arm;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4 * dens);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFFB9AECB);
        cv.drawLine(px0, py0, ex, ey, p);
        circ(cv, px0, py0, 9 * dens, 0xFF3A3048, al(ac, 200), 1.5f * dens);
        circ(cv, ex, ey, 4 * dens, ac, 0, 0);
        rr(cv, w * 0.04f, h * 0.655f, w * 0.96f, h * 0.885f, 14 * dens, 0xE61C1626);
        rs(cv, w * 0.04f, h * 0.655f, w * 0.96f, h * 0.885f, 14 * dens, al(ac, 90), 1.5f * dens);
        for (int k = 0; k < 3; k++) {
            float sx = w * (0.47f + 0.03f * k);
            rr(cv, sx - 1.5f * dens, h * 0.665f, sx + 1.5f * dens, h * 0.75f, 2 * dens, 0xFF2A2238);
            float hy = h * (0.67f + 0.07f * (0.5f + 0.5f * (float) Math.sin(phase / 400.0 + k * 2.0)) * (0.4f + lv));
            rr(cv, sx - 6 * dens, hy, sx + 6 * dens, hy + 6 * dens, 2 * dens, al(ac, 220));
        }
        int[] pads = {Skin.SHUF, Skin.PREV, Skin.NEXT, Skin.REP};
        for (int id : pads) circ(cv, cx(id), cy(id), Math.min(rw(id), rh(id)) * 0.55f, 0xFF2A2238, 0, 0);
        glow(cv, cx(Skin.PLAY), cy(Skin.PLAY), w * 0.2f, ac, (int) (60 + 80 * lv));
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 24; i++) {
            float v = 0.5f + 0.5f * (float) Math.sin(phase / 260.0 + i * 0.7 + hh(i, 2) * 6);
            float bh = h * 0.06f * (0.2f + 0.8f * v * (0.4f + lv));
            float bx = w * (0.04f + 0.92f * i / 24f);
            rr(cv, bx, h * 0.985f - bh, bx + w * 0.025f, h * 0.985f, 2 * dens, al(ac, 130));
        }
    }

    // ===== 3: stage =====
    void stage(Canvas cv) {
        int ac = UiUtil.ACCENT;
        if (backdrop != null) drawBackdrop(cv);
        else fillGrad(cv, 0xFF05040A, mix(0xFF0A0710, ac, 0.12f));
        glow(cv, w * 0.5f, h * 0.30f, w * 0.9f, ac, (int) (30 + 30 * lv));
        p.setStyle(Paint.Style.FILL);
        // the spotlights sweep faster on loud parts (phase runs faster with the beat)
        for (int i = 0; i < 4; i++) {
            float x0 = w * (i < 2 ? 0.05f + 0.25f * i : 0.70f + 0.25f * (i - 2)) + ox * 6f;
            float sw = (float) Math.sin(phase / 1700.0 + i * 1.9) * w * 0.18f;
            float tx2 = w * (0.25f + 0.17f * i) + sw + ox * 10f;
            path.reset();
            path.moveTo(x0 - 5 * dens, 0);
            path.lineTo(x0 + 5 * dens, 0);
            path.lineTo(tx2 + w * 0.09f, h * 0.50f);
            path.lineTo(tx2 - w * 0.09f, h * 0.50f);
            path.close();
            p.setColor(al(i % 2 == 0 ? ac : 0xFF5CE1E6, (int) (24 + 44 * lv)));
            cv.drawPath(path, p);
        }
        rr(cv, w * 0.06f, h * 0.085f, w * 0.94f, h * 0.41f, 10 * dens, 0xFF0D0912);
        glow(cv, cx(Skin.COVER), cy(Skin.COVER), w * 0.5f, ac, (int) (40 + 70 * lv));
        p.setStyle(Paint.Style.FILL);
        p.setColor(al(0xFFFFFFFF, 10));
        for (float y = h * 0.09f; y < h * 0.405f; y += 6 * dens) cv.drawRect(w * 0.065f, y, w * 0.935f, y + dens, p);
        rs(cv, w * 0.06f, h * 0.085f, w * 0.94f, h * 0.41f, 10 * dens, al(ac, 180), 1.5f * dens);
        for (int row = 0; row < 2; row++) {
            int n = row == 0 ? 9 : 7;
            float hr = w * (row == 0 ? 0.042f : 0.06f);
            float baseY = h * (row == 0 ? 0.50f : 0.565f) + oy * (row == 0 ? 3f : 7f);
            int col = (mix(0xFF000000, ac, row == 0 ? 0.14f : 0.06f) & 0xFFFFFF) | 0xE6000000;
            for (int i = 0; i < n; i++) {
                float x = w * (i + 0.5f + (row == 0 ? 0f : 0.4f)) / n + ox * (row == 0 ? 4f : 9f);
                float ph = i * 1.7f + row * 0.9f;
                float bob = -(float) Math.abs(Math.sin(phase / 260.0 + ph)) * hr * (0.2f + 0.8f * lv);
                float cyh = baseY + bob;
                p.setStyle(Paint.Style.FILL);
                p.setColor(col);
                rc.set(x - hr * 1.5f, cyh + hr * 0.9f, x + hr * 1.5f, h * 0.62f);
                cv.drawRoundRect(rc, hr, hr, p);
                cv.drawCircle(x, cyh, hr, p);
                if ((i + row) % 3 == 0) {
                    float up = (float) (0.6 + 0.4 * Math.sin(phase / 220.0 + ph));
                    float hy = cyh - hr * (1.1f + 1.5f * up);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(hr * 0.5f);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setColor(col);
                    cv.drawLine(x + hr * 1.1f, cyh + hr * 1.2f, x + hr * 1.9f, hy, p);
                    float pw = hr * 0.8f, pht = hr * 1.35f;
                    float pxx = x + hr * 1.9f - pw / 2f, pyy = hy - pht;
                    // the phone screens flicker now and then
                    float fl = hh((int) (phase / 220f) + i, row * 7 + 3) > 0.9f ? 0.3f : 1f;
                    glow(cv, x + hr * 1.9f, pyy + pht / 2f, hr * 3.2f, 0xFF9CCBFF,
                            (int) ((70 + 50 * Math.sin(phase / 300.0 + ph)) * fl));
                    rr(cv, pxx, pyy, pxx + pw, pyy + pht, 2 * dens, 0xFF1A1424);
                    rr(cv, pxx + dens, pyy + dens, pxx + pw - dens, pyy + pht - dens, 1.5f * dens,
                            al(mix(0xFFFFFFFF, ac, 0.25f), (int) (235 * (0.5f + 0.5f * fl))));
                }
            }
        }
        // frosted glass control panel: see-through, with a soft light edge on top
        rr(cv, w * 0.04f, h * 0.60f, w * 0.96f, h * 0.915f, 14 * dens, 0xB31C1626);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, h * 0.60f, 0, h * 0.70f, 0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        rc.set(w * 0.04f, h * 0.60f, w * 0.96f, h * 0.70f);
        cv.drawRoundRect(rc, 14 * dens, 14 * dens, p);
        p.setShader(null);
        rs(cv, w * 0.04f, h * 0.60f, w * 0.96f, h * 0.915f, 14 * dens, al(0xFFFFFFFF, 60), 1.2f * dens);
        int[] pads = {Skin.SHUF, Skin.PREV, Skin.NEXT, Skin.REP};
        for (int id : pads) circ(cv, cx(id), cy(id), Math.min(rw(id), rh(id)) * 0.55f, 0xFF2A2238, 0, 0);
        glow(cv, cx(Skin.PLAY), cy(Skin.PLAY), w * 0.2f, ac, (int) (60 + 80 * lv));
        glow(cv, w * 0.5f, h * 1.0f, w * 0.7f, ac, (int) (30 + 40 * lv));
    }

    // ===== 4: graffiti wall in a night alley =====
    void alley(Canvas cv) {
        int ac = UiUtil.ACCENT;
        int base = mix(0xFF181019, ac, 0.10f);
        p.setStyle(Paint.Style.FILL);
        if (backdrop != null) {
            drawBackdrop(cv);
        } else {
            p.setColor(base);
            cv.drawRect(0, 0, w, h, p);
            float bh = 20 * dens, bw = 50 * dens;
            int rows = (int) (h / bh) + 1;
            int cols = (int) (w / bw) + 3;
            for (int r = 0; r < rows; r++) {
                float off = (r % 2 == 0 ? 0 : -bw / 2f) + ox * 3f;
                for (int c = 0; c < cols; c++) {
                    float x = off + c * bw;
                    p.setColor(mix(base, 0xFF3A2A3E, hh(r, c) * 0.35f));
                    cv.drawRect(x + dens, r * bh + dens, x + bw - dens, (r + 1) * bh - dens, p);
                }
            }
        }
        glow(cv, w * 0.2f, h * 0.88f, w * 0.5f, 0xFFFF5FA2, 34);
        glow(cv, w * 0.85f, h * 0.60f, w * 0.45f, 0xFF5CE1E6, 28);
        // the streetlamp hangs between the title and the info button
        float lx = w * 0.64f + ox * 6f, ly = h * 0.04f;
        float flick = 0.8f + 0.2f * (float) Math.sin(now / 70.0) * (hh((int) (now / 400), 9) > 0.85f ? 0.5f : 1f);
        path.reset();
        path.moveTo(lx - 6 * dens, ly + 8 * dens);
        path.lineTo(lx + 6 * dens, ly + 8 * dens);
        path.lineTo(lx + w * 0.40f, h * 0.46f);
        path.lineTo(lx - w * 0.40f, h * 0.46f);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(al(0xFFFFC66B, (int) (24 * flick)));
        cv.drawPath(path, p);
        glow(cv, lx, ly + 10 * dens, w * 0.45f, 0xFFFFC66B, (int) (110 * flick));
        rr(cv, lx - 12 * dens, ly - 4 * dens, lx + 12 * dens, ly + 8 * dens, 5 * dens, 0xFF0A0710);
        float ccx = cx(Skin.COVER), ccy = cy(Skin.COVER), half = sq() * 0.58f;
        cv.save();
        cv.rotate(-3f, ccx, ccy);
        rr(cv, ccx - half + 3 * dens, ccy - half + 5 * dens, ccx + half + 3 * dens, ccy + half + 5 * dens, 3 * dens, 0x66000000);
        rr(cv, ccx - half, ccy - half, ccx + half, ccy + half, 3 * dens, 0xFFF1ECE4);
        rr(cv, ccx - 18 * dens, ccy - half - 6 * dens, ccx + 18 * dens, ccy - half + 8 * dens, 2 * dens, al(0xFFFFD84D, 200));
        cv.restore();
        int[] ids = {Skin.SHUF, Skin.PREV, Skin.NEXT, Skin.REP};
        for (int id : ids) {
            int col;
            if (id == Skin.SHUF) col = PlayerState.shuffle ? ac : 0xFFFFD84D;
            else if (id == Skin.REP) col = PlayerState.repeat > 0 ? ac : 0xFFFFD84D;
            else if (id == Skin.PREV) col = 0xFFFF5FA2;
            else col = 0xFF5CE1E6;
            float rad = Math.min(rw(id), rh(id)) * 0.55f;
            // a spray-paint drip slowly runs down from each button
            float t = ((phase / 5200f) + hh(id, 3)) % 1f;
            float len = h * 0.03f * Math.min(1f, t * 1.5f);
            int da = (int) (230 * (1f - Math.max(0f, (t - 0.72f) / 0.28f)));
            float dx = cx(id) + (hh(id, 5) - 0.5f) * rad;
            float dy0 = cy(id) + rad * 0.85f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * dens);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(al(col, da));
            cv.drawLine(dx, dy0, dx, dy0 + len, p);
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(dx, dy0 + len, 3 * dens, p);
            circ(cv, cx(id), cy(id), rad, col, al(0xFFFFFFFF, 200), 2 * dens);
        }
        glow(cv, cx(Skin.PLAY), cy(Skin.PLAY), w * 0.2f, ac, (int) (60 + 80 * lv));
        rr(cv, 0, h * 0.92f, w, h, 0, al(0xFF05040A, 170));
        glow(cv, w * 0.5f, h * 0.96f, w * 0.4f, 0xFFFFC66B, 40);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * dens);
        for (int k = 0; k < 3; k++) {
            float ph = ((now % 3000L) / 3000f + k / 3f) % 1f;
            p.setColor(al(0xFFFFFFFF, (int) (60 * (1f - ph))));
            rc.set(w * 0.5f - w * 0.25f * ph, h * 0.96f - h * 0.012f * ph, w * 0.5f + w * 0.25f * ph, h * 0.96f + h * 0.012f * ph);
            cv.drawOval(rc, p);
        }
        p.setStyle(Paint.Style.FILL);
    }
}
