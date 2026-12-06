package com.example.tonebox;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class StylePanel {
    static int pMode, pAccent;

    static final int[] COLORS = {
            0xFFFF5252, 0xFFFF6B35, 0xFFFFA726, 0xFFFFD740, 0xFFB2FF59, 0xFF2ECC71,
            0xFF1DE9B6, 0xFF26C6DA, 0xFF40C4FF, 0xFF448AFF, 0xFF7C4DFF, 0xFF8B6CFF,
            0xFFE040FB, 0xFFFF4FA0, 0xFFFF80AB, 0xFFFF1744, 0xFFB388FF, 0xFFFFE082,
            0xFFFFFFFF, 0xFFB0BEC5, 0xFF8D6E63, 0xFFA5D6A7, 0xFF90CAF9, 0xFFF48FB1};

    static class Ui {
        Activity a;
        ColorWheel wheel;
        SeekBar v;
        EditText hex;
        View dot, headDot;
        TextView sample, warn, headHex;
        View[] sw = new View[COLORS.length];
        TextView[] modes = new TextView[4];
        boolean lock;

        // src: 0 = preset or start, 1 = typed hex, 2 = wheel, 3 = brightness slider
        void set(int color, int src) {
            pAccent = color | 0xFF000000;
            lock = true;
            float[] f = new float[3];
            Color.colorToHSV(pAccent, f);
            if (src == 0 || src == 1) {
                wheel.setHsv(f[0], f[1], f[2]);
                v.setProgress((int) (f[2] * 100));
            } else if (src == 3) {
                wheel.setValue(v.getProgress() / 100f);
            }
            String code = String.format("#%06X", pAccent & 0xFFFFFF);
            if (src != 1) hex.setText(code);
            lock = false;
            headHex.setText(code);
            dot.setBackground(UiUtil.rounded(pAccent, UiUtil.dp(a, 18)));
            headDot.setBackground(UiUtil.rounded(pAccent, UiUtil.dp(a, 16)));
            sample.setBackground(UiUtil.rounded(pAccent, UiUtil.dp(a, 20)));
            sample.setTextColor(Theme.onColor(pAccent));
            for (int i = 0; i < sw.length; i++) {
                if (sw[i] != null) sw[i].setBackground(swatch(a, COLORS[i], (COLORS[i] | 0xFF000000) == pAccent));
            }
            check();
        }

        void check() {
            warn.setVisibility(Theme.lowContrast(pAccent, Theme.resolve(a, pMode)) ? View.VISIBLE : View.GONE);
        }
    }

    static GradientDrawable swatch(Activity a, int color, boolean sel) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(UiUtil.dp(a, 20));
        if (sel) g.setStroke(UiUtil.dp(a, 3), 0xFFFFFFFF);
        return g;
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

        col.addView(lab(act, "YOUR OWN BACKGROUND FOR THE STYLE ABOVE"));
        LinearLayout cb = new LinearLayout(act);
        TextView cpick = UiUtil.pill(act, "Choose image");
        TextView cclr = UiUtil.pill(act, "Remove image");
        cpick.setOnClickListener(x -> {
            if (Skin.cur() == 0) {
                Toast.makeText(act, "Pick Boombox, DJ deck, Stage or Graffiti wall first", Toast.LENGTH_SHORT).show();
                return;
            }
            if (act instanceof MainActivity) {
                Sheet.close(false);
                ((MainActivity) act).pickPicture("skinbg:" + Skin.cur());
            }
        });
        cclr.setOnClickListener(x -> {
            if (Skin.cur() == 0) return;
            ImagePicks.remove(act, "skinbg:" + Skin.cur());
            CoverLoader.clear();
            Skin.ping();
            Toast.makeText(act, "Image removed", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams cbl = new LinearLayout.LayoutParams(-2, -2);
        cbl.rightMargin = UiUtil.dp(act, 8);
        cb.addView(cpick, cbl);
        cb.addView(cclr, cbl);
        col.addView(cb);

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

        // ---- accent color: one tap opens presets, wheel and hex code together ----
        col.addView(lab(act, "ACCENT COLOR"));
        LinearLayout hdr = new LinearLayout(act);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setBackground(UiUtil.rounded(UiUtil.CARD, UiUtil.dp(act, 12)));
        hdr.setPadding(UiUtil.dp(act, 12), UiUtil.dp(act, 10), UiUtil.dp(act, 12), UiUtil.dp(act, 10));
        ui.headDot = new View(act);
        hdr.addView(ui.headDot, new LinearLayout.LayoutParams(UiUtil.dp(act, 32), UiUtil.dp(act, 32)));
        ui.headHex = UiUtil.tv(act, "", 15, UiUtil.TEXT, true);
        LinearLayout.LayoutParams hhl = new LinearLayout.LayoutParams(0, -2, 1f);
        hhl.leftMargin = UiUtil.dp(act, 12);
        hdr.addView(ui.headHex, hhl);
        final TextView arrow = UiUtil.tv(act, "Change", 13, UiUtil.SUB, true);
        hdr.addView(arrow);
        col.addView(hdr);

        final LinearLayout acc = new LinearLayout(act);
        acc.setOrientation(LinearLayout.VERTICAL);
        acc.setVisibility(View.GONE);
        col.addView(acc);
        hdr.setOnClickListener(x -> {
            boolean open = acc.getVisibility() != View.VISIBLE;
            acc.setVisibility(open ? View.VISIBLE : View.GONE);
            arrow.setText(open ? "Close" : "Change");
        });

        acc.addView(lab(act, "PRESETS"));
        LinearLayout grid = new LinearLayout(act);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int r = 0; r < COLORS.length; r += 6) {
            LinearLayout row = new LinearLayout(act);
            for (int k = 0; k < 6; k++) {
                int idx = r + k;
                if (idx >= COLORS.length) break;
                final int pc = COLORS[idx];
                View swv = new View(act);
                ui.sw[idx] = swv;
                swv.setOnClickListener(x -> ui.set(pc, 0));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UiUtil.dp(act, 40), 1f);
                int m = UiUtil.dp(act, 4);
                lp.setMargins(m, m, m, m);
                row.addView(swv, lp);
            }
            grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        acc.addView(grid);

        acc.addView(lab(act, "COLOR WHEEL"));
        ui.wheel = new ColorWheel(act);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(UiUtil.dp(act, 250), UiUtil.dp(act, 250));
        wl.gravity = Gravity.CENTER_HORIZONTAL;
        acc.addView(ui.wheel, wl);
        acc.addView(lab(act, "BRIGHTNESS"));
        ui.v = bar(act, 100);
        acc.addView(ui.v);
        ui.wheel.setPick((hu, sa) -> {
            ui.set(Color.HSVToColor(new float[]{hu, sa, Math.max(0.04f, ui.v.getProgress() / 100f)}), 2);
        });
        ui.v.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int pr, boolean user) {
                if (!user) return;
                ui.set(Color.HSVToColor(new float[]{ui.wheel.hue(), ui.wheel.sat(), Math.max(0.04f, pr / 100f)}), 3);
            }
            public void onStartTrackingTouch(SeekBar b) { }
            public void onStopTrackingTouch(SeekBar b) { }
        });

        acc.addView(lab(act, "HEX CODE"));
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
        acc.addView(hr);
        ui.hex.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
            public void onTextChanged(CharSequence s, int a, int b, int n) { }
            public void afterTextChanged(Editable e) {
                if (ui.lock) return;
                Integer c = parseHex(e.toString());
                if (c != null) ui.set(c, 1);
            }
        });

        ui.sample = UiUtil.tv(act, "Preview button", 15, UiUtil.ON_ACCENT, true);
        ui.sample.setGravity(Gravity.CENTER);
        ui.sample.setPadding(UiUtil.dp(act, 20), UiUtil.dp(act, 12), UiUtil.dp(act, 20), UiUtil.dp(act, 12));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
        pl.topMargin = UiUtil.dp(act, 16);
        acc.addView(ui.sample, pl);
        ui.warn = UiUtil.tv(act, "This color is hard to see on the chosen theme.", 12, 0xFFFF5C5C, false);
        ui.warn.setSingleLine(false);
        ui.warn.setPadding(0, UiUtil.dp(act, 8), 0, UiUtil.dp(act, 8));
        acc.addView(ui.warn);
        ui.set(pAccent, 0);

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
