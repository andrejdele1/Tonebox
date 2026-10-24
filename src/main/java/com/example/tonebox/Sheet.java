package com.example.tonebox;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class Sheet {
    public interface Text { void got(String s); }

    public static class Opt {
        String label;
        int icon = -1;
        boolean red;
        Runnable run;

        public Opt(String label, Runnable run) {
            this.label = label;
            this.run = run;
        }

        public Opt icon(int i) { icon = i; return this; }
        public Opt red() { red = true; return this; }
    }

    static FrameLayout host, scrim;
    static View card;

    public static void init(FrameLayout h) {
        host = h;
        scrim = null;
        card = null;
    }

    public static boolean isOpen() { return scrim != null; }

    public static void dismiss() { close(true); }

    public static void close(boolean animate) {
        if (scrim == null) return;
        final FrameLayout s = scrim;
        final View cd = card;
        scrim = null;
        card = null;
        InputMethodManager m = (InputMethodManager) s.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        m.hideSoftInputFromWindow(s.getWindowToken(), 0);
        if (animate) {
            s.setClickable(false);
            s.animate().alpha(0f).setDuration(180).start();
            cd.animate().translationY(cd.getHeight()).setDuration(180).withEndAction(() -> host.removeView(s)).start();
        } else {
            host.removeView(s);
        }
    }

    public static LinearLayout open(Context c, String title, boolean tall) {
        close(false);
        final FrameLayout sc = new FrameLayout(c);
        sc.setBackgroundColor(0x99000000);
        sc.setClickable(true);
        sc.setOnClickListener(x -> close(true));
        LinearLayout cd = new LinearLayout(c);
        cd.setOrientation(LinearLayout.VERTICAL);
        float r = UiUtil.dp(c, 22);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(UiUtil.SHEET);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        cd.setBackground(bg);
        cd.setClickable(true);
        int p = UiUtil.dp(c, 20);
        cd.setPadding(p, UiUtil.dp(c, 10), p, UiUtil.dp(c, 14));
        View grab = new View(c);
        grab.setBackground(UiUtil.rounded(UiUtil.LINE, UiUtil.dp(c, 2)));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(UiUtil.dp(c, 40), UiUtil.dp(c, 4));
        gl.gravity = Gravity.CENTER_HORIZONTAL;
        cd.addView(grab, gl);
        if (title != null) {
            TextView t = UiUtil.tv(c, title, 19, UiUtil.TEXT, true);
            t.setPadding(0, UiUtil.dp(c, 14), 0, UiUtil.dp(c, 8));
            cd.addView(t);
        }
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        cd.addView(body, new LinearLayout.LayoutParams(-1, tall ? 0 : -2, tall ? 1f : 0f));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, tall ? -1 : -2, Gravity.BOTTOM);
        if (tall) lp.topMargin = UiUtil.dp(c, 64);
        sc.addView(cd, lp);
        host.addView(sc, new FrameLayout.LayoutParams(-1, -1));
        scrim = sc;
        card = cd;
        cd.setTranslationY(c.getResources().getDisplayMetrics().heightPixels);
        cd.animate().translationY(0).setDuration(220).start();
        return body;
    }

    public static View row(Context c, final Opt o) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, UiUtil.dp(c, 4), 0, UiUtil.dp(c, 4));
        int col = o.red ? 0xFFFF5C5C : UiUtil.TEXT;
        if (o.icon >= 0) {
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(Icons.get(o.icon, o.red ? col : UiUtil.SUB));
            r.addView(iv, new LinearLayout.LayoutParams(UiUtil.dp(c, 26), UiUtil.dp(c, 26)));
        }
        TextView t = UiUtil.tv(c, o.label, 16, col, false);
        t.setPadding(o.icon >= 0 ? UiUtil.dp(c, 16) : 0, UiUtil.dp(c, 12), 0, UiUtil.dp(c, 12));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        r.setOnClickListener(x -> {
            close(false);
            if (o.run != null) o.run.run();
        });
        return r;
    }

    public static void menu(Context c, String title, Opt... opts) {
        boolean many = opts.length > 7;
        LinearLayout body = open(c, title, many);
        LinearLayout list = body;
        if (many) {
            ScrollView sv = new ScrollView(c);
            list = new LinearLayout(c);
            list.setOrientation(LinearLayout.VERTICAL);
            sv.addView(list, new FrameLayout.LayoutParams(-1, -2));
            body.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        for (Opt o : opts) list.addView(row(c, o), new LinearLayout.LayoutParams(-1, -2));
    }

    public static TextView button(Context c, String label, boolean primary, boolean red) {
        int tc = primary ? (red ? 0xFFFFFFFF : UiUtil.ON_ACCENT) : (red ? 0xFFFF5C5C : UiUtil.TEXT);
        TextView t = UiUtil.tv(c, label, 15, tc, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(UiUtil.dp(c, 20), UiUtil.dp(c, 12), UiUtil.dp(c, 20), UiUtil.dp(c, 12));
        t.setBackground(UiUtil.rounded(primary ? (red ? 0xFFE5484D : UiUtil.ACCENT) : UiUtil.CARD, UiUtil.dp(c, 24)));
        return t;
    }

    public static LinearLayout buttons(Context c, View left, View right) {
        LinearLayout r = new LinearLayout(c);
        r.setPadding(0, UiUtil.dp(c, 12), 0, 0);
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, -2, 1f);
        a.rightMargin = UiUtil.dp(c, 6);
        LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, -2, 1.4f);
        b.leftMargin = UiUtil.dp(c, 6);
        r.addView(left, a);
        r.addView(right, b);
        return r;
    }

    public static void input(final Context c, String title, String initial, String hint, String ok, final Text cb) {
        LinearLayout body = open(c, title, false);
        final EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setText(initial == null ? "" : initial);
        e.setHint(hint);
        e.setTextColor(UiUtil.TEXT);
        e.setHintTextColor(UiUtil.SUB);
        e.setBackground(UiUtil.rounded(UiUtil.CARD, UiUtil.dp(c, 12)));
        e.setPadding(UiUtil.dp(c, 14), UiUtil.dp(c, 12), UiUtil.dp(c, 14), UiUtil.dp(c, 12));
        e.setSelection(e.getText().length());
        body.addView(e, new LinearLayout.LayoutParams(-1, -2));
        TextView no = button(c, "Cancel", false, false);
        TextView yes = button(c, ok, true, false);
        no.setOnClickListener(x -> close(true));
        yes.setOnClickListener(x -> {
            String s = e.getText().toString();
            close(false);
            cb.got(s);
        });
        body.addView(buttons(c, no, yes), new LinearLayout.LayoutParams(-1, -2));
        e.postDelayed(() -> {
            e.requestFocus();
            InputMethodManager m = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
            m.showSoftInput(e, 0);
        }, 260);
    }

    public static void confirm(Context c, String title, String msg, String ok, String cancel, boolean red, final Runnable run) {
        LinearLayout body = open(c, title, false);
        TextView m = UiUtil.tv(c, msg, 15, UiUtil.SUB, false);
        m.setSingleLine(false);
        m.setPadding(0, UiUtil.dp(c, 2), 0, UiUtil.dp(c, 6));
        body.addView(m);
        TextView no = button(c, cancel, false, false);
        TextView yes = button(c, ok, true, red);
        no.setOnClickListener(x -> close(true));
        yes.setOnClickListener(x -> {
            close(false);
            if (run != null) run.run();
        });
        body.addView(buttons(c, no, yes), new LinearLayout.LayoutParams(-1, -2));
    }
                                                                           }
