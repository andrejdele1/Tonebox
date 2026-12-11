package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MiniPlayerView extends LinearLayout {
    static class Bar extends View {
        float f;
        final Paint p = new Paint();
        Bar(Context c) { super(c); }
        protected void onDraw(Canvas cv) {
            cv.drawColor(UiUtil.LINE);
            p.setColor(UiUtil.ACCENT);
            cv.drawRect(0, 0, getWidth() * f, getHeight(), p);
        }
    }

    final ImageView iv;
    final TextView title, artist;
    final ImageButton play, next;
    final Bar bar;
    final Glass.Bg glass;
    long tintFor = -1;
    final Runnable listener = this::refresh;
    final Runnable tick = new Runnable() {
        public void run() { updateBar(); postDelayed(this, 500); }
    };

    public MiniPlayerView(Context c, final Runnable onOpen) {
        super(c);
        setOrientation(VERTICAL);
        glass = new Glass.Bg(c);
        setBackground(glass);
        setVisibility(GONE);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiUtil.dp(c, 12), UiUtil.dp(c, 8), UiUtil.dp(c, 6), UiUtil.dp(c, 8));
        iv = UiUtil.cover(c);
        final ImageView cv = iv;
        UiUtil.clip(iv, false, UiUtil.dp(c, 6));
        row.addView(iv, new LayoutParams(UiUtil.dp(c, 44), UiUtil.dp(c, 44)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(VERTICAL);
        col.setPadding(UiUtil.dp(c, 12), 0, UiUtil.dp(c, 8), 0);
        title = UiUtil.tv(c, "", 15, UiUtil.TEXT, true);
        artist = UiUtil.tv(c, "", 13, UiUtil.SUB, false);
        col.addView(title);
        col.addView(artist);
        row.addView(col, new LayoutParams(0, -2, 1f));
        play = Icons.button(c, Icons.PLAY, 48, UiUtil.TEXT);
        row.addView(play, new LayoutParams(UiUtil.dp(c, 48), UiUtil.dp(c, 48)));
        play.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.cmd(getContext(), PlayerService.A_TOGGLE);
        });
        Motion.press(play);
        next = Icons.button(c, Icons.NEXT, 48, UiUtil.TEXT);
        row.addView(next, new LayoutParams(UiUtil.dp(c, 48), UiUtil.dp(c, 48)));
        next.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.cmd(getContext(), PlayerService.A_NEXT);
        });
        Motion.press(next);
        // the player screen grows out of this cover
        row.setOnClickListener(x -> {
            Motion.setPivot(cv);
            onOpen.run();
        });
        addView(row, new LayoutParams(-1, -2));
        bar = new Bar(c);
        addView(bar, new LayoutParams(-1, UiUtil.dp(c, 2)));
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        PlayerState.listeners.add(listener);
        refresh();
        post(tick);
    }

    protected void onDetachedFromWindow() {
        PlayerState.listeners.remove(listener);
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    void refresh() {
        final Track t = PlayerState.current();
        if (t == null) { setVisibility(GONE); return; }
        setVisibility(VISIBLE);
        title.setText(t.title);
        artist.setText(t.artistRaw);
        iv.setBackgroundColor(UiUtil.hashColor(t.album));
        CoverLoader.load(iv, CoverLoader.albumKey(t), t, 120);
        Icons.set(play, PlayerState.playing ? Icons.PAUSE : Icons.PLAY, UiUtil.TEXT);
        // the glass takes the color of the cover
        if (tintFor != t.id) {
            tintFor = t.id;
            final long id = t.id;
            CoverLoader.pool.execute(() -> {
                Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 120);
                final int col = CoverLoader.dominant(b, t.album);
                CoverLoader.main.post(() -> {
                    if (tintFor == id) glass.setTint(col);
                });
            });
        }
        updateBar();
    }

    void updateBar() {
        Track t = PlayerState.current();
        if (t == null || t.durationMs <= 0) return;
        bar.f = Math.min(1f, PlayerState.position() / (float) t.durationMs);
        bar.invalidate();
    }
}
