package com.example.tonebox;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class SoundPanel {
    public static void sleep(final Context c) {
        String[] names = {"Off", "15 minutes", "30 minutes", "45 minutes", "1 hour", "End of this song"};
        final int[] mins = {0, 15, 30, 45, 60, -1};
        Sheet.Opt[] o = new Sheet.Opt[names.length];
        for (int i = 0; i < o.length; i++) {
            final int m = mins[i];
            o[i] = new Sheet.Opt(names[i], () -> PlayerState.setSleep(c, m)).icon(i == 0 ? Icons.CLOSE : Icons.MOON);
        }
        Sheet.menu(c, "Sleep timer", o);
    }

    public static String sleepLabel() {
        if (PlayerState.sleepAfterSong) return "Sleep: end of song";
        long left = PlayerState.sleepAt - SystemClock.elapsedRealtime();
        if (PlayerState.sleepAt > 0 && left > 0) return "Sleep: " + ((left + 59999) / 60000) + " min";
        return null;
    }

    static void style(TextView off, TextView on) {
        UiUtil.selectPill(off, !PlayerState.virtOn);
        UiUtil.selectPill(on, PlayerState.virtOn);
    }

    public static void sound(Context c) {
        LinearLayout body = Sheet.open(c, "Sound", false);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UiUtil.tv(c, "Virtualizer (wider sound)", 16, UiUtil.TEXT, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView off = UiUtil.pill(c, "Off"), on = UiUtil.pill(c, "On");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = UiUtil.dp(c, 8);
        row.addView(off, lp);
        row.addView(on, lp);
        body.addView(row, new LinearLayout.LayoutParams(-1, -2));
        final SeekBar sb = new SeekBar(c);
        sb.setMax(1000);
        sb.setProgress(PlayerState.virtStrength);
        sb.setProgressTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        sb.setThumbTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        sb.setEnabled(PlayerState.virtOn);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = UiUtil.dp(c, 16);
        body.addView(sb, sl);
        style(off, on);
        off.setOnClickListener(x -> {
            PlayerState.setFx(false, sb.getProgress());
            sb.setEnabled(false);
            style(off, on);
        });
        on.setOnClickListener(x -> {
            PlayerState.setFx(true, sb.getProgress());
            sb.setEnabled(true);
            style(off, on);
        });
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user) PlayerState.setFx(PlayerState.virtOn, v);
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        TextView note = UiUtil.tv(c, "Slide for strength. Works best with headphones or earbuds; some phones ignore it on the speaker.", 12, UiUtil.SUB, false);
        note.setSingleLine(false);
        note.setPadding(0, UiUtil.dp(c, 12), 0, UiUtil.dp(c, 8));
        body.addView(note);

        TextView sh = UiUtil.tv(c, "Playback speed", 16, UiUtil.TEXT, false);
        sh.setPadding(0, UiUtil.dp(c, 8), 0, UiUtil.dp(c, 8));
        body.addView(sh);
        final float[] vals = {0.75f, 1f, 1.25f, 1.5f, 2f};
        String[] labs = {"0.75x", "1x", "1.25x", "1.5x", "2x"};
        final TextView[] sp = new TextView[5];
        LinearLayout sr = new LinearLayout(c);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            sp[i] = UiUtil.pill(c, labs[i]);
            UiUtil.selectPill(sp[i], Math.abs(PlayerState.speed - vals[i]) < 0.01f);
            sp[i].setOnClickListener(x -> {
                PlayerState.setSpeed(vals[idx]);
                for (int k = 0; k < 5; k++) UiUtil.selectPill(sp[k], k == idx);
            });
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
            pl.rightMargin = UiUtil.dp(c, 8);
            sr.addView(sp[i], pl);
        }
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(sr);
        body.addView(hs);

        TextView done = Sheet.button(c, "Done", true, false);
        done.setOnClickListener(x -> Sheet.close(true));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
        dl.topMargin = UiUtil.dp(c, 14);
        body.addView(done, dl);
    }
}
