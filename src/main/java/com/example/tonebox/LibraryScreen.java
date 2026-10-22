package com.example.tonebox;

import android.app.AlertDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

public class LibraryScreen extends LinearLayout {
    public interface Host { void pickImage(String key); }

    static final String[] SORTS = {"Recents", "A\u2013Z", "Recently added"};
    final Host host;
    final Context ctx;
    int tab = 0, sort = 0;
    boolean grid = true;
    MusicLibrary.Group detail;
    String query = "", msg = "Loading your music\u2026";
    TextView[] chips = new TextView[3];
    TextView sortBtn, gridBtn, searchBtn, empty, detailTitle;
    EditText search;
    View controls, chipRow, detailBar;
    ListView songs;
    GridView groupsView;
    SongAdapter songAdapter;
    final Runnable listener = () -> { if (songAdapter != null) songAdapter.notifyDataSetChanged(); };

    public LibraryScreen(Context c, Host h) {
        super(c);
        ctx = c;
        host = h;
        setOrientation(VERTICAL);
        int p = UiUtil.dp(c, 16);

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(p, UiUtil.dp(c, 12), p, UiUtil.dp(c, 4));
        top.addView(UiUtil.tv(c, "Your Library", 24, UiUtil.TEXT, true), new LayoutParams(0, -2, 1f));
        searchBtn = UiUtil.pill(c, "Search");
        searchBtn.setOnClickListener(x -> toggleSearch());
        top.addView(searchBtn);
        addView(top, new LayoutParams(-1, -2));

        search = new EditText(c);
        search.setHint("Search");
        search.setTextColor(UiUtil.TEXT);
        search.setHintTextColor(UiUtil.SUB);
        search.setSingleLine(true);
        search.setVisibility(GONE);
        search.setPadding(p, UiUtil.dp(c, 8), p, UiUtil.dp(c, 8));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            public void onTextChanged(CharSequence s, int a, int b, int d) { query = s.toString(); refresh(); }
            public void afterTextChanged(Editable e) { }
        });
        addView(search, new LayoutParams(-1, -2));

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout cr = new LinearLayout(c);
        cr.setPadding(p, UiUtil.dp(c, 8), p, UiUtil.dp(c, 8));
        String[] names = {"Songs", "Albums", "Artists"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = UiUtil.pill(c, names[i]);
            LayoutParams lp = new LayoutParams(-2, -2);
            lp.rightMargin = UiUtil.dp(c, 8);
            cr.addView(t, lp);
            chips[i] = t;
            t.setOnClickListener(x -> { tab = idx; detail = null; refresh(); });
        }
        hs.addView(cr);
        chipRow = hs;
        addView(hs, new LayoutParams(-1, -2));

        LinearLayout ctl = new LinearLayout(c);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        ctl.setPadding(p, 0, p, UiUtil.dp(c, 4));
        sortBtn = UiUtil.tv(c, "", 14, UiUtil.TEXT, true);
        sortBtn.setPadding(0, UiUtil.dp(c, 8), UiUtil.dp(c, 8), UiUtil.dp(c, 8));
        sortBtn.setOnClickListener(x -> { sort = (sort + 1) % 3; refresh(); });
        ctl.addView(sortBtn, new LayoutParams(0, -2, 1f));
        gridBtn = UiUtil.tv(c, "", 14, UiUtil.SUB, true);
        gridBtn.setPadding(UiUtil.dp(c, 8), UiUtil.dp(c, 8), 0, UiUtil.dp(c, 8));
        gridBtn.setOnClickListener(x -> { grid = !grid; refresh(); });
        ctl.addView(gridBtn);
        controls = ctl;
        addView(ctl, new LayoutParams(-1, -2));

        LinearLayout db = new LinearLayout(c);
        db.setGravity(Gravity.CENTER_VERTICAL);
        db.setPadding(p, UiUtil.dp(c, 8), p, UiUtil.dp(c, 8));
        TextView back = UiUtil.tv(c, "\u2190", 26, UiUtil.TEXT, true);
        back.setPadding(0, 0, UiUtil.dp(c, 16), 0);
        back.setOnClickListener(x -> onBack());
        db.addView(back);
        detailTitle = UiUtil.tv(c, "", 20, UiUtil.TEXT, true);
        db.addView(detailTitle, new LayoutParams(0, -2, 1f));
        TextView shuf = UiUtil.pill(c, "Shuffle");
        shuf.setOnClickListener(x -> PlayerState.startShuffled(ctx, songAdapter.items));
        db.addView(shuf);
        db.setVisibility(GONE);
        detailBar = db;
        addView(db, new LayoutParams(-1, -2));

        FrameLayout content = new FrameLayout(c);
        songAdapter = new SongAdapter(c);
        songAdapter.onLike = this::refresh;
        songs = new ListView(c);
        songs.setDivider(null);
        songs.setSelector(android.R.color.transparent);
        songs.setAdapter(songAdapter);
        songs.setOnItemClickListener((a, x, pos, id) -> PlayerState.start(ctx, songAdapter.items, pos));
        groupsView = new GridView(c);
        groupsView.setSelector(android.R.color.transparent);
        groupsView.setPadding(UiUtil.dp(c, 10), 0, UiUtil.dp(c, 10), 0);
        groupsView.setClipToPadding(false);
        groupsView.setOnItemClickListener((a, x, pos, id) -> open((MusicLibrary.Group) a.getItemAtPosition(pos)));
        groupsView.setOnItemLongClickListener((a, x, pos, id) -> {
            groupMenu((MusicLibrary.Group) a.getItemAtPosition(pos));
            return true;
        });
        empty = UiUtil.tv(c, "", 15, UiUtil.SUB, false);
        empty.setSingleLine(false);
        empty.setGravity(Gravity.CENTER);
        content.addView(songs, new FrameLayout.LayoutParams(-1, -1));
        content.addView(groupsView, new FrameLayout.LayoutParams(-1, -1));
        content.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        addView(content, new LayoutParams(-1, 0, 1f));
        refresh();
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        PlayerState.listeners.add(listener);
    }

    protected void onDetachedFromWindow() {
        PlayerState.listeners.remove(listener);
        super.onDetachedFromWindow();
    }

    public void setMessage(String m) { msg = m; refresh(); }

    public boolean onBack() {
        if (detail != null) { detail = null; refresh(); return true; }
        if (search.getVisibility() == VISIBLE) { toggleSearch(); return true; }
        return false;
    }

    void toggleSearch() {
        InputMethodManager m = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (search.getVisibility() == VISIBLE) {
            search.setText("");
            search.setVisibility(GONE);
            m.hideSoftInputFromWindow(search.getWindowToken(), 0);
        } else {
            search.setVisibility(VISIBLE);
            search.requestFocus();
            m.showSoftInput(search, 0);
        }
    }

    void open(MusicLibrary.Group g) {
        if (g.liked && MusicLibrary.likedTracks().isEmpty()) {
            Toast.makeText(ctx, "Like some songs first", Toast.LENGTH_SHORT).show();
            return;
        }
        detail = g;
        refresh();
    }

    void groupMenu(final MusicLibrary.Group g) {
        if (g.liked) return;
        new AlertDialog.Builder(ctx).setTitle(g.name)
                .setItems(new String[]{"Change picture", "Remove picture"}, (d, which) -> {
                    if (which == 0) host.pickImage(g.key);
                    else {
                        ImagePicks.remove(ctx, g.key);
                        CoverLoader.clear();
                        refresh();
                    }
                }).show();
    }

    public void refresh() {
        boolean inDetail = detail != null;
        for (int i = 0; i < 3; i++) UiUtil.selectPill(chips[i], i == tab);
        chipRow.setVisibility(inDetail ? GONE : VISIBLE);
        controls.setVisibility(inDetail ? GONE : VISIBLE);
        detailBar.setVisibility(inDetail ? VISIBLE : GONE);
        sortBtn.setText("Sort: " + SORTS[sort]);
        gridBtn.setVisibility(tab == 0 ? INVISIBLE : VISIBLE);
        gridBtn.setText(grid ? "Grid" : "List");
        String q = query.trim().toLowerCase();
        List<Track> tl = null;
        List<MusicLibrary.Group> gl = null;
        if (inDetail) {
            detailTitle.setText(detail.name);
            tl = detail.liked ? MusicLibrary.likedTracks() : new ArrayList<>(detail.tracks);
        } else if (tab == 0) {
            tl = new ArrayList<>();
            for (Track t : MusicLibrary.all) {
                if (q.isEmpty() || t.title.toLowerCase().contains(q) || t.artistRaw.toLowerCase().contains(q)) tl.add(t);
            }
            MusicLibrary.sortTracks(tl, sort);
        } else {
            gl = new ArrayList<>();
            for (MusicLibrary.Group g : (tab == 1 ? MusicLibrary.albums : MusicLibrary.artists)) {
                if (q.isEmpty() || g.name.toLowerCase().contains(q)) gl.add(g);
            }
            MusicLibrary.sortGroups(gl, sort);
            if (q.isEmpty()) gl.add(0, MusicLibrary.likedGroup());
        }
        if (tl != null) {
            songAdapter.items = tl;
            songAdapter.notifyDataSetChanged();
            songs.setVisibility(VISIBLE);
            groupsView.setVisibility(GONE);
            empty.setText(MusicLibrary.all.isEmpty() ? msg : "Nothing here yet");
            empty.setVisibility(tl.isEmpty() ? VISIBLE : GONE);
        } else {
            SongAdapter.Groups ga = new SongAdapter.Groups(ctx, grid, tab == 2);
            ga.items = gl;
            groupsView.setNumColumns(grid ? 3 : 1);
            groupsView.setAdapter(ga);
            groupsView.setVisibility(VISIBLE);
            songs.setVisibility(GONE);
            empty.setText(msg);
            empty.setVisibility(MusicLibrary.all.isEmpty() ? VISIBLE : GONE);
        }
    }
}
