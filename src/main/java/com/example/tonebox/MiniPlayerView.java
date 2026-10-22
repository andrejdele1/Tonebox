package com.example.tonebox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MiniPlayerView extends LinearLayout {
    static class Bar extends View {
        float f;
        final Paint p = new Paint();
        Bar(Context c) { super(c); p.setColor(UiUtil.ACCENT); }
        protected void onDraw(Canvas cv) {
            cv.drawColor(0xFF34343C);
            cv.drawRect(0, 0, getWidth() * f, getHeight(), p);
        }
    }

    final ImageView iv;
    final TextView title, artist;
    final ImageButton play;
    final Bar bar;
    final Runnable listener = this::refresh;
    final Runnable tick = new Runnable() {
        public void run() { updateBar(); postDelayed(this, 500); }
    };

    public MiniPlayerView(Context c, final Runnable onOpen) {
        super(c);
        setOrientation(VERTICAL);
        setBackgroundColor(UiUtil.CARD);
        setVisibility(GONE);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiUtil.dp(c, 12), UiUtil.dp(c, 8), UiUtil.dp(c, 8), UiUtil.dp(c, 8));
        iv = UiUtil.cover(c);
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
        play = UiUtil.icon(c, android.R.drawable.ic_media_play, 48);
        row.addView(play, new LayoutParams(UiUtil.dp(c, 48), UiUtil.dp(c, 48)));
        play.setOnClickListener(x -> PlayerState.cmd(getContext(), PlayerService.A_TOGGLE));
        row.setOnClickListener(x -> onOpen.run());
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
        Track t = PlayerState.current();
        if (t == null) { setVisibility(GONE); return; }
        setVisibility(VISIBLE);
        title.setText(t.title);
        artist.setText(t.artistRaw);
        iv.setBackgroundColor(UiUtil.hashColor(t.album));
        CoverLoader.load(iv, CoverLoader.albumKey(t), t, 120);
        play.setImageResource(PlayerState.playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
        updateBar();
    }

    void updateBar() {
        Track t = PlayerState.current();
        if (t == null || t.durationMs <= 0) return;
        bar.f = Math.min(1f, PlayerState.position() / (float) t.durationMs);
        bar.invalidate();
    }
}
