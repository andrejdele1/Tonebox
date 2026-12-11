package com.example.tonebox;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class SongAdapter extends BaseAdapter {
    public interface Actions {
        void pickImage(String key);
        void refreshAll();
    }

    public interface Mover { void move(int pos, int dir); }

    public interface Taps {
        void tap(int pos);
        void hold(View v, int pos);
    }

    final Context c;
    public List<Track> items = new ArrayList<>();
    public Actions actions;
    public Mover mover;
    public Taps taps;
    public boolean reorder;
    public MusicLibrary.Group removeFrom;

    public SongAdapter(Context c) { this.c = c; }

    public int getCount() { return items.size(); }
    public Object getItem(int i) { return items.get(i); }
    public long getItemId(int i) { return i; }

    static class H { ImageView iv; TextView title, artist; PlayingBars bars; ImageButton up, down, more; }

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
            h.bars = new PlayingBars(c);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(UiUtil.dp(c, 18), UiUtil.dp(c, 16));
            bl.rightMargin = UiUtil.dp(c, 2);
            row.addView(h.bars, bl);
            h.up = Icons.button(c, Icons.UP, 40, UiUtil.TEXT);
            h.down = Icons.button(c, Icons.DOWN, 40, UiUtil.TEXT);
            row.addView(h.up, new LinearLayout.LayoutParams(UiUtil.dp(c, 40), UiUtil.dp(c, 40)));
            row.addView(h.down, new LinearLayout.LayoutParams(UiUtil.dp(c, 40), UiUtil.dp(c, 40)));
            h.more = Icons.button(c, Icons.MORE, 44, UiUtil.SUB);
            row.addView(h.more, new LinearLayout.LayoutParams(UiUtil.dp(c, 44), UiUtil.dp(c, 44)));
            row.setTag(h);
            v = row;
        } else {
            h = (H) v.getTag();
        }
        final Track t = items.get(pos);
        Track cur = PlayerState.current();
        boolean isCur = cur != null && cur.id == t.id;
        boolean rm = removeFrom != null;
        h.title.setText(t.title);
        h.title.setTextColor(isCur ? UiUtil.ACCENT : UiUtil.TEXT);
        h.artist.setText(t.artistRaw);
        h.iv.setBackgroundColor(UiUtil.hashColor(t.album));
        CoverLoader.load(h.iv, CoverLoader.albumKey(t), t, 120);
        h.bars.setVisibility(isCur ? View.VISIBLE : View.GONE);
        h.bars.setActive(isCur && PlayerState.playing);
        h.up.setVisibility(reorder ? View.VISIBLE : View.GONE);
        h.down.setVisibility(reorder ? View.VISIBLE : View.GONE);
        h.up.setOnClickListener(x -> { if (mover != null) mover.move(pos, -1); });
        h.down.setOnClickListener(x -> { if (mover != null) mover.move(pos, 1); });
        h.more.setVisibility(reorder && !rm ? View.GONE : View.VISIBLE);
        if (rm) {
            Icons.set(h.more, Icons.MINUS, 0xFFFF5C5C);
            h.more.setOnClickListener(x -> {
                Playlists.remove(removeFrom, t);
                if (actions != null) actions.refreshAll();
            });
        } else {
            Icons.set(h.more, Icons.MORE, UiUtil.SUB);
            h.more.setOnClickListener(x -> menu(x, t));
        }
        v.setOnClickListener(x -> { if (taps != null) taps.tap(pos); });
        v.setOnLongClickListener(x -> {
            if (taps != null) taps.hold(x, pos);
            return true;
        });
        return v;
    }

    public void menu(View anchor, final Track t) {
        List<Sheet.Opt> o = new ArrayList<>();
        final boolean liked = MusicLibrary.isLiked(t);
        o.add(new Sheet.Opt(liked ? "Remove from Liked Songs" : "Add to Liked Songs", () -> {
            MusicLibrary.toggleLike(t);
            notifyDataSetChanged();
            if (actions != null) actions.refreshAll();
        }).icon(liked ? Icons.HEART : Icons.HEART_O));
        o.add(new Sheet.Opt("Add to playlist", () -> Dialogs.addToPlaylist(c, t, () -> {
            if (actions != null) actions.refreshAll();
        })).icon(Icons.PLUS));
        o.add(new Sheet.Opt("Play next", () -> {
            PlayerState.playNext(c, t);
            Toast.makeText(c, "Playing next", Toast.LENGTH_SHORT).show();
        }).icon(Icons.NEXT));
        o.add(new Sheet.Opt("Add to queue", () -> {
            PlayerState.addToQueue(c, t);
            Toast.makeText(c, "Added to queue", Toast.LENGTH_SHORT).show();
        }).icon(Icons.QUEUE));
        o.add(new Sheet.Opt("Song info", () -> InfoSheet.open(c, t)).icon(Icons.INFO));
        o.add(new Sheet.Opt("Edit info", () -> EditSheet.song(c, t, () -> {
            notifyDataSetChanged();
            if (actions != null) actions.refreshAll();
        })).icon(Icons.SLIDERS));
        o.add(new Sheet.Opt("Change picture", () -> {
            if (actions != null) actions.pickImage(CoverLoader.songKey(t));
        }).icon(Icons.PALETTE));
        if (ImagePicks.has(c, CoverLoader.songKey(t))) {
            o.add(new Sheet.Opt("Remove picture", () -> {
                ImagePicks.remove(c, CoverLoader.songKey(t));
                CoverLoader.clear();
                notifyDataSetChanged();
                if (actions != null) actions.refreshAll();
            }).icon(Icons.CLOSE));
        }
        Sheet.menu(c, t.title, o.toArray(new Sheet.Opt[0]));
    }
}
