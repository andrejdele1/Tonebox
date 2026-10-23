package com.example.tonebox;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class NowPlayingScreen extends FrameLayout {
    final Context ctx;
    final Runnable onLike;
    final LibraryScreen.Host host;
    ImageView cover;
    TextView title, artist, cur, tot, heart, shuffleB, repeatB, sleepB, soundB;
    SeekBar seek;
    ImageButton play;
    boolean dragging;
    long shown = -1;
    final Runnable listener = this::refresh;
    final Runnable tick = new Runnable() {
        public void run() { update(); postDelayed(this, 500); }
    };

    public NowPlayingScreen(Context c, Runnable onLike, LibraryScreen.Host host) {
        super(c);
        ctx = c;
        this.onLike = onLike;
        this.host = host;
        setBackgroundColor(UiUtil.BG);
        setClickable(true);
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int p = UiUtil.dp(c, 24);
        int size = Math.min(dm.widthPixels - 2 * p, (int) (dm.heightPixels * 0.40f));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(p, UiUtil.dp(c, 12), p, UiUtil.dp(c, 16));

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = UiUtil.tv(c, "\u25BE", 30, UiUtil.TEXT, true);
        close.setPadding(0, 0, UiUtil.dp(c, 20), 0);
        close.setOnClickListener(x -> close());
        top.addView(close);
        top.addView(UiUtil.tv(c, "Now playing", 14, UiUtil.SUB, true));
        col.addView(top);

        col.addView(spacer(c, 1f));
        cover = UiUtil.cover(c);
        UiUtil.clip(cover, false, UiUtil.dp(c, 16));
        cover.setOnLongClickListener(x -> {
            final Track t = PlayerState.current();
            if (t == null) return true;
            new AlertDialog.Builder(ctx).setTitle(t.title)
                    .setItems(new String[]{"Change picture", "Remove picture"}, (d, w) -> {
                        String k = CoverLoader.songKey(t);
                        if (w == 0) this.host.pickImage(k);
                        else {
                            ImagePicks.remove(ctx, k);
                            CoverLoader.clear();
                            reset();
                        }
                    }).show();
            return true;
        });
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(size, size);
        cl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(cover, cl);
        col.addView(spacer(c, 1f));

        LinearLayout tr = new LinearLayout(c);
        tr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tc = new LinearLayout(c);
        tc.setOrientation(LinearLayout.VERTICAL);
        title = UiUtil.tv(c, "", 22, UiUtil.TEXT, true);
        artist = UiUtil.tv(c, "", 15, UiUtil.SUB, false);
        tc.addView(title);
        tc.addView(artist);
        tr.addView(tc, new LinearLayout.LayoutParams(0, -2, 1f));
        heart = UiUtil.tv(c, "\u2661", 28, UiUtil.SUB, true);
        heart.setPadding(UiUtil.dp(c, 12), 0, 0, 0);
        heart.setOnClickListener(x -> {
            Track t = PlayerState.current();
            if (t == null) return;
            MusicLibrary.toggleLike(t);
            refresh();
            if (this.onLike != null) this.onLike.run();
        });
        tr.addView(heart);
        col.addView(tr);

        seek = new SeekBar(c);
        seek.setProgressTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        seek.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int pr, boolean user) {
                if (user) cur.setText(UiUtil.time(pr));
            }
            public void onStartTrackingTouch(SeekBar s) { dragging = true; }
            public void onStopTrackingTouch(SeekBar s) {
                dragging = false;
                PlayerState.seek(s.getProgress());
            }
        });
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = UiUtil.dp(c, 12);
        col.addView(seek, sl);
        LinearLayout times = new LinearLayout(c);
        cur = UiUtil.tv(c, "0:00", 12, UiUtil.SUB, false);
        tot = UiUtil.tv(c, "0:00", 12, UiUtil.SUB, false);
        times.addView(cur, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(tot);
        col.addView(times);

        LinearLayout ctl = new LinearLayout(c);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        shuffleB = UiUtil.tv(c, "Shuffle", 13, UiUtil.SUB, true);
        shuffleB.setGravity(Gravity.CENTER);
        shuffleB.setOnClickListener(x -> PlayerState.toggleShuffle());
        repeatB = UiUtil.tv(c, "Repeat", 13, UiUtil.SUB, true);
        repeatB.setGravity(Gravity.CENTER);
        repeatB.setOnClickListener(x -> PlayerState.cycleRepeat());
        ImageButton prev = UiUtil.icon(c, android.R.drawable.ic_media_previous, 56);
        ImageButton next = UiUtil.icon(c, android.R.drawable.ic_media_next, 56);
        prev.setOnClickListener(x -> PlayerState.cmd(ctx, PlayerService.A_PREV));
        next.setOnClickListener(x -> PlayerState.cmd(ctx, PlayerService.A_NEXT));
        play = UiUtil.icon(c, android.R.drawable.ic_media_play, 72);
        play.setBackground(UiUtil.rounded(0xFFFFFFFF, UiUtil.dp(c, 36)));
        play.setColorFilter(0xFF000000);
        play.setOnClickListener(x -> PlayerState.cmd(ctx, PlayerService.A_TOGGLE));
        ctl.addView(shuffleB, new LinearLayout.LayoutParams(0, -2, 1f));
        ctl.addView(prev, new LinearLayout.LayoutParams(0, UiUtil.dp(c, 56), 1f));
        ctl.addView(play, new LinearLayout.LayoutParams(UiUtil.dp(c, 72), UiUtil.dp(c, 72)));
        ctl.addView(next, new LinearLayout.LayoutParams(0, UiUtil.dp(c, 56), 1f));
        ctl.addView(repeatB, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = UiUtil.dp(c, 12);
        col.addView(ctl, ll);

        LinearLayout ex = new LinearLayout(c);
        ex.setGravity(Gravity.CENTER_VERTICAL);
        sleepB = UiUtil.tv(c, "Sleep timer", 14, UiUtil.SUB, true);
        sleepB.setGravity(Gravity.CENTER);
        sleepB.setPadding(0, UiUtil.dp(c, 12), 0, UiUtil.dp(c, 6));
        sleepB.setOnClickListener(x -> SoundPanel.sleep(ctx));
        soundB = UiUtil.tv(c, "Sound", 14, UiUtil.SUB, true);
        soundB.setGravity(Gravity.CENTER);
        soundB.setPadding(0, UiUtil.dp(c, 12), 0, UiUtil.dp(c, 6));
        soundB.setOnClickListener(x -> SoundPanel.sound(ctx));
        ex.addView(sleepB, new LinearLayout.LayoutParams(0, -2, 1f));
        ex.addView(soundB, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(ex, new LinearLayout.LayoutParams(-1, -2));

        addView(col, new FrameLayout.LayoutParams(-1, -1));
    }

    View spacer(Context c, float w) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, 0, w));
        return v;
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        PlayerState.listeners.add(listener);
        post(tick);
    }

    protected void onDetachedFromWindow() {
        PlayerState.listeners.remove(listener);
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    public void open() { setVisibility(VISIBLE); reset(); }
    public void close() { setVisibility(GONE); }
    public boolean isOpen() { return getVisibility() == VISIBLE; }
    public void reset() { shown = -1; refresh(); }

    void refresh() {
        final Track t = PlayerState.current();
        if (t == null) return;
        if (shown != t.id) {
            shown = t.id;
            title.setText(t.title);
            artist.setText(t.artistRaw);
            seek.setMax((int) Math.max(1, t.durationMs));
            tot.setText(UiUtil.time(t.durationMs));
            cover.setBackgroundColor(UiUtil.hashColor(t.album));
            CoverLoader.load(cover, CoverLoader.albumKey(t), t, 900);
            final long id = t.id;
            CoverLoader.pool.execute(() -> {
                Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 900);
                final int col = CoverLoader.dominant(b);
                CoverLoader.main.post(() -> {
                    if (shown == id) setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{col, UiUtil.BG}));
                });
            });
        }
        play.setImageResource(PlayerState.playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
        boolean liked = MusicLibrary.isLiked(t);
        heart.setText(liked ? "\u2665" : "\u2661");
        heart.setTextColor(liked ? UiUtil.ACCENT : UiUtil.SUB);
        shuffleB.setTextColor(PlayerState.shuffle ? UiUtil.ACCENT : UiUtil.SUB);
        repeatB.setTextColor(PlayerState.repeat > 0 ? UiUtil.ACCENT : UiUtil.SUB);
        repeatB.setText(PlayerState.repeat == 2 ? "Repeat 1" : "Repeat");
    }

    void update() {
        String sl = SoundPanel.sleepLabel();
        sleepB.setText(sl == null ? "Sleep timer" : sl);
        sleepB.setTextColor(sl == null ? UiUtil.SUB : UiUtil.ACCENT);
        soundB.setTextColor(PlayerState.virtOn ? UiUtil.ACCENT : UiUtil.SUB);
        if (dragging || PlayerState.current() == null) return;
        int pos = PlayerState.position();
        seek.setProgress(pos);
        cur.setText(UiUtil.time(pos));
    }
                              }
