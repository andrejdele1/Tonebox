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

    final Context c;
    public List<Track> items = new ArrayList<>();
    public Actions actions;
    public MusicLibrary.Group removeFrom;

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
        if (removeFrom != null) {
            h.more.setText("\u2212");
            h.more.setTextColor(0xFFFF5C5C);
            h.more.setOnClickListener(x -> {
                Playlists.remove(removeFrom, t);
                if (actions != null) actions.refreshAll();
            });
        } else {
            h.more.setText("\u22EE");
            h.more.setTextColor(UiUtil.SUB);
            h.more.setOnClickListener(x -> menu(x, t));
        }
        return v;
    }

    public void menu(View anchor, final Track t) {
        PopupMenu m = new PopupMenu(c, anchor);
        m.getMenu().add(0, 1, 0, MusicLibrary.isLiked(t) ? "Remove from Liked Songs" : "Add to Liked Songs");
        m.getMenu().add(0, 2, 1, "Add to playlist");
        m.getMenu().add(0, 3, 2, "Play next");
        m.getMenu().add(0, 4, 3, "Change picture");
        if (ImagePicks.has(c, CoverLoader.songKey(t))) m.getMenu().add(0, 5, 4, "Remove picture");
        m.setOnMenuItemClickListener(it -> {
            switch (it.getItemId()) {
                case 1:
                    MusicLibrary.toggleLike(t);
                    notifyDataSetChanged();
                    if (actions != null) actions.refreshAll();
                    break;
                case 2:
                    Dialogs.addToPlaylist(c, t, () -> { if (actions != null) actions.refreshAll(); });
                    break;
                case 3:
                    PlayerState.playNext(c, t);
                    Toast.makeText(c, "Playing next", Toast.LENGTH_SHORT).show();
                    break;
                case 4:
                    if (actions != null) actions.pickImage(CoverLoader.songKey(t));
                    break;
                case 5:
                    ImagePicks.remove(c, CoverLoader.songKey(t));
                    CoverLoader.clear();
                    notifyDataSetChanged();
                    if (actions != null) actions.refreshAll();
                    break;
            }
            return true;
        });
        m.show();
    }
}
