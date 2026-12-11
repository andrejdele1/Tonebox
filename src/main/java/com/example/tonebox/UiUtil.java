package com.example.tonebox;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

public class UiUtil {
    public static int BG = 0xFF0E0E11, CARD = 0xFF1C1C22, SHEET = 0xFF1A1A20, LINE = 0xFF3A3A44,
            TEXT = 0xFFF4F4F6, SUB = 0xFFA1A1AD, ACCENT = 0xFFFF6B3D, ON_ACCENT = 0xFF101014;

    // heavy font for big titles and numbers
    public static final Typeface HEAD = Typeface.create("sans-serif-black", Typeface.NORMAL);

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(sp >= 20 ? HEAD : Typeface.DEFAULT_BOLD);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    public static GradientDrawable rounded(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static void clip(View v, final boolean oval, final float radiusPx) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View vw, Outline o) {
                if (oval) o.setOval(0, 0, vw.getWidth(), vw.getHeight());
                else o.setRoundRect(0, 0, vw.getWidth(), vw.getHeight(), radiusPx);
            }
        });
    }

    public static String time(long ms) {
        long s = Math.max(0, ms) / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    public static int hashColor(String s) {
        int h = (s == null ? 0 : s.hashCode()) & 0x7fffffff;
        return Color.HSVToColor(new float[]{h % 360, 0.35f, 0.38f});
    }

    public static ImageView cover(Context c) {
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        return iv;
    }

    public static ImageButton icon(Context c, int res, int sizeDp) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(res);
        b.setColorFilter(TEXT);
        b.setBackgroundColor(0);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int p = dp(c, sizeDp / 4f);
        b.setPadding(p, p, p, p);
        return b;
    }

    public static TextView pill(Context c, String s) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
        selectPill(t, false);
        return t;
    }

    public static void selectPill(TextView t, boolean sel) {
        t.setBackground(rounded(sel ? ACCENT : CARD, dp(t.getContext(), 20)));
        t.setTextColor(sel ? ON_ACCENT : TEXT);
    }
}
