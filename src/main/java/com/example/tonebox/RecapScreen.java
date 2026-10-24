package com.example.tonebox;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import java.text.NumberFormat;
import java.util.*;

public class RecapScreen extends FrameLayout {
    static final long SLIDE_MS = 6500;

    static class Seg extends View {
        float f;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Seg(Context c) { super(c); }
        protected void onDraw(Canvas cv) {
            float h = getHeight();
            p.setColor(0x55FFFFFF);
            cv.drawRoundRect(new RectF(0, 0, getWidth(), h), h / 2, h / 2, p);
            p.setColor(0xFFFFFFFF);
            cv.drawRoundRect(new RectF(0, 0, getWidth() * f, h), h / 2, h / 2, p);
        }
    }

    static class Bars extends View {
        int[] vals = new int[0];
        String[] labels = new String[0];
        float prog;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bars(Context c) { super(c); }
        protected void onDraw(Canvas cv) {
            int n = vals.length;
            if (n == 0) return;
            float dens = getResources().getDisplayMetrics().density;
            int max = 1;
            for (int v : vals) max = Math.max(max, v);
            float w = getWidth(), h = getHeight() - 18 * dens;
            float slot = w / n, bw = slot * 0.62f;
            p.setTextSize(11 * dens);
            p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < n; i++) {
                float bh = Math.max(3 * dens, h * vals[i] / max * prog);
                float x = i * slot + (slot - bw) / 2;
                p.setColor(vals[i] == max ? 0xFFFFFFFF : 0x88FFFFFF);
                cv.drawRoundRect(new RectF(x, h - bh, x + bw, h), bw / 3, bw / 3, p);
                if (i < labels.length && labels[i] != null) {
                    p.setColor(0xCCFFFFFF);
                    cv.drawText(labels[i], i * slot + slot / 2, getHeight() - 3 * dens, p);
                }
            }
        }
    }

    Context ctx;
    List<RecapSlides.Slide> slides = new ArrayList<>();
    int idx = -1;
    FrameLayout stage;
    LinearLayout progress;
    Seg[] segs = new Seg[0];
    ValueAnimator fill, count, barAnim;
    final Handler handler = new Handler(Looper.getMainLooper());
    final Runnable auto = () -> { if (idx < slides.size() - 1) go(idx + 1); };

    int d(float v) { return UiUtil.dp(ctx, v); }

    public RecapScreen(Context c) {
        super(c);
        ctx = c;
        setBackgroundColor(0xFF000000);
        setClickable(true);
        stage = new FrameLayout(c);
        stage.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_UP) go(ev.getX() < v.getWidth() / 3f ? idx - 1 : idx + 1);
            return true;
        });
        addView(stage, new FrameLayout.LayoutParams(-1, -1));
        progress = new LinearLayout(c);
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-1, d(4));
        pl.setMargins(d(12), d(14), d(60), 0);
        addView(progress, pl);
        TextView close = UiUtil.tv(c, "\u2715", 22, 0xFFFFFFFF, true);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> close());
        FrameLayout.LayoutParams xl = new FrameLayout.LayoutParams(d(44), d(44));
        xl.gravity = Gravity.TOP | Gravity.END;
        xl.setMargins(0, d(4), d(6), 0);
        addView(close, xl);
    }

    public boolean isOpen() { return getVisibility() == VISIBLE; }

    public void close() {
        stopAnims();
        setVisibility(GONE);
    }

    protected void onDetachedFromWindow() {
        stopAnims();
        super.onDetachedFromWindow();
    }

    void stopAnims() {
        handler.removeCallbacks(auto);
        if (fill != null) fill.cancel();
        if (count != null) count.cancel();
        if (barAnim != null) barAnim.cancel();
    }

    public void show(Stats s) {
        slides = RecapSlides.build(s);
        progress.removeAllViews();
        segs = new Seg[slides.size()];
        for (int i = 0; i < segs.length; i++) {
            segs[i] = new Seg(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            lp.rightMargin = i < segs.length - 1 ? d(4) : 0;
            progress.addView(segs[i], lp);
        }
        setVisibility(VISIBLE);
        idx = -1;
        go(0);
    }

    void go(int i) {
        if (i >= slides.size()) { close(); return; }
        if (i < 0) i = 0;
        stopAnims();
        idx = i;
        for (int k = 0; k < segs.length; k++) {
            segs[k].f = k < i ? 1f : 0f;
            segs[k].invalidate();
        }
        render(slides.get(i), i);
        final Seg cur = segs[i];
        fill = ValueAnimator.ofFloat(0f, 1f);
        fill.setDuration(SLIDE_MS);
        fill.addUpdateListener(a -> {
            cur.f = (Float) a.getAnimatedValue();
            cur.invalidate();
        });
        fill.start();
        handler.postDelayed(auto, SLIDE_MS);
    }

    void addKid(LinearLayout col, List<View> kids, View v, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = d(top);
        col.addView(v, lp);
        kids.add(v);
    }

    void render(final RecapSlides.Slide s, final int my) {
        stage.removeAllViews();
        stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{s.c1, s.c2}));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
        col.setPadding(d(28), d(56), d(28), d(40));
        List<View> kids = new ArrayList<>();

        TextView kick = UiUtil.tv(ctx, s.kicker, 16, 0xCCFFFFFF, true);
        kick.setGravity(Gravity.CENTER);
        addKid(col, kids, kick, 0);

        if (s.picKey != null || s.picTrack != null) {
            ImageView iv = UiUtil.cover(ctx);
            iv.setBackgroundColor(UiUtil.hashColor(s.big));
            UiUtil.clip(iv, s.round, d(14));
            CoverLoader.load(iv, s.picKey, s.picTrack, 700);
            int size = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.6f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.topMargin = d(20);
            col.addView(iv, lp);
            kids.add(iv);
            final String key = s.picKey;
            CoverLoader.pool.execute(() -> {
                Bitmap bm = CoverLoader.get(key, s.picTrack, 300);
                if (bm == null) return;
                final int dc = CoverLoader.dominant(bm);
                CoverLoader.main.post(() -> {
                    if (idx == my) stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{dc, 0xFF050507}));
                });
            });
        }

        final TextView big = UiUtil.tv(ctx, s.big, s.big.length() > 14 ? 30 : 44, 0xFFFFFFFF, true);
        big.setSingleLine(false);
        big.setMaxLines(3);
        big.setGravity(Gravity.CENTER);
        addKid(col, kids, big, 20);

        TextView sub = UiUtil.tv(ctx, s.sub, 18, 0xDDFFFFFF, false);
        sub.setSingleLine(false);
        sub.setGravity(Gravity.CENTER);
        addKid(col, kids, sub, 6);

        for (String line : s.lines) {
            TextView t = UiUtil.tv(ctx, line, 17, 0xFFFFFFFF, false);
            t.setGravity(Gravity.CENTER);
            addKid(col, kids, t, 10);
        }

        final Bars bars = s.bars != null ? new Bars(ctx) : null;
        if (bars != null) {
            bars.vals = s.bars;
            bars.labels = s.barLabels == null ? new String[0] : s.barLabels;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, d(170));
            lp.topMargin = d(26);
            col.addView(bars, lp);
            kids.add(bars);
        }
        stage.addView(col, new FrameLayout.LayoutParams(-1, -1));

        for (int i = 0; i < kids.size(); i++) {
            View v = kids.get(i);
            v.setAlpha(0f);
            v.setTranslationY(d(36));
            v.animate().alpha(1f).translationY(0f).setStartDelay(120L * i).setDuration(520).start();
        }
        if (s.countTo >= 0) {
            count = ValueAnimator.ofInt(0, s.countTo);
            count.setDuration(1500);
            count.setStartDelay(300);
            count.addUpdateListener(a -> big.setText(NumberFormat.getIntegerInstance().format((Integer) a.getAnimatedValue())));
            count.start();
        }
        if (bars != null) {
            barAnim = ValueAnimator.ofFloat(0f, 1f);
            barAnim.setDuration(1100);
            barAnim.setStartDelay(500);
            barAnim.addUpdateListener(a -> {
                bars.prog = (Float) a.getAnimatedValue();
                bars.invalidate();
            });
            barAnim.start();
        }
    }
}
