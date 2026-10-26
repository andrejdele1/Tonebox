package com.example.tonebox;

import android.view.MotionEvent;
import android.view.View;

public class Motion {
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
