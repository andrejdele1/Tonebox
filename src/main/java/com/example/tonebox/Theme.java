package com.example.tonebox;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;

public class Theme {
    public static final int SYSTEM = 0, LIGHT = 1, DARK = 2, AMOLED = 3;
    public static final String[] NAMES = {"System", "Light", "Dark", "AMOLED"};
    public static final int[] PRESETS = {
            0xFFFF6B3D, 0xFFFF4D6D, 0xFFE040FB, 0xFF8C6BFF, 0xFF4C8DFF,
            0xFF22C7F2, 0xFF1ED6A4, 0xFF7ED957, 0xFFFFC53D, 0xFFFF9F43};
    // tint of each player style (index = style id; 0 = Classic has none)
    static final int[] SKIN_TINT = {0, 0xFFFF8A3D, 0xFF8C6BFF, 0xFFE040FB, 0xFFFF5FA2};
    public static int mode = DARK, accent = 0xFFFF6B3D;
    public static boolean light, skipScan;
    // when on, the accent color follows the picture of the current song
    public static boolean followCover;
    // film grain on the styles, spinning record cover on Classic, app colors that follow the style
    public static boolean grain = true, vinyl, skinTheme;
    // which style the app colors were built for (to know when the screen must be rebuilt)
    public static int appliedSkin = 0;

    public static int resolve(Context c, int m) {
        if (m != SYSTEM) return m;
        int night = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES ? DARK : LIGHT;
    }

    public static int bgOf(int resolved) {
        return resolved == LIGHT ? 0xFFF5F5F8 : resolved == AMOLED ? 0xFF000000 : 0xFF0E0E11;
    }

    public static double lum(int c) {
        return 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c);
    }

    // text color that is readable on top of the accent color
    public static int onColor(int c) {
        return lum(c) > 140 ? 0xFF101014 : 0xFFFFFFFF;
    }

    public static boolean lowContrast(int accentColor, int resolved) {
        return Math.abs(lum(accentColor) - lum(bgOf(resolved))) < 45;
    }

    public static int blend(int a, int b, float t) {
        int r = (int) (Color.red(a) * (1 - t) + Color.red(b) * t);
        int g = (int) (Color.green(a) * (1 - t) + Color.green(b) * t);
        int bl = (int) (Color.blue(a) * (1 - t) + Color.blue(b) * t);
        return Color.rgb(r, g, bl);
    }

    // softer cover-colored backgrounds in light mode
    public static int tint(int c) {
        return light ? blend(c, 0xFFFFFFFF, 0.62f) : c;
    }

    public static void load(Context c, SharedPreferences sp) {
        mode = sp.getInt("theme_mode", DARK);
        accent = sp.getInt("accent", 0xFFFF6B3D);
        followCover = sp.getBoolean("follow_cover", false);
        grain = sp.getBoolean("grain", true);
        vinyl = sp.getBoolean("vinyl", false);
        skinTheme = sp.getBoolean("skin_theme", false);
        apply(c);
    }

    public static void save(SharedPreferences sp, int m, int a) {
        sp.edit().putInt("theme_mode", m).putInt("accent", a).apply();
    }

    public static void apply(Context c) {
        int m = resolve(c, mode);
        light = m == LIGHT;
        UiUtil.BG = bgOf(m);
        if (m == LIGHT) {
            UiUtil.CARD = 0xFFE8E8EE;
            UiUtil.SHEET = 0xFFFFFFFF;
            UiUtil.LINE = 0xFFCFCFD8;
            UiUtil.TEXT = 0xFF15151A;
            UiUtil.SUB = 0xFF6B6B78;
        } else if (m == AMOLED) {
            UiUtil.CARD = 0xFF141417;
            UiUtil.SHEET = 0xFF111113;
            UiUtil.LINE = 0xFF2E2E36;
            UiUtil.TEXT = 0xFFFFFFFF;
            UiUtil.SUB = 0xFF9A9AA6;
        } else {
            UiUtil.CARD = 0xFF1C1C22;
            UiUtil.SHEET = 0xFF1A1A20;
            UiUtil.LINE = 0xFF3A3A44;
            UiUtil.TEXT = 0xFFF4F4F6;
            UiUtil.SUB = 0xFFA1A1AD;
        }
        // app colors that follow the player style (dark and AMOLED only)
        appliedSkin = skinTheme ? Skin.cur() : 0;
        if (skinTheme && appliedSkin > 0 && appliedSkin < SKIN_TINT.length && m != LIGHT) {
            int tint = SKIN_TINT[appliedSkin];
            if (m != AMOLED) UiUtil.BG = blend(UiUtil.BG, tint, 0.09f);
            UiUtil.CARD = blend(UiUtil.CARD, tint, 0.14f);
            UiUtil.SHEET = blend(UiUtil.SHEET, tint, 0.11f);
            UiUtil.LINE = blend(UiUtil.LINE, tint, 0.14f);
        }
        UiUtil.ACCENT = accent;
        UiUtil.ON_ACCENT = onColor(accent);
    }

    // true when the app colors were built for another style than the one that is selected now
    public static boolean needsRecreate() {
        int want = skinTheme ? Skin.cur() : 0;
        return want != appliedSkin;
    }

    // ---- accent that follows the song's cover ----

    public static void setFollowCover(boolean on) {
        followCover = on;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putBoolean("follow_cover", on).apply();
        if (!on) resetAccent();
    }

    // makes a bright, saturated accent out of the cover's average color (gray covers keep the normal accent)
    public static int vivid(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        if (hsv[1] < 0.12f) return accent;
        hsv[1] = Math.max(0.55f, Math.min(1f, hsv[1]));
        hsv[2] = light ? 0.78f : 0.95f;
        return Color.HSVToColor(hsv);
    }

    public static void setLive(int c) {
        UiUtil.ACCENT = c;
        UiUtil.ON_ACCENT = onColor(c);
    }

    public static void resetAccent() {
        setLive(accent);
    }

    // ---- looks switches ----

    public static void setGrain(boolean on) {
        grain = on;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putBoolean("grain", on).apply();
    }

    public static void setVinyl(boolean on) {
        vinyl = on;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putBoolean("vinyl", on).apply();
    }

    public static void setSkinTheme(boolean on) {
        skinTheme = on;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putBoolean("skin_theme", on).apply();
    }
}
