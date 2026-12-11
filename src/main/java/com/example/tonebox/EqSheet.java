package com.example.tonebox;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class EqSheet {
    static final String[] NAMES = {"Flat", "Bass", "Hip-hop", "Vocal", "Treble"};
    static final int[][] PRESETS = {
            {0, 0, 0, 0, 0},
            {80, 50, 0, 0, 10},
            {65, 45, -10, 20, 35},
            {-30, -10, 35, 40, 15},
            {-20, -10, 0, 45, 75}
    };
    static final String[] BANDS = {"Bass", "Low mid", "Mid", "High mid", "Treble"};

    abstract static class Chg implements SeekBar.OnSeekBarChangeListener {
        abstract void on(int v);
        public void onProgressChanged(SeekBar s, int p, boolean user) { if (user) on(p); }
        public void onStartTrackingTouch(SeekBar s) { }
        public void onStopTrackingTouch(SeekBar s) { }
    }

    static SeekBar slider(Context c, LinearLayout body, String label, int max, Chg l) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(UiUtil.tv(c, label, 14, UiUtil.SUB, false), new LinearLayout.LayoutParams(UiUtil.dp(c, 84), -2));
        SeekBar s = new SeekBar(c);
        s.setMax(max);
        s.setProgressTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        s.setThumbTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        s.setProgressBackgroundTintList(ColorStateList.valueOf(UiUtil.LINE));
        s.setOnSeekBarChangeListener(l);
        r.addView(s, new LinearLayout.LayoutParams(0, UiUtil.dp(c, 40), 1f));
        body.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return s;
    }

    static boolean skipKeysIgnored() {
        return MusicLibrary.sp != null && MusicLibrary.sp.getBoolean("ignore_skip_keys", false);
    }

    public static void open(final Context c) {
        LinearLayout body = Sheet.open(c, "Equalizer", false);
        final TextView onBtn = UiUtil.pill(c, "Equalizer");
        final TextView bassBtn = UiUtil.pill(c, "Bass boost");
        final TextView keysBtn = UiUtil.pill(c, "Ignore skip keys");
        final TextView[] pills = new TextView[NAMES.length];
        final SeekBar[] sl = new SeekBar[5];
        final SeekBar[] bassSl = new SeekBar[1];

        // updates the buttons and preset pills only
        final Runnable pillsSync = () -> {
            onBtn.setText(PlayerState.eqOn ? "Equalizer on" : "Equalizer off");
            UiUtil.selectPill(onBtn, PlayerState.eqOn);
            bassBtn.setText(PlayerState.bassOn ? "Bass boost on" : "Bass boost off");
            UiUtil.selectPill(bassBtn, PlayerState.bassOn);
            for (int i = 0; i < pills.length; i++) {
                UiUtil.selectPill(pills[i], PlayerState.eqOn && PlayerState.eqPreset == i);
            }
        };
        // also moves all the sliders
        final Runnable sync = () -> {
            pillsSync.run();
            for (int i = 0; i < 5; i++) sl[i].setProgress(PlayerState.eqBands[i] + 100);
            bassSl[0].setProgress(PlayerState.bassStrength);
        };

        LinearLayout top = new LinearLayout(c);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.rightMargin = UiUtil.dp(c, 8);
        top.addView(onBtn, tl);
        top.addView(bassBtn, new LinearLayout.LayoutParams(-2, -2));
        body.addView(top, new LinearLayout.LayoutParams(-1, -2));

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout pr = new LinearLayout(c);
        for (int i = 0; i < NAMES.length; i++) {
            final int idx = i;
            pills[i] = UiUtil.pill(c, NAMES[i]);
            pills[i].setOnClickListener(x -> {
                System.arraycopy(PRESETS[idx], 0, PlayerState.eqBands, 0, 5);
                PlayerState.eqPreset = idx;
                PlayerState.eqOn = true;
                PlayerState.eqChanged();
                sync.run();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = UiUtil.dp(c, 8);
            pr.addView(pills[i], lp);
        }
        hs.addView(pr);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
        hl.topMargin = UiUtil.dp(c, 10);
        hl.bottomMargin = UiUtil.dp(c, 4);
        body.addView(hs, hl);

        for (int i = 0; i < 5; i++) {
            final int bi = i;
            sl[i] = slider(c, body, BANDS[i], 200, new Chg() {
                void on(int v) {
                    PlayerState.eqBands[bi] = v - 100;
                    PlayerState.eqPreset = -1;
                    PlayerState.eqOn = true;
                    PlayerState.eqChanged();
                    pillsSync.run();
                }
            });
        }

        TextView bl = UiUtil.tv(c, "Bass boost level", 13, UiUtil.SUB, true);
        bl.setPadding(0, UiUtil.dp(c, 12), 0, 0);
        body.addView(bl);
        bassSl[0] = slider(c, body, "Strength", 1000, new Chg() {
            void on(int v) {
                PlayerState.bassStrength = v;
                PlayerState.bassOn = true;
                PlayerState.eqChanged();
                pillsSync.run();
            }
        });
        TextView hint = UiUtil.tv(c, "Bass boost isn't supported on every phone", 12, UiUtil.SUB, false);
        hint.setPadding(0, UiUtil.dp(c, 4), 0, 0);
        body.addView(hint);

        // stops the volume / headset buttons from skipping songs
        LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-2, -2);
        kl.topMargin = UiUtil.dp(c, 14);
        body.addView(keysBtn, kl);
        TextView kh = UiUtil.tv(c, "On: hardware next/previous keys (volume long-press, headset) are ignored. The buttons on screen and in the notification still work.", 12, UiUtil.SUB, false);
        kh.setSingleLine(false);
        kh.setPadding(0, UiUtil.dp(c, 4), 0, 0);
        body.addView(kh);
        final Runnable keysSync = () -> {
            keysBtn.setText(skipKeysIgnored() ? "Ignore skip keys: on" : "Ignore skip keys: off");
            UiUtil.selectPill(keysBtn, skipKeysIgnored());
        };
        keysBtn.setOnClickListener(x -> {
            if (MusicLibrary.sp != null) {
                MusicLibrary.sp.edit().putBoolean("ignore_skip_keys", !skipKeysIgnored()).apply();
            }
            keysSync.run();
        });
        keysSync.run();

        onBtn.setOnClickListener(x -> {
            PlayerState.eqOn = !PlayerState.eqOn;
            PlayerState.eqChanged();
            pillsSync.run();
        });
        bassBtn.setOnClickListener(x -> {
            PlayerState.bassOn = !PlayerState.bassOn;
            PlayerState.eqChanged();
            pillsSync.run();
        });
        sync.run();
    }
}
