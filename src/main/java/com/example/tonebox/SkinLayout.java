package com.example.tonebox;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

public class SkinLayout extends ViewGroup {
    int skin = 1;

    public SkinLayout(Context c) {
        super(c);
    }

    public void setSkin(int s) {
        skin = s;
        requestLayout();
    }

    protected void onMeasure(int wm, int hm) {
        int w = MeasureSpec.getSize(wm);
        int h = MeasureSpec.getSize(hm);
        setMeasuredDimension(w, h);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            float[] f = Skin.r(skin, i);
            int cw = (int) (f[2] * w);
            int ch = (int) (f[3] * h);
            if (i == Skin.COVER) {
                cw = Math.min(cw, ch);
                ch = cw;
            }
            v.measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY));
        }
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        int h = b - t;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            float[] f = Skin.r(skin, i);
            int x = (int) (f[0] * w);
            int y = (int) (f[1] * h);
            if (i == Skin.COVER) {
                x += ((int) (f[2] * w) - v.getMeasuredWidth()) / 2;
                y += ((int) (f[3] * h) - v.getMeasuredHeight()) / 2;
            }
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        }
    }
}
