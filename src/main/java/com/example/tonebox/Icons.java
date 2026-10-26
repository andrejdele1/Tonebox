package com.example.tonebox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.widget.ImageButton;
import android.widget.ImageView;

public class Icons {
    public static final int PLAY = 0, PAUSE = 1, NEXT = 2, PREV = 3, SHUFFLE = 4, REPEAT = 5, REPEAT1 = 6,
            HEART = 7, HEART_O = 8, SEARCH = 9, PLUS = 10, MORE = 11, STATS = 12, MOON = 13, SLIDERS = 14,
            BACK = 15, CLOSE = 16, BACK15 = 17, FWD15 = 18, DOWN = 19, UP = 20, PALETTE = 21,
            CHECK = 22, MINUS = 23, CIRCLE = 24, HOME = 25, LIB = 26, QUEUE = 27, INFO = 28;

    public static Drawable get(int type, int color) { return new Ic(type, color); }

    public static ImageButton button(Context c, int type, int sizeDp, int color) {
        ImageButton b = new ImageButton(c);
        b.setImageDrawable(new Ic(type, color));
        b.setBackgroundColor(0);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int p = UiUtil.dp(c, sizeDp * 0.18f);
        b.setPadding(p, p, p, p);
        return b;
    }

    public static void set(ImageButton b, int type, int color) {
        b.setImageDrawable(new Ic(type, color));
    }

    static class Ic extends Drawable {
        final int type;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Ic(int t, int color) {
            type = t;
            p.setColor(color);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        void stroke(float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); }
        void fill() { p.setStyle(Paint.Style.FILL); }
        void fillRound() { p.setStyle(Paint.Style.FILL_AND_STROKE); p.setStrokeWidth(2f); }

        public void draw(Canvas c) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height()) / 24f;
            c.save();
            c.translate(b.left + (b.width() - 24 * s) / 2f, b.top + (b.height() - 24 * s) / 2f);
            c.scale(s, s);
            shape(c);
            c.restore();
        }

        void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3) {
            Path t = new Path();
            t.moveTo(x1, y1);
            t.lineTo(x2, y2);
            t.lineTo(x3, y3);
            t.close();
            c.drawPath(t, p);
        }

        Path heart() {
            Path h = new Path();
            h.moveTo(12, 21.35f);
            h.lineTo(10.55f, 20.03f);
            h.cubicTo(5.4f, 15.36f, 2, 12.28f, 2, 8.5f);
            h.cubicTo(2, 5.42f, 4.42f, 3, 7.5f, 3);
            h.cubicTo(9.24f, 3, 10.91f, 3.81f, 12, 5.09f);
            h.cubicTo(13.09f, 3.81f, 14.76f, 3, 16.5f, 3);
            h.cubicTo(19.58f, 3, 22, 5.42f, 22, 8.5f);
            h.cubicTo(22, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f);
            h.lineTo(12, 21.35f);
            h.close();
            return h;
        }

        void line(Canvas c, float a, float b, float x, float y) { c.drawLine(a, b, x, y, p); }

        void shape(Canvas c) {
            switch (type) {
                case PLAY:
                    fillRound();
                    tri(c, 8.5f, 5.5f, 18f, 12f, 8.5f, 18.5f);
                    break;
                case PAUSE:
                    fill();
                    c.drawRoundRect(new RectF(6, 5, 10, 19), 1.5f, 1.5f, p);
                    c.drawRoundRect(new RectF(14, 5, 18, 19), 1.5f, 1.5f, p);
                    break;
                case NEXT:
                    fillRound();
                    tri(c, 6.5f, 6.5f, 15f, 12f, 6.5f, 17.5f);
                    fill();
                    c.drawRoundRect(new RectF(16.5f, 6, 18.5f, 18), 1f, 1f, p);
                    break;
                case PREV:
                    fillRound();
                    tri(c, 17.5f, 6.5f, 9f, 12f, 17.5f, 17.5f);
                    fill();
                    c.drawRoundRect(new RectF(5.5f, 6, 7.5f, 18), 1f, 1f, p);
                    break;
                case SHUFFLE: {
                    stroke(2f);
                    Path a = new Path();
                    a.moveTo(4, 17);
                    a.cubicTo(10, 17, 12, 7, 18, 7);
                    c.drawPath(a, p);
                    Path b = new Path();
                    b.moveTo(4, 7);
                    b.cubicTo(10, 7, 12, 17, 18, 17);
                    c.drawPath(b, p);
                    line(c, 16, 4, 19.5f, 7);
                    line(c, 19.5f, 7, 16, 10);
                    line(c, 16, 14, 19.5f, 17);
                    line(c, 19.5f, 17, 16, 20);
                    break;
                }
                case REPEAT:
                case REPEAT1:
                    stroke(2f);
                    c.drawRoundRect(new RectF(4, 6, 20, 18), 4, 4, p);
                    line(c, 15, 3, 18, 6);
                    line(c, 18, 6, 15, 9);
                    line(c, 9, 15, 6, 18);
                    line(c, 6, 18, 9, 21);
                    if (type == REPEAT1) {
                        line(c, 12, 9.5f, 12, 14.5f);
                        line(c, 10.6f, 10.8f, 12, 9.5f);
                    }
                    break;
                case HEART:
                    fill();
                    c.drawPath(heart(), p);
                    break;
                case HEART_O:
                    stroke(2f);
                    c.drawPath(heart(), p);
                    break;
                case SEARCH:
                    stroke(2.2f);
                    c.drawCircle(10.5f, 10.5f, 6f, p);
                    line(c, 15, 15, 20, 20);
                    break;
                case PLUS:
                    stroke(2.4f);
                    line(c, 12, 5, 12, 19);
                    line(c, 5, 12, 19, 12);
                    break;
                case MORE:
                    fill();
                    c.drawCircle(12, 5.5f, 1.9f, p);
                    c.drawCircle(12, 12, 1.9f, p);
                    c.drawCircle(12, 18.5f, 1.9f, p);
                    break;
                case STATS:
                    fill();
                    c.drawRoundRect(new RectF(5, 12, 8.5f, 19), 1.2f, 1.2f, p);
                    c.drawRoundRect(new RectF(10.2f, 6, 13.8f, 19), 1.2f, 1.2f, p);
                    c.drawRoundRect(new RectF(15.5f, 9, 19, 19), 1.2f, 1.2f, p);
                    break;
                case MOON: {
                    Path a = new Path();
                    a.addCircle(11, 12, 8, Path.Direction.CW);
                    Path b = new Path();
                    b.addCircle(15.5f, 9, 7.2f, Path.Direction.CW);
                    a.op(b, Path.Op.DIFFERENCE);
                    fill();
                    c.drawPath(a, p);
                    break;
                }
                case SLIDERS:
                    stroke(2f);
                    line(c, 6, 4, 6, 20);
                    line(c, 12, 4, 12, 20);
                    line(c, 18, 4, 18, 20);
                    fill();
                    c.drawCircle(6, 14, 2.7f, p);
                    c.drawCircle(12, 9, 2.7f, p);
                    c.drawCircle(18, 15, 2.7f, p);
                    break;
                case BACK:
                    stroke(2.2f);
                    line(c, 19, 12, 5, 12);
                    line(c, 11, 6, 5, 12);
                    line(c, 5, 12, 11, 18);
                    break;
                case CLOSE:
                    stroke(2.4f);
                    line(c, 6, 6, 18, 18);
                    line(c, 18, 6, 6, 18);
                    break;
                case BACK15:
                case FWD15:
                    c.save();
                    if (type == BACK15) c.scale(-1, 1, 12, 12);
                    stroke(2f);
                    c.drawArc(new RectF(4.5f, 5.5f, 19.5f, 20.5f), -60, 300, false, p);
                    fill();
                    tri(c, 10.85f, 5.0f, 9.35f, 8.4f, 7.15f, 4.6f);
                    c.restore();
                    fill();
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTypeface(Typeface.DEFAULT_BOLD);
                    p.setTextSize(7.5f);
                    c.drawText("15", 12, 16.2f, p);
                    break;
                case DOWN:
                    stroke(2.4f);
                    line(c, 6, 9, 12, 15);
                    line(c, 12, 15, 18, 9);
                    break;
                case UP:
                    stroke(2.4f);
                    line(c, 6, 15, 12, 9);
                    line(c, 12, 9, 18, 15);
                    break;
                case PALETTE:
                    stroke(2f);
                    c.drawCircle(12, 12, 8.5f, p);
                    fill();
                    c.drawCircle(8.6f, 10.2f, 1.5f, p);
                    c.drawCircle(12, 7.6f, 1.5f, p);
                    c.drawCircle(15.4f, 10.2f, 1.5f, p);
                    c.drawCircle(9.6f, 14.6f, 1.5f, p);
                    break;
                case CHECK:
                    stroke(2.6f);
                    line(c, 5, 12.5f, 10, 17.5f);
                    line(c, 10, 17.5f, 19, 7);
                    break;
                case MINUS:
                    stroke(2.6f);
                    line(c, 6, 12, 18, 12);
                    break;
                case CIRCLE:
                    stroke(2f);
                    c.drawCircle(12, 12, 8.5f, p);
                    break;
                case HOME: {
                    fill();
                    Path h = new Path();
                    h.moveTo(12, 3.5f);
                    h.lineTo(2.5f, 12);
                    h.lineTo(5.5f, 12);
                    h.lineTo(5.5f, 20);
                    h.lineTo(10, 20);
                    h.lineTo(10, 14.5f);
                    h.lineTo(14, 14.5f);
                    h.lineTo(14, 20);
                    h.lineTo(18.5f, 20);
                    h.lineTo(18.5f, 12);
                    h.lineTo(21.5f, 12);
                    h.close();
                    c.drawPath(h, p);
                    break;
                }
                case LIB:
                    fill();
                    c.drawRoundRect(new RectF(4, 5, 7.5f, 19), 1.2f, 1.2f, p);
                    c.drawRoundRect(new RectF(9.5f, 5, 13, 19), 1.2f, 1.2f, p);
                    c.save();
                    c.rotate(-18, 18, 12);
                    c.drawRoundRect(new RectF(15.2f, 5, 18.7f, 19), 1.2f, 1.2f, p);
                    c.restore();
                    break;
                case QUEUE:
                    stroke(2.2f);
                    line(c, 4, 7, 15, 7);
                    line(c, 4, 12, 15, 12);
                    line(c, 4, 17, 10, 17);
                    fillRound();
                    tri(c, 16, 13.5f, 21, 17, 16, 20.5f);
                    break;
                case INFO:
                    stroke(2f);
                    c.drawCircle(12, 12, 8.5f, p);
                    line(c, 12, 11, 12, 16.5f);
                    fill();
                    c.drawCircle(12, 7.9f, 1.3f, p);
                    break;
                default:
                    break;
            }
        }

        public void setAlpha(int a) { p.setAlpha(a); }
        public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
