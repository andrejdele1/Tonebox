package com.example.tonebox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

// the "frosted glass" look for the mini player and the bottom tabs:
// a slightly see-through body, a soft light fade from the top and a thin bright edge
public class Glass {
    public static class Bg extends Drawable {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float line;
        int tint;

        public Bg(Context c) {
            line = Math.max(1f, UiUtil.dp(c, 1));
        }

        // color of the current song's cover (0 = none)
        public void setTint(int t) {
            tint = t;
            invalidateSelf();
        }

        public void draw(Canvas c) {
            Rect b = getBounds();
            int body = tint == 0 ? UiUtil.CARD : Theme.blend(UiUtil.CARD, tint, 0.34f);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor((body & 0xFFFFFF) | 0xEE000000);
            c.drawRect(b, p);
            int hi = Theme.light ? 0x66FFFFFF : 0x22FFFFFF;
            p.setShader(new LinearGradient(0, b.top, 0, b.bottom, hi, hi & 0xFFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(b, p);
            p.setShader(null);
            p.setColor(Theme.light ? UiUtil.LINE : 0x30FFFFFF);
            c.drawRect(b.left, b.top, b.right, b.top + line, p);
        }

        public void setAlpha(int a) { p.setAlpha(a); }
        public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
