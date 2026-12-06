package com.example.tonebox;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class StylePanel {
    static int pMode, pAccent;

    static class Ui {
        Activity a;
        SeekBar h, s, v;
        EditText hex;
        View dot;
        TextView sample, warn;
        TextView[] modes = new TextView[4];
        boolean lock;

        void set(int color, boolean fromHex, boolean fromSliders) {
            pAccent = color | 0xFF000000;
            lock = true;
            float[] f = new float[3];
            Color.colorToHSV(pAccent, f);
            if (!fromSliders) {
                h.setProgress((int) f[0]);
                s.setProgress((int) (f[1] * 100));
                v.setProgress((int) (f[2] * 100));
            }
            if (!fromHex) hex.setText(String.format("#%06X", pAccent & 0xFFFFFF));
            lock = false;
            dot.setBackground(UiUtil.rounded(pAccent, UiUtil.dp(a, 18)));
            sample.setBackground(UiUtil.rounded(pAccent, UiUtil.dp(a, 20)));
            sample.setTextColor(Theme.onColor(pAccent));
            check();
        }

        void check() {
            warn.setVisibility(Theme.lowContrast(pAccent, Theme.resolve(a, pMode)) ? View.VISIBLE : View.GONE);
        }
    }

    static Integer parseHex(String in) {
        String s = in.trim().replace("#", "");
        if (s.length() == 3) {
            s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
        }
        if (s.length() != 6) return null;
        try {
            return 0xFF000000 | (int) Long.parseLong(s, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static TextView lab(Activity a, String s) {
        TextView t = UiUtil.tv(a, s, 13, UiUtil.SUB, true);
        t.setPadding(0, UiUtil.dp(a, 18), 0, UiUtil.dp(a, 8));
        return t;
    }

    static SeekBar bar(Activity a, int max) {
        SeekBar b = new SeekBar(a);
        b.setMax(max);
        b.setProgressTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        b.setThumbTintList(ColorStateList.valueOf(UiUtil.ACCENT));
        return b;
    }

    public static void open(final Activity act) {
        pMode = Theme.mode;
        pAccent = Theme.accent;
        final Ui ui = new Ui();
        ui.a = act;
        LinearLayout body = Sheet.open(act, "Style", true);
        ScrollView sv = new ScrollView(act);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        body.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        col.addView(lab(act, "THEME"));
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout mr = new LinearLayout(act);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView t = UiUtil.pill(act, Theme.NAMES[i]);
            ui.modes[i] = t;
            UiUtil.selectPill(t, pMode == i);
            t.setOnClickListener(x -> {
                pMode = idx;
                for (int k = 0; k < 4; k++) UiUtil.selectPill(ui.modes[k], k == pMode);
                ui.check();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = UiUtil.dp(act, 8);
            mr.addView(t, lp);
        }
        hs.addView(mr);
        col.addView(hs);

        col.addView(lab(act, "PLAYER STYLE"));
        HorizontalScrollView ss = new HorizontalScrollView(act);
        ss.setHorizontalScrollBarEnabled(false);
        LinearLayout sr = new LinearLayout(act);
        final TextView[] skp = new TextView[Skin.NAMES.length];
        for (int i = 0; i < Skin.NAMES.length; i++) {
            final int idx = i;
            skp[i] = UiUtil.pill(act, Skin.NAMES[i]);
            UiUtil.selectPill(skp[i], Skin.cur() == i);
            skp[i].setOnClickListener(x -> {
                Skin.set(idx);
                for (int k = 0; k < skp.length; k++) UiUtil.selectPill(skp[k], k == idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = UiUtil.dp(act, 8);
            sr.addView(skp[i], lp);
        }
        ss.addView(sr);
        col.addView(ss);

        col.addView(lab(act, "MOTION"));
        LinearLayout mo = new LinearLayout(act);
        final TextView mfull = UiUtil.pill(act, "Full motion");
        final TextView mred = UiUtil.pill(act, "Reduce motion");
        UiUtil.selectPill(mfull, !Skin.reduce());
        UiUtil.selectPill(mred, Skin.reduce());
        mfull.setOnClickListener(x -> {
            Skin.setReduce(false);
            UiUtil.selectPill(mfull, true);
            UiUtil.selectPill(mred, false);
        });
        mred.setOnClickListener(x -> {
            Skin.setReduce(true);
            UiUtil.selectPill(mfull, false);
            UiUtil.selectPill(mred, true);
        });
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
        ml.rightMargin = UiUtil.dp(act, 8);
        mo.addView(mfull, ml);
        mo.addView(mred, ml);
        col.addView(mo);

        col.addView(lab(act, "CLASSIC PLAYER BACKGROUND"));
        HorizontalScrollView bs = new HorizontalScrollView(act);
        bs.setHorizontalScrollBarEnabled(false);
        LinearLayout br = new LinearLayout(act);
        String[] bn = {"Off", "Speaker", "Crowd", "Artist"};
        final TextView[] bp = new TextView[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            bp[i] = UiUtil.pill(act, bn[i]);
            UiUtil.selectPill(bp[i], Beat.mode == i);
            bp[i].setOnClickListener(x -> {
                Beat.setMode(idx);
                for (int k = 0; k < 4; k++) UiUtil.selectPill(bp[k], k == idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = UiUtil.dp(act, 8);
            br.addView(bp[i], lp);
        }
        bs.addView(br);
        col.addView(bs);

        col.addView(lab(act, "BACKGROUND REACTS TO"));
        LinearLayout rr = new LinearLayout(act);
        final TextView roff = UiUtil.pill(act, "Steady beat");
        final TextView ron = UiUtil.pill(act, "Follow the bass");
        UiUtil.selectPill(roff, !Beat.real);
        UiUtil.selectPill(ron, Beat.real);
        roff.setOnClickListener(x -> {
            Beat.setReal(false);
            UiUtil.selectPill(roff, true);
            UiUtil.selectPill(ron, false);
        });
        ron.setOnClickListener(x -> {
            if (act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                Beat.setReal(true);
                UiUtil.selectPill(roff, false);
                UiUtil.selectPill(ron, true);
            } else {
                act.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 6);
            }
        });
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-2, -2);
        rl.rightMargin = UiUtil.dp(act, 8);
        rr.addView(roff, rl);
        rr.addView(ron, rl);
        col.addView(rr);
        TextView rn = UiUtil.tv(act, "Follow the bass needs the audio permission. Tonebox only listens to its own sound and never records anything.", 12, UiUtil.SUB, false);
        rn.setSingleLine(false);
        rn.setPadding(0, UiUtil.dp(act, 8), 0, 0);
        col.addView(rn);

        col.addView(lab(act, "ACCENT COLOR"));
        HorizontalScrollView ps = new HorizontalScrollView(act);
        ps.setHorizontalScrollBarEnabled(false);
        LinearLayout pr = new LinearLayout(act);
        for (final int pc : Theme.PRESETS) {
            View sw = new View(act);
            sw.setBackground(UiUtil.rounded(pc, UiUtil.dp(act, 18)));
            sw.setOnClickListener(x -> ui.set(pc, false, false));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiUtil.dp(act, 36), UiUtil.dp(act, 36));
            lp.rightMargin = UiUtil.dp(act, 10);
            pr.addView(sw, lp);
        }
        ps.addView(pr);
        col.addView(ps);

        col.addView(lab(act, "HUE"));
        ui.h = bar(act, 359);
        col.addView(ui.h);
        col.addView(lab(act, "SATURATION"));
        ui.s = bar(act, 100);
        col.addView(ui.s);
        col.addView(lab(act, "BRIGHTNESS"));
        ui.v = bar(act, 100);
        col.addView(ui.v);
        SeekBar.OnSeekBarChangeListener sl = new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int p, boolean user) {
                if (!user) return;
                ui.set(Color.HSVToColor(new float[]{ui.h.getProgress(), ui.s.getProgress() / 100f, ui.v.getProgress() / 100f}), false, true);
            }
            public void onStartTrackingTouch(SeekBar b) { }
            public void onStopTrackingTouch(SeekBar b) { }
        };
        ui.h.setOnSeekBarChangeListener(sl);
        ui.s.setOnSeekBarChangeListener(sl);
        ui.v.setOnSeekBarChangeListener(sl);

        col.addView(lab(act, "HEX CODE"));
        LinearLayout hr = new LinearLayout(act);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        ui.dot = new View(act);
        hr.addView(ui.dot, new LinearLayout.LayoutParams(UiUtil.dp(act, 36), UiUtil.dp(act, 36)));
        ui.hex = new EditText(act);
        ui.hex.setSingleLine(true);
        ui.hex.setHint("#RRGGBB");
        ui.hex.setTextColor(UiUtil.TEXT);
        ui.hex.setHintTextColor(UiUtil.SUB);
        ui.hex.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        ui.hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        ui.hex.setBackground(UiUtil.rounded(UiUtil.CARD, UiUtil.dp(act, 12)));
        ui.hex.setPadding(UiUtil.dp(act, 14), UiUtil.dp(act, 10), UiUtil.dp(act, 14), UiUtil.dp(act, 10));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1f);
        hl.leftMargin = UiUtil.dp(act, 12);
        hr.addView(ui.hex, hl);
        col.addView(hr);
        ui.hex.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
            public void onTextChanged(CharSequence s, int a, int b, int n) { }
            public void afterTextChanged(Editable e) {
                if (ui.lock) return;
                Integer c = parseHex(e.toString());
                if (c != null) ui.set(c, true, false);
            }
        });

        ui.sample = UiUtil.tv(act, "Preview button", 15, UiUtil.ON_ACCENT, true);
        ui.sample.setGravity(Gravity.CENTER);
        ui.sample.setPadding(UiUtil.dp(act, 20), UiUtil.dp(act, 12), UiUtil.dp(act, 20), UiUtil.dp(act, 12));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
        pl.topMargin = UiUtil.dp(act, 16);
        col.addView(ui.sample, pl);
        ui.warn = UiUtil.tv(act, "This color is hard to see on the chosen theme.", 12, 0xFFFF5C5C, false);
        ui.warn.setSingleLine(false);
        ui.warn.setPadding(0, UiUtil.dp(act, 8), 0, UiUtil.dp(act, 8));
        col.addView(ui.warn);
        ui.set(pAccent, false, false);

        TextView apply = Sheet.button(act, "Apply", true, false);
        apply.setOnClickListener(x -> {
            Theme.save(MusicLibrary.sp, pMode, pAccent);
            Theme.skipScan = true;
            Sheet.close(false);
            act.recreate();
        });
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = UiUtil.dp(act, 10);
        body.addView(apply, al);
    }
}
