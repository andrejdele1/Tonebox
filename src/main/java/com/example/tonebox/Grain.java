package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;
import java.util.Random;

// a very light film-grain layer; touches pass straight through it
public class Grain extends View {
    static Bitmap tile;
    final Paint p = new Paint();

    public Grain(Context c) {
        super(c);
        if (tile == null) {
            int n = 128;
            int[] px = new int[n * n];
            Random r = new Random(11);
            for (int i = 0; i < px.length; i++) {
                int a = r.nextInt(34);
                int v = r.nextBoolean() ? 255 : 0;
                px[i] = (a << 24) | (v << 16) | (v << 8) | v;
            }
            tile = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888);
        }
        p.setShader(new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    }

    protected void onDraw(Canvas cv) {
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
    }
}
