package com.example.tonebox;

import android.content.Context;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

public class NavBar extends LinearLayout {
    public interface Pick { void pick(int i); }

    static final int[] TYPES = {Icons.HOME, Icons.LIB, Icons.STATS};
    static final String[] NAMES = {"Home", "Library", "Stats"};
    final ImageButton[] ic = new ImageButton[3];
    final TextView[] lb = new TextView[3];

    public NavBar(Context c, final Pick p) {
        super(c);
        setBackground(new Glass.Bg(c));
        setPadding(0, UiUtil.dp(c, 4), 0, UiUtil.dp(c, 2));
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            ic[i] = Icons.button(c, TYPES[i], 36, UiUtil.SUB);
            ic[i].setClickable(false);
            ic[i].setFocusable(false);
            cell.addView(ic[i], new LayoutParams(UiUtil.dp(c, 36), UiUtil.dp(c, 32)));
            lb[i] = UiUtil.tv(c, NAMES[i], 11, UiUtil.SUB, true);
            lb[i].setGravity(Gravity.CENTER);
            cell.addView(lb[i]);
            cell.setOnClickListener(x -> {
                Motion.tick(x);
                p.pick(idx);
            });
            Motion.press(cell);
            addView(cell, new LayoutParams(0, -2, 1f));
        }
    }

    public void select(int s) {
        for (int i = 0; i < 3; i++) {
            int col = i == s ? UiUtil.ACCENT : UiUtil.SUB;
            Icons.set(ic[i], TYPES[i], col);
            lb[i].setTextColor(col);
        }
    }
}
