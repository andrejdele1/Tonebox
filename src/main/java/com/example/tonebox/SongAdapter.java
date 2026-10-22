package com.example.tonebox;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class SongAdapter extends BaseAdapter {
    final Context c;
    public List<Track> items = new ArrayList<>();
    public Runnable onLike;

    public SongAdapter(Context c) { this.c = c; }

    public int getCount() { return items.size(); }
    public Object getItem(int i) { return items.get(i); }
    public long getItemId(int i) { return i; }

    static class H { ImageView iv; TextView title, artist, more; }

    public View getView(int pos, View v, ViewGroup parent) {
        H h;
        if (v == null) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UiUtil.dp(c, 16), UiUtil.dp(c, 6), UiUtil.dp(c, 4), UiUtil.dp(c, 6));
            h = new H();
            h.iv = UiUtil.cover(c);
            UiUtil.clip(h.iv, false, UiUtil.dp(c, 6));
            row.addView(h.iv, new LinearLayout.LayoutParams(UiUtil.dp(c, 48), UiUtil.dp(c, 48)));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(UiUtil.dp(c, 12), 0, UiUtil.dp(c, 8), 0);
            h.title = UiUtil.tv(c, "", 16, UiUtil.TEXT, true);
            h.artist = UiUtil.tv(c, "", 13, UiUtil.SUB, false);
            col.addView(h.title);
            col.addView(h.artist);
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            h.more = UiUtil.tv(c, "\u22EE", 22, UiUtil.SUB, true);
            h.more.setPadding(UiUtil.dp(c, 12), UiUtil.dp(c, 8), UiUtil.dp(c, 12), UiUtil.dp(c, 8));
            row.addView(h.more);
            row.setTag(h);
            v = row;
        } else {
            h = (H) v.getTag();
        }
        final Track t = items.get(pos);
        Track cur = PlayerState.current();
        h.title.setText(t.title);
        h.title.setTextColor(cur != null && cur.id == t.id ? UiUtil.ACCENT : UiUtil.TEXT);
        h.artist.setText(t.artistRaw);
        h.iv.setBackgroundColor(UiUtil.hashColor(t.album));
        CoverLoader.load(h.iv, CoverLoader.albumKey(t), t, 120);
        h.more.setOnClickListener(x -> menu(x, t));
        return v;
    }

    void menu(View anchor, final Track t) {
        PopupMenu m = new PopupMenu(c, anchor);
        m.getMenu().add(0, 1, 0, MusicLibrary.isLiked(t) ? "Remove from Liked Songs" : "Add to Liked Songs");
        m.getMenu().add(0, 2, 1, "Play next");
        m.setOnMenuItemClickListener(it -> {
            if (it.getItemId() == 1) {
                MusicLibrary.toggleLike(t);
                notifyDataSetChanged();
                if (onLike != null) onLike.run();
            } else {
                PlayerState.playNext(c, t);
                Toast.makeText(c, "Playing next", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        m.show();
    }

    public static class Groups extends BaseAdapter {
        final Context c;
        public List<MusicLibrary.Group> items = new ArrayList<>();
        final boolean grid, round;
        final int tile;

        public Groups(Context c, boolean grid, boolean round) {
            this.c = c;
            this.grid = grid;
            this.round = round;
            int w = c.getResources().getDisplayMetrics().widthPixels;
            tile = (w - UiUtil.dp(c, 20)) / 3 - UiUtil.dp(c, 12);
        }

        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return i; }

        static class GH { ImageView iv; TextView heart, name, sub; }

        public View getView(int pos, View v, ViewGroup parent) {
            GH h;
            if (v == null) {
                h = new GH();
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
                root.setTag(h);
                v = root;
            } else {
                h = (GH) v.getTag();
            }
            MusicLibrary.Group g = items.get(pos);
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
                CoverLoader.load(h.iv, g.key, g.tracks.get(0), 300);
            }
            return v;
        }
    }
                  }
