package com.example.tonebox;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.*;

public class NowPlayingScreen extends FrameLayout {
    final Context ctx;
    final Runnable onLike;
    final LibraryScreen.Host host;
    BgView bg;
    SceneView scene;
    SkinLayout skinLay;
    Grain grain;
    Burst burst;
    LinearLayout classicCol, sbox;
    View[] all;
    ImageView cover;
    TextView title, artist, cur, tot, sleepLabel, npLabel;
    ImageButton heart, shuffleB, repeatB, play, sleepBtn, soundBtn, down, infoB, queueB, prev, next, b15, f15;
    WaveSeek seek;
    boolean dragging, lastFx;
    long shown = -1;
    long bgStamp = -2;
    int applied = -1;
    int bgSkin = -1;
    int lastPlay = -1;
    String lastSleep = "?";
    ObjectAnimator spin;
    final Runnable listener = this::refresh;
    final Runnable tick = new Runnable() {
        public void run() { update(); postDelayed(this, 500); }
    };

    int d(float v) { return UiUtil.dp(ctx, v); }

    // colors that depend on the player style
    int tc() { return Skin.cur() == 0 ? UiUtil.TEXT : 0xFFFFFFFF; }
    int sc() { return Skin.cur() == 0 ? UiUtil.SUB : 0xFFB9AECB; }
    int keyc(boolean transport) {
        int s = Skin.cur();
        if (s == 1) return 0xFF231B30;
        if (s == 4 && transport) return 0xFF2A1F2E;
        return tc();
    }
    int togc(boolean on) {
        if (Skin.cur() == 4) return on ? UiUtil.ON_ACCENT : 0xFF2A1F2E;
        return on ? UiUtil.ACCENT : sc();
    }

    public NowPlayingScreen(Context c, Runnable onLike, LibraryScreen.Host host) {
        super(c);
        ctx = c;
        this.onLike = onLike;
        this.host = host;
        setBackgroundColor(UiUtil.BG);
        setClickable(true);

        down = Icons.button(c, Icons.DOWN, 44, UiUtil.TEXT);
        down.setOnClickListener(x -> close());
        npLabel = UiUtil.tv(c, "Now playing", 14, UiUtil.SUB, true);
        infoB = Icons.button(c, Icons.INFO, 44, UiUtil.TEXT);
        infoB.setOnClickListener(x -> {
            Track t = PlayerState.current();
            if (t != null) InfoSheet.open(c, t);
        });
        queueB = Icons.button(c, Icons.QUEUE, 44, UiUtil.TEXT);
        queueB.setOnClickListener(x -> QueueSheet.open(c));

        cover = UiUtil.cover(c);
        UiUtil.clip(cover, false, d(16));
        cover.setElevation(d(14));
        cover.setOnLongClickListener(x -> {
            final Track t = PlayerState.current();
            if (t == null) return true;
            String k = CoverLoader.songKey(t);
            Sheet.menu(c, t.title,
                    new Sheet.Opt("Change picture", () -> this.host.pickImage(k)).icon(Icons.PALETTE),
                    new Sheet.Opt("Remove picture", () -> {
                        ImagePicks.remove(c, k);
                        CoverLoader.clear();
                        reset();
                    }).icon(Icons.CLOSE));
            return true;
        });
        // swipe the cover left / right for next / previous, swipe down to close the player
        final GestureDetector gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getRawX() - e1.getRawX();
                float dy = e2.getRawY() - e1.getRawY();
                if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > d(60) && Math.abs(vx) > 600) {
                    swipeSkip(dx < 0);
                    return true;
                }
                if (dy > d(70) && dy > Math.abs(dx) && vy > 600) {
                    Motion.tick(cover);
                    close();
                    return true;
                }
                return false;
            }
        });
        cover.setOnTouchListener((v, e) -> {
            gd.onTouchEvent(e);
            return false;
        });

        title = UiUtil.tv(c, "", 22, UiUtil.TEXT, true);
        artist = UiUtil.tv(c, "", 15, UiUtil.SUB, false);
        title.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        title.setMarqueeRepeatLimit(-1);
        title.setSelected(true);
        artist.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        artist.setMarqueeRepeatLimit(-1);
        artist.setSelected(true);
        title.setHorizontalFadingEdgeEnabled(true);
        title.setFadingEdgeLength(d(16));
        artist.setHorizontalFadingEdgeEnabled(true);
        artist.setFadingEdgeLength(d(16));

        heart = Icons.button(c, Icons.HEART_O, 48, UiUtil.SUB);
        heart.setOnClickListener(x -> {
            Track t = PlayerState.current();
            if (t == null) return;
            MusicLibrary.toggleLike(t);
            refresh();
            if (MusicLibrary.isLiked(t)) {
                Motion.pop(heart);
                Motion.buzz(heart);
                burstAt(heart);
            }
            if (this.onLike != null) this.onLike.run();
        });

        // the seek bar is a waveform; it still behaves like a normal SeekBar
        seek = new WaveSeek(c);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int pr, boolean user) {
                if (user) cur.setText(UiUtil.time(pr));
            }
            public void onStartTrackingTouch(SeekBar s) {
                dragging = true;
                Motion.tick(s);
            }
            public void onStopTrackingTouch(SeekBar s) {
                dragging = false;
                PlayerState.seek(s.getProgress());
                Motion.tick(s);
            }
        });
        cur = UiUtil.tv(c, "0:00", 12, UiUtil.SUB, false);
        tot = UiUtil.tv(c, "0:00", 12, UiUtil.SUB, false);

        shuffleB = Icons.button(c, Icons.SHUFFLE, 48, UiUtil.SUB);
        shuffleB.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.toggleShuffle();
        });
        repeatB = Icons.button(c, Icons.REPEAT, 48, UiUtil.SUB);
        repeatB.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.cycleRepeat();
        });
        prev = Icons.button(c, Icons.PREV, 56, UiUtil.TEXT);
        next = Icons.button(c, Icons.NEXT, 56, UiUtil.TEXT);
        prev.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.cmd(c, PlayerService.A_PREV);
        });
        next.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.cmd(c, PlayerService.A_NEXT);
        });
        Motion.press(prev);
        Motion.press(next);
        play = Icons.button(c, Icons.PLAY, 72, UiUtil.ON_ACCENT);
        play.setBackground(UiUtil.rounded(UiUtil.ACCENT, d(36)));
        play.setOnClickListener(x -> {
            Motion.buzz(x);
            PlayerState.cmd(c, PlayerService.A_TOGGLE);
        });
        Motion.press(play);

        b15 = Icons.button(c, Icons.BACK15, 52, UiUtil.TEXT);
        b15.setOnClickListener(x -> {
            Motion.buzz(x);
            skipBy(-15000);
        });
        f15 = Icons.button(c, Icons.FWD15, 52, UiUtil.TEXT);
        f15.setOnClickListener(x -> {
            Motion.buzz(x);
            skipBy(15000);
        });
        Motion.press(b15);
        Motion.press(f15);
        sbox = new LinearLayout(c);
        sbox.setOrientation(LinearLayout.VERTICAL);
        sbox.setGravity(Gravity.CENTER_HORIZONTAL);
        sleepBtn = Icons.button(c, Icons.MOON, 40, UiUtil.SUB);
        sleepLabel = UiUtil.tv(c, "Sleep", 11, UiUtil.SUB, false);
        sleepLabel.setGravity(Gravity.CENTER);
        sbox.addView(sleepBtn, new LinearLayout.LayoutParams(d(40), d(36)));
        sbox.addView(sleepLabel);
        sbox.setOnClickListener(x -> SoundPanel.sleep(c));
        sleepBtn.setOnClickListener(x -> SoundPanel.sleep(c));
        soundBtn = Icons.button(c, Icons.SLIDERS, 44, UiUtil.SUB);
        soundBtn.setOnClickListener(x -> {
            Motion.buzz(x);
            Sheet.menu(c, "Sound & looks",
                    new Sheet.Opt("Equalizer", () -> EqSheet.open(c)).icon(Icons.SLIDERS),
                    new Sheet.Opt("Effects & speed", () -> SoundPanel.sound(c)).icon(Icons.SLIDERS),
                    new Sheet.Opt(CoverLoader.trim ? "Cover picture: fill (tap for fit)" : "Cover picture: fit (tap for fill)",
                            () -> toggleTrim()).icon(Icons.PALETTE),
                    new Sheet.Opt(Theme.followCover ? "Cover colors: on (tap to turn off)" : "Cover colors: off (tap to turn on)",
                            () -> toggleCoverColors()).icon(Icons.PALETTE),
                    new Sheet.Opt(Theme.vinyl ? "Record cover (Classic): on" : "Record cover (Classic): off",
                            () -> toggleVinyl()).icon(Icons.CIRCLE),
                    new Sheet.Opt(Theme.grain ? "Film grain (styles): on" : "Film grain (styles): off",
                            () -> toggleGrain()).icon(Icons.PALETTE),
                    new Sheet.Opt(Theme.skinTheme ? "App colors follow style: on" : "App colors follow style: off",
                            () -> toggleSkinTheme()).icon(Icons.PALETTE));
        });

        // the same order as the Skin.* ids
        all = new View[]{down, npLabel, infoB, queueB, cover, title, artist, heart, seek, cur, tot,
                shuffleB, prev, play, next, repeatB, b15, sbox, soundBtn, f15};

        bg = new BgView(c);
        scene = new SceneView(c);
        skinLay = new SkinLayout(c);
        grain = new Grain(c);
        burst = new Burst(c);
        addView(bg, new FrameLayout.LayoutParams(-1, -1));
        addView(scene, new FrameLayout.LayoutParams(-1, -1));
        addView(skinLay, new FrameLayout.LayoutParams(-1, -1));
        addView(grain, new FrameLayout.LayoutParams(-1, -1));
        addView(burst, new FrameLayout.LayoutParams(-1, -1));
        applySkin();
    }

    void toggleTrim() {
        CoverLoader.setTrim(!CoverLoader.trim);
        reset();
        PlayerState.notifyChanged();
    }

    void toggleCoverColors() {
        Theme.setFollowCover(!Theme.followCover);
        style(Skin.cur());
        if (Theme.followCover) shown = -1;
        refresh();
        PlayerState.notifyChanged();
    }

    void toggleVinyl() {
        Theme.setVinyl(!Theme.vinyl);
        style(Skin.cur());
        syncSpin();
    }

    void toggleGrain() {
        Theme.setGrain(!Theme.grain);
        style(Skin.cur());
    }

    // the whole app is rebuilt so every screen gets the new colors
    void toggleSkinTheme() {
        Theme.setSkinTheme(!Theme.skinTheme);
        if (ctx instanceof Activity) ((Activity) ctx).recreate();
    }

    // the burst of dots around a button (position is worked out relative to this screen)
    void burstAt(View v) {
        int[] a = new int[2];
        int[] b = new int[2];
        v.getLocationOnScreen(a);
        getLocationOnScreen(b);
        burst.fire(a[0] - b[0] + v.getWidth() / 2f, a[1] - b[1] + v.getHeight() / 2f, UiUtil.ACCENT);
    }

    void swipeSkip(final boolean fwd) {
        Motion.buzz(cover);
        final float off = d(70);
        cover.animate().translationX(fwd ? -off : off).alpha(0.2f).setDuration(110).withEndAction(() -> {
            PlayerState.cmd(ctx, fwd ? PlayerService.A_NEXT : PlayerService.A_PREV);
            cover.setTranslationX(fwd ? off : -off);
            cover.animate().translationX(0f).alpha(1f).setDuration(180).start();
        }).start();
    }

    // the play button shrinks, flips its icon and springs back
    void morphPlay(final boolean nowPlaying) {
        play.animate().cancel();
        play.animate().scaleX(0.55f).scaleY(0.55f).rotation(nowPlaying ? 40f : -40f).setDuration(80)
                .withEndAction(() -> {
                    Icons.set(play, nowPlaying ? Icons.PAUSE : Icons.PLAY, UiUtil.ON_ACCENT);
                    play.setRotation(nowPlaying ? -40f : 40f);
                    play.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(170)
                            .setInterpolator(new OvershootInterpolator(2f)).start();
                }).start();
    }

    View spacer(Context c, float w) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, 0, w));
        return v;
    }

    void detach(View v) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    }

    // the old layout, one column
    void buildClassic() {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int p = d(24);
        int size = Math.min(dm.widthPixels - 2 * p, (int) (dm.heightPixels * 0.38f));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(p, d(8), p, d(12));

        LinearLayout top = new LinearLayout(ctx);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(down, new LinearLayout.LayoutParams(d(44), d(44)));
        top.addView(npLabel);
        top.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(infoB, new LinearLayout.LayoutParams(d(44), d(44)));
        top.addView(queueB, new LinearLayout.LayoutParams(d(44), d(44)));
        col.addView(top);

        col.addView(spacer(ctx, 1f));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(size, size);
        cl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(cover, cl);
        col.addView(spacer(ctx, 1f));

        LinearLayout tr = new LinearLayout(ctx);
        tr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tcol = new LinearLayout(ctx);
        tcol.setOrientation(LinearLayout.VERTICAL);
        tcol.addView(title);
        tcol.addView(artist);
        tr.addView(tcol, new LinearLayout.LayoutParams(0, -2, 1f));
        tr.addView(heart, new LinearLayout.LayoutParams(d(48), d(48)));
        col.addView(tr);

        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = d(8);
        col.addView(seek, sl);
        LinearLayout times = new LinearLayout(ctx);
        times.addView(cur, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(tot);
        col.addView(times);

        LinearLayout ctl = new LinearLayout(ctx);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        ctl.addView(shuffleB, new LinearLayout.LayoutParams(0, d(48), 1f));
        ctl.addView(prev, new LinearLayout.LayoutParams(0, d(56), 1f));
        ctl.addView(play, new LinearLayout.LayoutParams(d(72), d(72)));
        ctl.addView(next, new LinearLayout.LayoutParams(0, d(56), 1f));
        ctl.addView(repeatB, new LinearLayout.LayoutParams(0, d(48), 1f));
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = d(8);
        col.addView(ctl, ll);

        LinearLayout ex = new LinearLayout(ctx);
        ex.setGravity(Gravity.CENTER_VERTICAL);
        ex.addView(b15, new LinearLayout.LayoutParams(0, d(52), 1f));
        ex.addView(sbox, new LinearLayout.LayoutParams(0, -2, 1f));
        ex.addView(soundBtn, new LinearLayout.LayoutParams(0, d(44), 1f));
        ex.addView(f15, new LinearLayout.LayoutParams(0, d(52), 1f));
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
        el.topMargin = d(6);
        col.addView(ex, el);
        classicCol = col;
    }

    void applySkin() {
        int s = Skin.cur();
        applied = s;
        bgSkin = -1;
        bgStamp = -2;
        if (spin != null) {
            spin.cancel();
            spin = null;
        }
        for (View v : all) detach(v);
        skinLay.removeAllViews();
        if (classicCol != null) {
            removeView(classicCol);
            classicCol = null;
        }
        if (s == 0) {
            buildClassic();
            addView(classicCol, indexOfChild(skinLay), new FrameLayout.LayoutParams(-1, -1));
            skinLay.setVisibility(GONE);
            scene.setVisibility(GONE);
            bg.setVisibility(VISIBLE);
        } else {
            for (int i = 0; i < all.length; i++) {
                skinLay.addView(all[i], new ViewGroup.LayoutParams(-2, -2));
            }
            skinLay.setSkin(s);
            skinLay.setVisibility(VISIBLE);
            scene.setSkin(s);
            scene.setVisibility(VISIBLE);
            bg.setVisibility(GONE);
        }
        style(s);
        lastSleep = "?";
        lastFx = !lastFx;
        shown = -1;
    }

    void style(int s) {
        boolean c0 = s == 0;
        title.setTextSize(c0 ? 22 : (s == 1 ? 19 : 17));
        artist.setTextSize(c0 ? 15 : 13);
        int gv = c0 ? (Gravity.START | Gravity.TOP) : Gravity.CENTER;
        title.setGravity(gv);
        artist.setGravity(gv);
        title.setTextColor(s == 4 ? 0xFFFF9BC8 : tc());
        title.setShadowLayer(s == 4 ? d(10) : 0, 0, 0, 0xFFFF4FA0);
        artist.setTextColor(sc());
        cur.setTextColor(sc());
        tot.setTextColor(sc());
        npLabel.setTextColor(sc());
        cur.setGravity(c0 ? (Gravity.START | Gravity.TOP) : (Gravity.START | Gravity.CENTER_VERTICAL));
        tot.setGravity(c0 ? (Gravity.START | Gravity.TOP) : (Gravity.END | Gravity.CENTER_VERTICAL));
        npLabel.setPadding(c0 ? d(8) : 0, 0, 0, 0);
        Icons.set(down, Icons.DOWN, tc());
        Icons.set(infoB, Icons.INFO, tc());
        Icons.set(queueB, Icons.QUEUE, tc());
        Icons.set(prev, Icons.PREV, keyc(true));
        Icons.set(next, Icons.NEXT, keyc(true));
        Icons.set(b15, Icons.BACK15, keyc(false));
        Icons.set(f15, Icons.FWD15, keyc(false));
        seek.onSkin = !c0;
        seek.invalidate();
        // record cover (Classic only): round cover with grooves on top
        boolean vin = c0 && Theme.vinyl;
        UiUtil.clip(cover, vin, d(s == 2 ? 90 : 16));
        cover.setForeground(vin ? new Vinyl() : null);
        cover.setRotation(s == 4 ? -3f : 0f);
        grain.setVisibility(!c0 && Theme.grain ? VISIBLE : GONE);
        play.setBackground(UiUtil.rounded(UiUtil.ACCENT, d(s == 1 ? 10 : 36)));
    }

    // loads (or clears) the person's own background picture for the current style
    void syncBackdrop() {
        final int s = Skin.cur();
        if (s == 0) {
            if (bgSkin != 0) {
                scene.setBackdrop(null);
                bgSkin = 0;
            }
            return;
        }
        final String key = "skinbg:" + s;
        java.io.File f = ImagePicks.file(ctx, key);
        long stamp = f.exists() ? f.lastModified() : 0;
        if (stamp == bgStamp && bgSkin == s) return;
        bgStamp = stamp;
        bgSkin = s;
        if (stamp == 0) {
            scene.setBackdrop(null);
            return;
        }
        CoverLoader.pool.execute(() -> {
            final Bitmap b = CoverLoader.get(key, null, 1400);
            CoverLoader.main.post(() -> {
                if (Skin.cur() == s) scene.setBackdrop(b);
            });
        });
    }

    void syncSpin() {
        boolean spins = Skin.cur() == 2 || (Skin.cur() == 0 && Theme.vinyl);
        boolean want = spins && PlayerState.playing && isOpen() && !Skin.reduce();
        if (want) {
            if (spin == null) {
                float r0 = cover.getRotation();
                spin = ObjectAnimator.ofFloat(cover, "rotation", r0, r0 + 360f);
                spin.setDuration(9000);
                spin.setInterpolator(new LinearInterpolator());
                spin.setRepeatCount(ValueAnimator.INFINITE);
                spin.start();
            }
        } else if (spin != null) {
            spin.cancel();
            spin = null;
        }
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        PlayerState.listeners.add(listener);
        post(tick);
    }

    protected void onDetachedFromWindow() {
        PlayerState.listeners.remove(listener);
        removeCallbacks(tick);
        if (spin != null) {
            spin.cancel();
            spin = null;
        }
        super.onDetachedFromWindow();
    }

    int statusBar() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : 0;
    }

    // the screen grows out of the mini player's cover
    public void open() {
        animate().cancel();
        boolean red = Skin.reduce();
        setPivotX(Motion.px > 0 ? Motion.px : d(34));
        setPivotY(Motion.py > 0 ? Math.max(0, Motion.py - statusBar())
                : getResources().getDisplayMetrics().heightPixels - d(120));
        setVisibility(VISIBLE);
        setTranslationY(0);
        setScaleX(red ? 1f : 0.12f);
        setScaleY(red ? 1f : 0.12f);
        setAlpha(0f);
        animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(red ? 160 : 300)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .start();
        reset();
    }

    public void close() {
        animate().cancel();
        boolean red = Skin.reduce();
        animate().scaleX(red ? 1f : 0.12f).scaleY(red ? 1f : 0.12f).alpha(0f)
                .setDuration(red ? 140 : 230)
                .setInterpolator(new AccelerateInterpolator(1.4f))
                .withEndAction(() -> {
                    setVisibility(GONE);
                    setScaleX(1f);
                    setScaleY(1f);
                    setAlpha(1f);
                    setTranslationY(0);
                    bg.setActive(false);
                    scene.setActive(false);
                    syncSpin();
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
        if (applied != Skin.cur()) {
            applySkin();
            // "App colors follow style": the app is rebuilt when the style changes
            if (Theme.needsRecreate() && ctx instanceof Activity) {
                ((Activity) ctx).recreate();
                return;
            }
        }
        syncBackdrop();
        final Track t = PlayerState.current();
        if (t == null) return;
        final boolean classic = Skin.cur() == 0;
        if (shown != t.id) {
            shown = t.id;
            title.setText(t.title);
            artist.setText(t.artistRaw);
            seek.setMax((int) Math.max(1, t.durationMs));
            tot.setText(UiUtil.time(t.durationMs));
            seek.setWave(null);
            final long waveId = t.id;
            Waveform.load(ctx, t, w -> {
                if (shown == waveId) seek.setWave(w);
            });
            cover.setBackgroundColor(UiUtil.hashColor(t.album));
            CoverLoader.load(cover, CoverLoader.albumKey(t), t, 900);
            if (classic && Beat.mode == 3) loadBgPic(t);
            else bg.setPicture(null);
            if (classic) {
                final long id = t.id;
                CoverLoader.pool.execute(() -> {
                    Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 900);
                    final int col = Theme.tint(CoverLoader.dominant(b, t.album));
                    CoverLoader.main.post(() -> {
                        if (shown == id) setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{col, UiUtil.BG}));
                    });
                });
            }
            // accent that follows the cover (only when "Cover colors" is on)
            if (Theme.followCover) {
                final long cid = t.id;
                CoverLoader.pool.execute(() -> {
                    Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 300);
                    final int col = Theme.vivid(CoverLoader.dominant(b, t.album));
                    CoverLoader.main.post(() -> {
                        if (shown == cid && Theme.followCover) {
                            Theme.setLive(col);
                            style(Skin.cur());
                            PlayerState.notifyChanged();
                        }
                    });
                });
            }
        }
        int pl = PlayerState.playing ? 1 : 0;
        if (lastPlay != -1 && lastPlay != pl && isOpen() && !Skin.reduce()) {
            morphPlay(pl == 1);
        } else {
            Icons.set(play, pl == 1 ? Icons.PAUSE : Icons.PLAY, UiUtil.ON_ACCENT);
        }
        lastPlay = pl;
        boolean liked = MusicLibrary.isLiked(t);
        Icons.set(heart, liked ? Icons.HEART : Icons.HEART_O, liked ? UiUtil.ACCENT : sc());
        Icons.set(shuffleB, Icons.SHUFFLE, togc(PlayerState.shuffle));
        Icons.set(repeatB, PlayerState.repeat == 2 ? Icons.REPEAT1 : Icons.REPEAT, togc(PlayerState.repeat > 0));
        float sc = PlayerState.playing ? 1f : (classic ? 0.9f : 0.94f);
        cover.animate().scaleX(sc).scaleY(sc).setDuration(220).start();
        boolean on = isOpen() && PlayerState.playing;
        bg.setActive(on && classic);
        scene.setActive(on && !classic);
        syncSpin();
    }

    void update() {
        String sl = SoundPanel.sleepLabel();
        String s = sl == null ? "Sleep" : sl.replace("Sleep: ", "");
        if (!s.equals(lastSleep)) {
            lastSleep = s;
            sleepLabel.setText(s);
            sleepLabel.setTextColor(sl == null ? sc() : UiUtil.ACCENT);
            Icons.set(sleepBtn, Icons.MOON, sl == null ? sc() : UiUtil.ACCENT);
        }
        boolean fx = PlayerState.virtOn || PlayerState.eqOn || PlayerState.bassOn
                || Math.abs(PlayerState.speed - 1f) > 0.01f;
        if (lastFx != fx) {
            lastFx = fx;
            Icons.set(soundBtn, Icons.SLIDERS, fx ? UiUtil.ACCENT : sc());
        }
        if (dragging || PlayerState.current() == null) return;
        int pos = PlayerState.position();
        seek.setProgress(pos);
        cur.setText(UiUtil.time(pos));
    }
}
