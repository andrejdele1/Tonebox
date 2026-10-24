package com.example.tonebox;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

public class Covers {
    static int hue(String s) {
        return (s == null ? 0 : s.hashCode() & 0x7fffffff) % 360;
    }

    public static int color(String s) {
        return Color.HSVToColor(new float[]{hue(s), 0.5f, 0.42f});
    }

    public static Drawable gen(String label) { return new Cv(label); }

    static class Cv extends Drawable {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final int c1, c2;
        final String ch;
        Shader sh;

        Cv(String label) {
            float h = hue(label);
            c1 = Color.HSVToColor(new float[]{h, 0.55f, 0.85f});
            c2 = Color.HSVToColor(new float[]{(h + 45) % 360, 0.7f, 0.38f});
            String first = "\u266A";
            if (label != null) {
                for (int i = 0; i < label.length(); i++) {
                    char x = label.charAt(i);
                    if (Character.isLetterOrDigit(x)) {
                        first = String.valueOf(Character.toUpperCase(x));
                        break;
                    }
                }
            }
            ch = first;
        }

        protected void onBoundsChange(Rect b) {
            sh = new LinearGradient(b.left, b.top, b.right, b.bottom, c1, c2, Shader.TileMode.CLAMP);
        }

        public void draw(Canvas c) {
            Rect b = getBounds();
            if (sh == null) onBoundsChange(b);
            p.setShader(sh);
            c.drawRect(b, p);
            p.setShader(null);
            p.setColor(0x66FFFFFF);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextSize(Math.min(b.width(), b.height()) * 0.5f);
            c.drawText(ch, b.exactCenterX(), b.exactCenterY() - (p.ascent() + p.descent()) / 2f, p);
        }

        public void setAlpha(int a) { p.setAlpha(a); }
        public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
