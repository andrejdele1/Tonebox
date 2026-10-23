package com.example.tonebox;

import android.app.AlertDialog;
import android.content.Context;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class SoundPanel {
    public static void sleep(final Context c) {
        String[] opts = {"Off", "15 minutes", "30 minutes", "45 minutes", "1 hour", "End of this song"};
        final int[] mins = {0, 15, 30, 45, 60, -1};
        new AlertDialog.Builder(c).setTitle("Sleep timer")
                .setItems(opts, (d, w) -> PlayerState.setSleep(c, mins[w])).show();
    }

    public static String sleepLabel() {
        if (PlayerState.sleepAfterSong) return "Sleep: end of song";
        long left = PlayerState.sleepAt - SystemClock.elapsedRealtime();
        if (PlayerState.sleepAt > 0 && left > 0) return "Sleep: " + ((left + 59999) / 60000) + " min";
        return null;
    }

    public static void sound(Context c) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = UiUtil.dp(c, 24);
        col.setPadding(p, p, p, 0);
        final Switch sw = new Switch(c);
        sw.setText("Virtualizer (wider sound)");
        sw.setChecked(PlayerState.virtOn);
        final SeekBar sb = new SeekBar(c);
        sb.setMax(1000);
        sb.setProgress(PlayerState.virtStrength);
        sb.setEnabled(PlayerState.virtOn);
        sw.setOnCheckedChangeListener((b, on) -> {
            sb.setEnabled(on);
            PlayerState.setFx(on, sb.getProgress());
        });
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user) PlayerState.setFx(sw.isChecked(), v);
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        TextView note = UiUtil.tv(c, "Slide for strength. Works best with headphones or earbuds; some phones ignore it on the speaker.", 12, UiUtil.SUB, false);
        note.setSingleLine(false);
        note.setPadding(0, UiUtil.dp(c, 12), 0, UiUtil.dp(c, 8));
        col.addView(sw);
        col.addView(sb);
        col.addView(note);
        new AlertDialog.Builder(c).setTitle("Sound").setView(col).setPositiveButton("Done", null).show();
    }
}
