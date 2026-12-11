package com.example.tonebox;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

// the short logo animation when the app opens (once per app start)
public class Launch {
    static boolean done;

    public static void play(final FrameLayout root) {
        if (done) return;
        done = true;
        if (Skin.reduce()) return;
        Context c = root.getContext();
        final FrameLayout ov = new FrameLayout(c);
        ov.setBackgroundColor(UiUtil.BG);
        ov.setClickable(true);

        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView name = UiUtil.tv(c, "Tonebox", 36, UiUtil.TEXT, true);
        name.setGravity(Gravity.CENTER);
        box.addView(name, new LinearLayout.LayoutParams(-2, -2));
        final View bar = new View(c);
        bar.setBackground(UiUtil.rounded(UiUtil.ACCENT, UiUtil.dp(c, 3)));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(UiUtil.dp(c, 64), UiUtil.dp(c, 5));
        bl.topMargin = UiUtil.dp(c, 10);
        box.addView(bar, bl);
        ov.addView(box, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        root.addView(ov, new FrameLayout.LayoutParams(-1, -1));

        box.setAlpha(0f);
        box.setScaleX(0.86f);
        box.setScaleY(0.86f);
        bar.setScaleX(0f);
        ov.post(() -> {
            box.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator(1.5f)).start();
            bar.animate().scaleX(1f).setStartDelay(160).setDuration(420)
                    .setInterpolator(new DecelerateInterpolator(1.5f)).start();
            ov.animate().alpha(0f).setStartDelay(900).setDuration(300)
                    .withEndAction(() -> root.removeView(ov)).start();
        });
    }
}
