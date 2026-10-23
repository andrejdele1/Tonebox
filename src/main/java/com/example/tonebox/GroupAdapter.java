package com.example.tonebox;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class GroupAdapter extends BaseAdapter {
    public interface OnGroup {
        void click(MusicLibrary.Group g);
        void longClick(MusicLibrary.Group g);
    }

    static class Cell { View root; ImageView iv; TextView heart, name, sub; }

    final Context c;
    final boolean grid, round;
    final int per, tile;
    final OnGroup cb;
    public List<MusicLibrary.Group> items = new ArrayList<>();

    public GroupAdapter(Context c, boolean grid, boolean round, OnGroup cb) {
        this.c = c;
        this.grid = grid;
        this.round = round;
        this.cb = cb;
        per = grid ? 3 : 1;
        int w = c.getResources().getDisplayMetrics().widthPixels;
        tile = (w - UiUtil.dp(c, 20)) / 3 - UiUtil.dp(c, 12);
    }

    public int getCount() { return (items.size() + per - 1) / per; }
    public Object getItem(int i) { return null; }
    public long getItemId(int i) { return i; }

    Cell makeCell() {
        Cell h = new Cell();
        FrameLayout box = new FrameLayout(c);
        h.iv = UiUtil.cover(c);
        box.addView(h.iv, new FrameLayout.LayoutParams(-1, -1));
        h.heart = UiUtil.tv(c, "\u2665", grid ? 34 : 22, 0xFFFFFFFF, true);
        h.heart.setGravity(Gravity.CENTER);
        box.addView(h.heart, new FrameLayout.LayoutParams(-1, -1));
        UiUtil.clip(box, round, UiUtil.dp(c, 8));
        h.name = UiUtil.tv(c, "", 14, UiUtil.TEXT, true);
        h.sub = UiUtil.tv(c, "", 12, UiUtil.SUB, false);
        LinearLayout root = new LinearLayout(c);
        if (grid) {
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(UiUtil.dp(c, 6), UiUtil.dp(c, 6), UiUtil.dp(c, 6), UiUtil.dp(c, 6));
            root.addView(box, new LinearLayout.LayoutParams(tile, tile));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = UiUtil.dp(c, 6);
            root.addView(h.name, lp);
            root.addView(h.sub);
        } else {
            root.setGravity(Gravity.CENTER_VERTICAL);
            root.setPadding(UiUtil.dp(c, 16), UiUtil.dp(c, 6), UiUtil.dp(c, 16), UiUtil.dp(c, 6));
            root.addView(box, new LinearLayout.LayoutParams(UiUtil.dp(c, 56), UiUtil.dp(c, 56)));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(UiUtil.dp(c, 12), 0, 0, 0);
            col.addView(h.name);
            col.addView(h.sub);
            root.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        h.root = root;
        return h;
    }

    void bind(Cell h, final MusicLibrary.Group g) {
        h.name.setText(g.name);
        h.sub.setText(g.sub);
        if (g.liked) {
            h.iv.setTag(null);
            h.iv.setImageDrawable(null);
            h.iv.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF6D5BFF, 0xFF3EC6FF}));
            h.heart.setVisibility(View.VISIBLE);
        } else {
            h.heart.setVisibility(View.GONE);
            h.iv.setBackgroundColor(UiUtil.hashColor(g.name));
            CoverLoader.load(h.iv, g.key, g.tracks.isEmpty() ? null : g.tracks.get(0), 300);
        }
        h.root.setOnClickListener(x -> cb.click(g));
        h.root.setOnLongClickListener(x -> { cb.longClick(g); return true; });
    }

    public View getView(int pos, View v, ViewGroup parent) {
        Cell[] cells;
        if (v == null) {
            LinearLayout row = new LinearLayout(c);
            cells = new Cell[per];
            for (int i = 0; i < per; i++) {
                cells[i] = makeCell();
                row.addView(cells[i].root, grid ? new LinearLayout.LayoutParams(0, -2, 1f) : new LinearLayout.LayoutParams(-1, -2));
            }
            row.setTag(cells);
            v = row;
        } else {
            cells = (Cell[]) v.getTag();
        }
        for (int i = 0; i < per; i++) {
            int idx = pos * per + i;
            if (idx >= items.size()) {
                cells[i].root.setVisibility(View.INVISIBLE);
                continue;
            }
            cells[i].root.setVisibility(View.VISIBLE);
            bind(cells[i], items.get(idx));
        }
        return v;
    }
}
