package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class DetailPage extends FrameLayout {
    Context ctx;
    LibraryScreen.Host host;
    Runnable onBack, onChanged, listener;
    ListView list;
    SongAdapter adapter;
    LinearLayout header;
    ImageView pic;
    TextView heart, title, sub, note, addBtn, editBtn, multiBtn, nameBtn, picBtn;
    MusicLibrary.Group g;
    int sortMode = 0, token = 0;
    boolean editing;

    int d(float v) { return UiUtil.dp(ctx, v); }

    TextView pillIn(LinearLayout bar, String s) {
        TextView t = UiUtil.pill(ctx, s);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = d(8);
        bar.addView(t, lp);
        return t;
    }

    boolean isAlbum() { return g != null && g.key != null && g.key.startsWith("album:"); }

    boolean smart() { return g != null && g.key != null && g.key.startsWith("smart:"); }

    public DetailPage(Context c, LibraryScreen.Host host, Runnable onBack, Runnable onChanged) {
        super(c);
        this.ctx = c;
        this.host = host;
        this.onBack = onBack;
        this.onChanged = onChanged;
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int size = (int) (dm.widthPixels * 0.62f);

        header = new LinearLayout(c);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(0, d(64), 0, d(8));
        FrameLayout box = new FrameLayout(c);
        pic = UiUtil.cover(c);
        box.addView(pic, new FrameLayout.LayoutParams(-1, -1));
        heart = UiUtil.tv(c, "\u2665", 64, 0xFFFFFFFF, true);
        heart.setGravity(Gravity.CENTER);
        box.addView(heart, new FrameLayout.LayoutParams(-1, -1));
        UiUtil.clip(box, false, d(10));
        header.addView(box, new LinearLayout.LayoutParams(size, size));

        LinearLayout info = new LinearLayout(c);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(d(20), d(16), d(20), 0);
        title = UiUtil.tv(c, "", 26, UiUtil.TEXT, true);
        sub = UiUtil.tv(c, "", 13, UiUtil.SUB, false);
        info.addView(title);
        info.addView(sub);
        header.addView(info, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout act = new LinearLayout(c);
        act.setGravity(Gravity.CENTER_VERTICAL);
        act.setPadding(d(16), d(12), d(20), d(4));
        ImageButton shuf = Icons.button(c, Icons.SHUFFLE, 48, UiUtil.TEXT);
        shuf.setOnClickListener(x -> PlayerState.startShuffled(ctx, adapter.items, g.key));
        act.addView(shuf, new LinearLayout.LayoutParams(d(48), d(48)));
        act.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        ImageButton play = Icons.button(c, Icons.PLAY, 64, UiUtil.ON_ACCENT);
        play.setBackground(UiUtil.rounded(UiUtil.ACCENT, d(32)));
        play.setOnClickListener(x -> PlayerState.start(ctx, adapter.items, 0, g.key));
        Motion.press(play);
        act.addView(play, new LinearLayout.LayoutParams(d(64), d(64)));
        header.addView(act, new LinearLayout.LayoutParams(-1, -2));

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout bar = new LinearLayout(c);
        bar.setPadding(d(16), d(8), d(16), d(8));
        addBtn = pillIn(bar, "Add");
        editBtn = pillIn(bar, "Edit");
        multiBtn = pillIn(bar, "Remove songs");
        nameBtn = pillIn(bar, "Name & details");
        picBtn = pillIn(bar, "Picture");
        TextView sortBtn = pillIn(bar, "Sort");
        hs.addView(bar);
        header.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        addBtn.setOnClickListener(x -> Dialogs.pickSongs(ctx, g, () -> refresh()));
        editBtn.setOnClickListener(x -> { editing = !editing; refresh(); });
        multiBtn.setOnClickListener(x -> removeMany());
        nameBtn.setOnClickListener(x -> details());
        picBtn.setOnClickListener(x -> picture());
        sortBtn.setOnClickListener(x -> sortDialog());

        note = UiUtil.tv(c, "", 14, UiUtil.SUB, false);
        note.setSingleLine(false);
        note.setPadding(d(20), d(16), d(20), 0);
        header.addView(note, new LinearLayout.LayoutParams(-1, -2));

        list = new ListView(c);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.addHeaderView(header, null, false);
        adapter = new SongAdapter(c);
        adapter.actions = new SongAdapter.Actions() {
            public void pickImage(String key) { DetailPage.this.host.pickImage(key); }
            public void refreshAll() {
                refresh();
                DetailPage.this.onChanged.run();
            }
        };
        adapter.mover = (pp, dir) -> move(pp, dir);
        adapter.taps = new SongAdapter.Taps() {
            public void tap(int pos) {
                if (!editing && g != null && pos >= 0 && pos < adapter.items.size()) {
                    PlayerState.start(ctx, adapter.items, pos, g.key);
                }
            }
            public void hold(View v, int pos) {
                if (!editing && pos >= 0 && pos < adapter.items.size()) {
                    adapter.menu(v, adapter.items.get(pos));
                }
            }
        };
        list.setAdapter(adapter);
        addView(list, new FrameLayout.LayoutParams(-1, -1));

        ImageButton back = Icons.button(c, Icons.BACK, 44, 0xFFFFFFFF);
        back.setBackground(UiUtil.rounded(0x66000000, d(22)));
        back.setOnClickListener(x -> DetailPage.this.onBack.run());
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(d(44), d(44));
        bl.setMargins(d(12), d(12), 0, 0);
        addView(back, bl);

        listener = () -> adapter.notifyDataSetChanged();
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        PlayerState.listeners.add(listener);
    }

    protected void onDetachedFromWindow() {
        PlayerState.listeners.remove(listener);
        super.onDetachedFromWindow();
    }

    public void show(MusicLibrary.Group group) {
        g = group;
        sortMode = 0;
        editing = false;
        refresh();
        list.setSelection(0);
    }

    static String dur(long ms) {
        long m = ms / 60000;
        if (m >= 60) return (m / 60) + " hr " + (m % 60) + " min";
        return m + " min";
    }

    void move(int pos, int dir) {
        if (g == null) return;
        if (sortMode != 0) {
            Toast.makeText(ctx, "Set Sort to Default order to move songs", Toast.LENGTH_SHORT).show();
            return;
        }
        int to = pos + dir;
        if (pos < 0 || to < 0 || pos >= g.tracks.size() || to >= g.tracks.size()) return;
        Collections.swap(g.tracks, pos, to);
        if (g.playlist) Playlists.saveSongs(g);
        else Edits.saveOrder(g.key, g.tracks);
        refresh();
        onChanged.run();
    }

    void removeMany() {
        if (g == null || !g.playlist || g.tracks.isEmpty()) return;
        List<Track> cand = new ArrayList<>(g.tracks);
        Pickers.songs(ctx, "Remove songs", "Remove", cand, null, null, picked -> {
            g.tracks.removeAll(picked);
            Playlists.saveSongs(g);
            refresh();
            onChanged.run();
        });
    }

    public void refresh() {
        if (g == null) return;
        if (smart()) {
            MusicLibrary.Group n = Smart.find(g.key);
            if (n != null) g = n;
        } else if (!g.liked && !g.playlist) {
            MusicLibrary.Group n = MusicLibrary.find(g.key);
            if (n == null) { onBack.run(); return; }
            g = n;
        }
        boolean sm = smart();
        boolean canEdit = g.playlist || isAlbum();
        List<Track> l = g.liked ? MusicLibrary.likedTracks() : new ArrayList<>(g.tracks);
        if (sortMode == 1) MusicLibrary.sortTracks(l, 1);
        else if (sortMode == 2) MusicLibrary.sortTracks(l, 2);
        adapter.items = l;
        adapter.reorder = editing && canEdit;
        adapter.removeFrom = editing && g.playlist ? g : null;
        adapter.notifyDataSetChanged();
        title.setText(g.name);
        long total = 0;
        for (Track t : l) total += t.durationMs;
        sub.setText(l.size() + (l.size() == 1 ? " song" : " songs") + " \u2022 " + dur(total));
        addBtn.setVisibility(g.playlist ? VISIBLE : GONE);
        editBtn.setVisibility(canEdit ? VISIBLE : GONE);
        multiBtn.setVisibility(g.playlist ? VISIBLE : GONE);
        nameBtn.setVisibility(g.liked || sm ? GONE : VISIBLE);
        picBtn.setVisibility(g.playlist || g.liked || sm ? GONE : VISIBLE);
        editBtn.setText(editing ? "Done" : "Edit");
        note.setText(l.isEmpty() ? (g.playlist ? "This playlist is empty. Tap Add to put songs in it." : "Nothing here yet.") : "");
        note.setVisibility(l.isEmpty() ? VISIBLE : GONE);
        heart.setVisibility(g.liked ? VISIBLE : GONE);
        Track first = g.tracks.isEmpty() ? null : g.tracks.get(0);
        if (g.liked) {
            pic.setTag(null);
            pic.setImageDrawable(null);
            pic.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF6D5BFF, 0xFF3EC6FF}));
        } else if (sm) {
            pic.setTag(null);
            pic.setBackground(null);
            pic.setImageDrawable(Covers.gen(g.name));
        } else {
            pic.setBackgroundColor(UiUtil.hashColor(g.name));
            CoverLoader.load(pic, g.key, first, 700);
        }
        colorize(first);
    }

    void colorize(final Track first) {
        final int my = ++token;
        if (g.liked) {
            header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Theme.tint(0xFF4B3FD0), UiUtil.BG}));
            return;
        }
        if (smart()) {
            header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Theme.tint(Covers.color(g.name)), UiUtil.BG}));
            return;
        }
        final String key = g.key;
        final String seed = g.name;
        CoverLoader.pool.execute(() -> {
            Bitmap b = CoverLoader.get(key, first, 300);
            final int col = Theme.tint(CoverLoader.dominant(b, seed));
            CoverLoader.main.post(() -> {
                if (token == my) header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{col, UiUtil.BG}));
            });
        });
    }

    void details() {
        if (g.playlist) {
            Sheet.menu(ctx, g.name,
                    new Sheet.Opt("Rename", () -> Dialogs.rename(ctx, g, () -> { refresh(); onChanged.run(); })),
                    new Sheet.Opt("Change picture", () -> host.pickImage(g.key)).icon(Icons.PALETTE),
                    new Sheet.Opt("Remove picture", () -> {
                        ImagePicks.remove(ctx, g.key);
                        CoverLoader.clear();
                        refresh();
                        onChanged.run();
                    }).icon(Icons.CLOSE),
                    new Sheet.Opt("Delete playlist", () -> Dialogs.confirmDelete(ctx, g, () -> { onChanged.run(); onBack.run(); })).red());
        } else {
            final boolean artist = g.key.startsWith("artist:");
            Sheet.menu(ctx, g.name,
                    new Sheet.Opt(artist ? "Rename artist" : "Rename album", () -> renameGroup(artist)).icon(Icons.SLIDERS));
        }
    }

    void renameGroup(final boolean artist) {
        Sheet.input(ctx, artist ? "Rename artist" : "Rename album", g.name, "New name", "Save", s -> {
            String n = s.trim();
            if (n.isEmpty() || n.equals(g.name)) return;
            String oldKey = g.key;
            String newKey = (artist ? "artist:" : "album:") + n;
            for (Track t : new ArrayList<>(g.tracks)) {
                Edits.put(t, t.title, artist ? n : t.artistRaw, artist ? t.album : n, t.no);
            }
            Edits.saveEdits();
            Edits.finish();
            if (ImagePicks.has(ctx, oldKey) && !ImagePicks.has(ctx, newKey)) ImagePicks.link(ctx, newKey, oldKey);
            CoverLoader.clear();
            g = MusicLibrary.find(newKey);
            if (g != null) refresh();
            else onBack.run();
            onChanged.run();
        });
    }

    void picture() {
        Sheet.menu(ctx, g.name,
                new Sheet.Opt("Change picture", () -> host.pickImage(g.key)).icon(Icons.PALETTE),
                new Sheet.Opt("Remove picture", () -> {
                    ImagePicks.remove(ctx, g.key);
                    CoverLoader.clear();
                    refresh();
                    onChanged.run();
                }).icon(Icons.CLOSE));
    }

    void sortDialog() {
        String[] n = {"Default order", "A\u2013Z", "Recently added"};
        Sheet.Opt[] o = new Sheet.Opt[3];
        for (int i = 0; i < 3; i++) {
            final int m = i;
            o[i] = new Sheet.Opt(n[i] + (sortMode == i ? "  \u2713" : ""), () -> { sortMode = m; refresh(); });
        }
        Sheet.menu(ctx, "Sort", o);
    }
}
