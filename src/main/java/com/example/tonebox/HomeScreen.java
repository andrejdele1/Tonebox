package com.example.tonebox;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class HomeScreen extends ScrollView {
    public interface Opener { void open(MusicLibrary.Group g); }

    static class Card {
        LinearLayout root;
        ImageView iv;
    }

    final Activity act;
    final Opener opener;
    final LinearLayout content;

    int d(float v) { return UiUtil.dp(act, v); }

    public HomeScreen(Activity a, Opener o) {
        super(a);
        act = a;
        opener = o;
        setBackgroundColor(UiUtil.BG);
        content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        addView(content, new FrameLayout.LayoutParams(-1, -2));
        refresh();
    }

    String greet() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h < 5 ? "Good night" : h < 12 ? "Good morning" : h < 18 ? "Good afternoon" : "Good evening";
    }

    public void refresh() {
        content.removeAllViews();
        LinearLayout top = new LinearLayout(act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(d(20), d(16), d(8), d(4));
        top.addView(UiUtil.tv(act, greet(), 26, UiUtil.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        ImageButton pal = Icons.button(act, Icons.PALETTE, 44, UiUtil.TEXT);
        pal.setOnClickListener(x -> StylePanel.open(act));
        top.addView(pal, new LinearLayout.LayoutParams(d(44), d(44)));
        content.addView(top);
        if (MusicLibrary.all.isEmpty()) {
            TextView t = UiUtil.tv(act, "Your music will show up here once it's loaded.", 15, UiUtil.SUB, false);
            t.setSingleLine(false);
            t.setPadding(d(20), d(20), d(20), 0);
            content.addView(t);
            return;
        }
        grid();
        songShelf("Recently played", recentList());
        artistShelf();
        smartShelf();
        content.addView(new View(act), new LinearLayout.LayoutParams(1, d(24)));
    }

    void grid() {
        List<MusicLibrary.Group> l = new ArrayList<>();
        l.add(MusicLibrary.likedGroup());
        l.addAll(Usage.top(7));
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(d(12), d(4), d(12), d(4));
        for (int i = 0; i < l.size(); i += 2) {
            LinearLayout row = new LinearLayout(act);
            for (int j = 0; j < 2; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, d(52), 1f);
                lp.setMargins(d(4), d(4), d(4), d(4));
                if (i + j < l.size()) row.addView(tile(l.get(i + j)), lp);
                else row.addView(new View(act), lp);
            }
            box.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        content.addView(box);
    }

    View tile(final MusicLibrary.Group g) {
        LinearLayout t = new LinearLayout(act);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setBackground(UiUtil.rounded(UiUtil.CARD, d(6)));
        UiUtil.clip(t, false, d(6));
        FrameLayout box = new FrameLayout(act);
        ImageView iv = UiUtil.cover(act);
        box.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        if (g.liked) {
            iv.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF6D5BFF, 0xFF3EC6FF}));
            ImageView hrt = new ImageView(act);
            hrt.setImageDrawable(Icons.get(Icons.HEART, 0xFFFFFFFF));
            hrt.setPadding(d(14), d(14), d(14), d(14));
            box.addView(hrt, new FrameLayout.LayoutParams(-1, -1));
        } else {
            iv.setBackgroundColor(UiUtil.hashColor(g.name));
            CoverLoader.load(iv, g.key, g.tracks.isEmpty() ? null : g.tracks.get(0), 150);
        }
        t.addView(box, new LinearLayout.LayoutParams(d(52), d(52)));
        TextView n = UiUtil.tv(act, g.name, 13, UiUtil.TEXT, true);
        n.setPadding(d(10), 0, d(6), 0);
        t.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        t.setOnClickListener(x -> {
            if (g.liked && MusicLibrary.likedTracks().isEmpty()) {
                Toast.makeText(act, "Like some songs first", Toast.LENGTH_SHORT).show();
                return;
            }
            opener.open(g);
        });
        Motion.press(t);
        return t;
    }

    LinearLayout shelf(String title) {
        TextView h = UiUtil.tv(act, title, 20, UiUtil.TEXT, true);
        h.setPadding(d(20), d(22), d(20), d(10));
        content.addView(h);
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(act);
        row.setPadding(d(14), 0, d(14), 0);
        hs.addView(row);
        content.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    Card card(int size, boolean round, String l1, String l2) {
        Card c = new Card();
        c.root = new LinearLayout(act);
        c.root.setOrientation(LinearLayout.VERTICAL);
        c.root.setPadding(d(6), 0, d(6), 0);
        c.iv = UiUtil.cover(act);
        UiUtil.clip(c.iv, round, d(10));
        c.root.addView(c.iv, new LinearLayout.LayoutParams(d(size), d(size)));
        TextView a = UiUtil.tv(act, l1, 14, UiUtil.TEXT, true);
        a.setPadding(0, d(8), 0, 0);
        c.root.addView(a, new LinearLayout.LayoutParams(d(size), -2));
        if (l2 != null) {
            TextView b = UiUtil.tv(act, l2, 12, UiUtil.SUB, false);
            c.root.addView(b, new LinearLayout.LayoutParams(d(size), -2));
        }
        Motion.press(c.root);
        return c;
    }

    List<Track> recentList() {
        List<Track> r = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            if (t.recent != Integer.MAX_VALUE) r.add(t);
        }
        MusicLibrary.sortTracks(r, 0);
        return new ArrayList<>(r.subList(0, Math.min(15, r.size())));
    }

    void songShelf(String title, final List<Track> l) {
        if (l.isEmpty()) return;
        LinearLayout row = shelf(title);
        for (int i = 0; i < l.size(); i++) {
            final int idx = i;
            Track t = l.get(i);
            Card c = card(132, false, t.title, t.artistRaw);
            c.iv.setBackgroundColor(UiUtil.hashColor(t.album));
            CoverLoader.load(c.iv, CoverLoader.albumKey(t), t, 300);
            c.root.setOnClickListener(x -> PlayerState.start(act, l, idx, null));
            row.addView(c.root);
        }
    }

    void artistShelf() {
        List<MusicLibrary.Group> a = new ArrayList<>();
        for (MusicLibrary.Group g : MusicLibrary.artists) {
            if (Usage.count(g.key) > 0) a.add(g);
        }
        if (a.isEmpty()) return;
        Collections.sort(a, (x, y) -> Integer.compare(Usage.count(y.key), Usage.count(x.key)));
        LinearLayout row = shelf("Your top artists");
        for (int i = 0; i < Math.min(12, a.size()); i++) {
            final MusicLibrary.Group g = a.get(i);
            Card c = card(112, true, g.name, null);
            c.iv.setBackgroundColor(UiUtil.hashColor(g.name));
            CoverLoader.load(c.iv, g.key, g.tracks.get(0), 300);
            c.root.setOnClickListener(x -> opener.open(g));
            row.addView(c.root);
        }
    }

    void smartShelf() {
        List<MusicLibrary.Group> l = new ArrayList<>();
        for (MusicLibrary.Group g : Smart.all()) {
            if (!g.tracks.isEmpty()) l.add(g);
        }
        if (l.isEmpty()) return;
        LinearLayout row = shelf("Made for you");
        for (final MusicLibrary.Group g : l) {
            Card c = card(132, false, g.name, g.tracks.size() + " songs");
            c.iv.setImageDrawable(Covers.gen(g.name));
            c.root.setOnClickListener(x -> opener.open(g));
            row.addView(c.root);
        }
    }
}
