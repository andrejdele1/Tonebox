package com.example.tonebox;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

// a small burst of dots, used when you like a song
public class Burst extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float dens;
    float x, y, t = 1f;
    int color;
    ValueAnimator anim;

    public Burst(Context c) {
        super(c);
        dens = c.getResources().getDisplayMetrics().density;
    }

    public void fire(float cx, float cy, int col) {
        if (Skin.reduce()) return;
        x = cx;
        y = cy;
        color = col;
        if (anim != null) anim.cancel();
        t = 0f;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(520);
        anim.addUpdateListener(a -> {
            t = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.addListener(new AnimatorListenerAdapter() {
            public void onAnimationEnd(Animator a) {
                t = 1f;
                invalidate();
            }
        });
        anim.start();
    }

    protected void onDraw(Canvas cv) {
        if (t >= 1f) return;
        float e = 1f - (1f - t) * (1f - t);
        int a = (int) (255 * (1f - t));
        for (int i = 0; i < 10; i++) {
            double ang = i * Math.PI * 2 / 10 + 0.3;
            float dist = dens * (12 + 44 * e);
            float r = dens * (4f * (1f - t) + 1f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(((i % 2 == 0 ? color : 0xFFFFFFFF) & 0xFFFFFF) | (a << 24));
            cv.drawCircle(x + (float) Math.cos(ang) * dist, y + (float) Math.sin(ang) * dist, r, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * dens);
        p.setColor((color & 0xFFFFFF) | (((int) (a * 0.6f)) << 24));
        cv.drawCircle(x, y, dens * (10 + 30 * e), p);
    }
}
