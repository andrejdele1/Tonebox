package com.example.tonebox;

import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

public class Motion {
    // where the mini player's cover is on screen (the player screen grows out of this point)
    public static int px = -1, py = -1;

    public static void setPivot(View v) {
        try {
            int[] l = new int[2];
            v.getLocationOnScreen(l);
            px = l[0] + v.getWidth() / 2;
            py = l[1] + v.getHeight() / 2;
        } catch (Exception e) {
            px = -1;
            py = -1;
        }
    }

    // a small buzz for buttons (follows the phone's touch-feedback setting)
    public static void buzz(View v) {
        try {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        } catch (Exception e) { }
    }

    // a lighter tick, used when you start / finish dragging the seek bar
    public static void tick(View v) {
        try {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        } catch (Exception e) { }
    }

    // the view shrinks slightly while pressed
    public static void press(View v) {
        v.setOnTouchListener((x, e) -> {
            int a = e.getAction();
            if (a == MotionEvent.ACTION_DOWN) {
                x.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                x.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
            }
            return false;
        });
    }

    // quick grow-and-back, used when you like a song
    public static void pop(final View v) {
        v.animate().scaleX(1.35f).scaleY(1.35f).setDuration(110)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()).start();
    }
}
