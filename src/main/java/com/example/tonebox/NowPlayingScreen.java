package com.example.tonebox;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class NowPlayingScreen extends FrameLayout {
    final Context ctx;
    final Runnable onLike;
    final LibraryScreen.Host host;
    BgView bg;
    ImageView cover;
    TextView title, artist, cur, tot, sleepLabel;
    ImageButton heart, shuffleB, repeatB, play, sleepBtn, soundBtn;
    SeekBar seek;
    boolean dragging, lastFx;
    long shown = -1;
    String lastSleep = "?";
    final Runnable listener = this::refresh;
    final Runnable tick = new Runnable() {
        public void run() { update(); postDelayed(this, 500); }
    };

    int d(float v) { return UiUtil.dp(ctx, v); }

    public NowPlayingScreen(Context c, Runnable onLike, LibraryScreen.Host host) {
        super(c);
        ctx = c;
        this.onLike = onLike;
        this.host = host;
        setBackgroundColor(UiUtil.BG);
        setClickable(true);
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int p = d(24);
        int size = Math.min(dm.widthPixels - 2 * p, (int) (dm.heightPixels * 0.38f));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(p, d(8), p, d(12));

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton down = Icons.button(c, Icons.DOWN, 44, UiUtil.TEXT);
        down.setOnClickListener(x -> close());
        top.addView(down, new LinearLayout.LayoutParams(d(44), d(44)));
        TextView np = UiUtil.tv(c, "Now playing", 14, UiUtil.SUB, true);
        np.setPadding(d(8), 0, 0, 0);
        top.addView(np);
        top.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        ImageButton infoB = Icons.button(c, Icons.INFO, 44, UiUtil.TEXT);
        infoB.setOnClickListener(x -> {
            Track t = PlayerState.current();
            if (t != null) InfoSheet.open(ctx, t);
        });
        top.addView(infoB, new LinearLayout.LayoutParams(d(44), d(44)));
        ImageButton queueB = Icons.button(c, Icons.QUEUE, 44, UiUtil.TEXT);
        queueB.setOnClickListener(x -> QueueSheet.open(ctx));
        top.addView(queueB, new LinearLayout.LayoutParams(d(44), d(44)));
        col.addView(top);

        col.addView(spacer(c, 1f));
        cover = UiUtil.cover(c);
        UiUtil.clip(cover, false, d(16));
        cover.setElevation(d(14));
        cover.setOnLongClickListener(x -> {
            final Track t = PlayerState.current();
            if (t == null) return true;
            String k = CoverLoader.songKey(t);
            Sheet.menu(ctx, t.title,
                    new Sheet.Opt("Change picture", () -> this.host.pickImage(k)).icon(Icons.PALETTE),
                    new Sheet.Opt("Remove picture", () -> {
                        ImagePicks.remove(ctx, k);
                        CoverLoader.clear();
                        reset();
                    }).icon(Icons.CLOSE));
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
        title.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        title.setMarqueeRepeatLimit(-1);
        title.setSelected(true);
        artist.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        artist.setMarqueeRepeatLimit(-1);
        artist.setSelected(true);
        tc.addView(title);
        tc.addView(artist);
        tr.addView(tc, new LinearLayout.LayoutParams(0, -2, 1f));
        heart = Icons.button(c, Icons.HEART_O, 48, UiUtil.SUB);
        heart.setOnClickListener(x -> {
            Track t = PlayerState.current();
            if (t == null) return;
            MusicLibrary.toggleLike(t);
            refresh();
            if (MusicLibrary.isLiked(t)) Motion.pop(heart);
            if (this.onLike != null) this.onLike.run();
        });
        tr.addView(heart, new LinearLayout.LayoutParams(d(48), d(48)));
        col.addView(tr);

        seek = new SeekBar(c);
        seek.setProgressTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        seek.setThumbTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(UiUtil.LINE));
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
        sl.topMargin = d(8);
        col.addView(seek, sl);
        LinearLayout times = new LinearLayout(c);
        cur = UiUtil.tv(c, "0:00", 12, UiUtil.SUB, false);
        tot = UiUtil.tv(c, "0:00", 12, UiUtil.SUB, false);
        times.addView(cur, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(tot);
        col.addView(times);

        LinearLayout ctl = new LinearLayout(c);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        shuffleB = Icons.button(c, Icons.SHUFFLE, 48, UiUtil.SUB);
        shuffleB.setOnClickListener(x -> PlayerState.toggleShuffle());
        repeatB = Icons.button(c, Icons.REPEAT, 48, UiUtil.SUB);
        repeatB.setOnClickListener(x -> PlayerState.cycleRepeat());
        ImageButton prev = Icons.button(c, Icons.PREV, 56, UiUtil.TEXT);
        ImageButton next = Icons.button(c, Icons.NEXT, 56, UiUtil.TEXT);
        prev.setOnClickListener(x -> PlayerState.cmd(ctx, PlayerService.A_PREV));
        next.setOnClickListener(x -> PlayerState.cmd(ctx, PlayerService.A_NEXT));
        play = Icons.button(c, Icons.PLAY, 72, UiUtil.ON_ACCENT);
        play.setBackground(UiUtil.rounded(UiUtil.ACCENT, d(36)));
        play.setOnClickListener(x -> PlayerState.cmd(ctx, PlayerService.A_TOGGLE));
        Motion.press(play);
        ctl.addView(shuffleB, new LinearLayout.LayoutParams(0, d(48), 1f));
        ctl.addView(prev, new LinearLayout.LayoutParams(0, d(56), 1f));
        ctl.addView(play, new LinearLayout.LayoutParams(d(72), d(72)));
        ctl.addView(next, new LinearLayout.LayoutParams(0, d(56), 1f));
        ctl.addView(repeatB, new LinearLayout.LayoutParams(0, d(48), 1f));
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = d(8);
        col.addView(ctl, ll);

        LinearLayout ex = new LinearLayout(c);
        ex.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton b15 = Icons.button(c, Icons.BACK15, 52, UiUtil.TEXT);
        b15.setOnClickListener(x -> skipBy(-15000));
        ImageButton f15 = Icons.button(c, Icons.FWD15, 52, UiUtil.TEXT);
        f15.setOnClickListener(x -> skipBy(15000));
        LinearLayout sbox = new LinearLayout(c);
        sbox.setOrientation(LinearLayout.VERTICAL);
        sbox.setGravity(Gravity.CENTER_HORIZONTAL);
        sleepBtn = Icons.button(c, Icons.MOON, 40, UiUtil.SUB);
        sleepLabel = UiUtil.tv(c, "Sleep", 11, UiUtil.SUB, false);
        sleepLabel.setGravity(Gravity.CENTER);
        sbox.addView(sleepBtn, new LinearLayout.LayoutParams(d(40), d(36)));
        sbox.addView(sleepLabel);
        sbox.setOnClickListener(x -> SoundPanel.sleep(ctx));
        sleepBtn.setOnClickListener(x -> SoundPanel.sleep(ctx));
        soundBtn = Icons.button(c, Icons.SLIDERS, 44, UiUtil.SUB);
        soundBtn.setOnClickListener(x -> SoundPanel.sound(ctx));
        ex.addView(b15, new LinearLayout.LayoutParams(0, d(52), 1f));
        ex.addView(sbox, new LinearLayout.LayoutParams(0, -2, 1f));
        ex.addView(soundBtn, new LinearLayout.LayoutParams(0, d(44), 1f));
        ex.addView(f15, new LinearLayout.LayoutParams(0, d(52), 1f));
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
        el.topMargin = d(6);
        col.addView(ex, el);

        bg = new BgView(c);
        addView(bg, new FrameLayout.LayoutParams(-1, -1));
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

    public void open() {
        animate().cancel();
        setVisibility(VISIBLE);
        setTranslationY(getResources().getDisplayMetrics().heightPixels);
        animate().translationY(0).setDuration(260).start();
        reset();
    }

    public void close() {
        animate().cancel();
        animate().translationY(getResources().getDisplayMetrics().heightPixels).setDuration(220)
                .withEndAction(() -> {
                    setVisibility(GONE);
                    setTranslationY(0);
                    bg.setActive(false);
                }).start();
    }

    public boolean isOpen() { return getVisibility() == VISIBLE; }
    public void reset() { shown = -1; refresh(); }

    void skipBy(int ms) {
        Track t = PlayerState.current();
        if (t == null) return;
        int to = (int) Math.max(0, Math.min(t.durationMs - 1000, PlayerState.position() + ms));
        PlayerState.seek(to);
        seek.setProgress(to);
        cur.setText(UiUtil.time(to));
    }

    // the artist's picture (or the song's cover) for the "Artist" animated background
    void loadBgPic(final Track t) {
        final long id = t.id;
        CoverLoader.pool.execute(() -> {
            final Bitmap b = CoverLoader.get("artist:" + t.artist, t, 800);
            CoverLoader.main.post(() -> {
                if (shown == id) bg.setPicture(b);
            });
        });
    }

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
            if (Beat.mode == 3) loadBgPic(t);
            else bg.setPicture(null);
            final long id = t.id;
            CoverLoader.pool.execute(() -> {
                Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 900);
                final int col = Theme.tint(CoverLoader.dominant(b, t.album));
                CoverLoader.main.post(() -> {
                    if (shown == id) setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{col, UiUtil.BG}));
                });
            });
        }
        Icons.set(play, PlayerState.playing ? Icons.PAUSE : Icons.PLAY, UiUtil.ON_ACCENT);
        boolean liked = MusicLibrary.isLiked(t);
        Icons.set(heart, liked ? Icons.HEART : Icons.HEART_O, liked ? UiUtil.ACCENT : UiUtil.SUB);
        Icons.set(shuffleB, Icons.SHUFFLE, PlayerState.shuffle ? UiUtil.ACCENT : UiUtil.SUB);
        Icons.set(repeatB, PlayerState.repeat == 2 ? Icons.REPEAT1 : Icons.REPEAT, PlayerState.repeat > 0 ? UiUtil.ACCENT : UiUtil.SUB);
        float sc = PlayerState.playing ? 1f : 0.9f;
        cover.animate().scaleX(sc).scaleY(sc).setDuration(220).start();
        bg.setActive(isOpen() && PlayerState.playing);
    }

    void update() {
        String sl = SoundPanel.sleepLabel();
        String s = sl == null ? "Sleep" : sl.replace("Sleep: ", "");
        if (!s.equals(lastSleep)) {
            lastSleep = s;
            sleepLabel.setText(s);
            sleepLabel.setTextColor(sl == null ? UiUtil.SUB : UiUtil.ACCENT);
            Icons.set(sleepBtn, Icons.MOON, sl == null ? UiUtil.SUB : UiUtil.ACCENT);
        }
        boolean fx = PlayerState.virtOn || Math.abs(PlayerState.speed - 1f) > 0.01f;
        if (lastFx != fx) {
            lastFx = fx;
            Icons.set(soundBtn, Icons.SLIDERS, fx ? UiUtil.ACCENT : UiUtil.SUB);
        }
        if (dragging || PlayerState.current() == null) return;
        int pos = PlayerState.position();
        seek.setProgress(pos);
        cur.setText(UiUtil.time(pos));
    }
                    }
