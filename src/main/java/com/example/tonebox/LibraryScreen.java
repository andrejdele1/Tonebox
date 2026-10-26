package com.example.tonebox;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

public class LibraryScreen extends LinearLayout {
    public interface Host {
        void pickImage(String key);
        void pickForSongs();
        void openStats();
        void openStyle();
        void backup();
        void restore();
    }

    static final String[] SORTS = {"Recents", "A\u2013Z", "Recently added"};
    final Host host;
    final Context ctx;
    int tab = 0, sort = 0;
    boolean grid = true, inDetail;
    String query = "", msg = "Loading your music\u2026";
    TextView[] chips = new TextView[4];
    TextView sortBtn, gridBtn, empty;
    EditText search;
    View topRow;
    LinearLayout topBox;
    ListView mainList;
    ListAdapter shown;
    DetailPage detail;
    SongAdapter songAdapter;
    Runnable listener;
    GroupAdapter.OnGroup groupCb;

    int d(float v) { return UiUtil.dp(ctx, v); }

    ImageButton tb(int type, View.OnClickListener l) {
        ImageButton b = Icons.button(ctx, type, 44, UiUtil.TEXT);
        b.setOnClickListener(l);
        return b;
    }

    public LibraryScreen(Context c, Host h) {
        super(c);
        ctx = c;
        host = h;
        setOrientation(VERTICAL);
        int p = d(16);

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(p, d(10), d(8), d(2));
        top.addView(UiUtil.tv(c, "Your Library", 24, UiUtil.TEXT, true), new LayoutParams(0, -2, 1f));
        top.addView(tb(Icons.STATS, x -> host.openStats()), new LayoutParams(d(44), d(44)));
        top.addView(tb(Icons.PLUS, x -> Dialogs.newPlaylist(ctx, null, () -> { tab = 3; refresh(); })), new LayoutParams(d(44), d(44)));
        top.addView(tb(Icons.SEARCH, x -> toggleSearch()), new LayoutParams(d(44), d(44)));
        top.addView(tb(Icons.PALETTE, x -> host.openStyle()), new LayoutParams(d(44), d(44)));
        topRow = top;
        addView(top, new LayoutParams(-1, -2));

        search = new EditText(c);
        search.setHint("Search");
        search.setTextColor(UiUtil.TEXT);
        search.setHintTextColor(UiUtil.SUB);
        search.setSingleLine(true);
        search.setVisibility(GONE);
        search.setPadding(p, d(8), p, d(8));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
            public void onTextChanged(CharSequence s, int a, int b, int n) { query = s.toString(); refreshMain(); }
            public void afterTextChanged(Editable e) { }
        });
        addView(search, new LayoutParams(-1, -2));

        LinearLayout header = new LinearLayout(c);
        header.setOrientation(VERTICAL);
        topBox = new LinearLayout(c);
        topBox.setOrientation(VERTICAL);
        topBox.setPadding(d(12), d(4), d(12), d(4));
        header.addView(topBox, new LayoutParams(-1, -2));

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout cr = new LinearLayout(c);
        cr.setPadding(p, d(8), p, d(8));
        String[] names = {"Songs", "Albums", "Artists", "Playlists"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView t = UiUtil.pill(c, names[i]);
            LayoutParams lp = new LayoutParams(-2, -2);
            lp.rightMargin = d(8);
            cr.addView(t, lp);
            chips[i] = t;
            t.setOnClickListener(x -> { tab = idx; refreshMain(); });
        }
        hs.addView(cr);
        header.addView(hs, new LayoutParams(-1, -2));

        LinearLayout ctl = new LinearLayout(c);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        ctl.setPadding(p, 0, p, d(4));
        sortBtn = UiUtil.tv(c, "", 14, UiUtil.TEXT, true);
        sortBtn.setPadding(0, d(8), d(8), d(8));
        sortBtn.setOnClickListener(x -> { sort = (sort + 1) % 3; refreshMain(); });
        ctl.addView(sortBtn, new LayoutParams(0, -2, 1f));
        TextView tools = UiUtil.tv(c, "Tools", 14, UiUtil.ACCENT, true);
        tools.setPadding(d(8), d(8), d(12), d(8));
        tools.setOnClickListener(x -> Tools.open(ctx, host, () -> refresh()));
        ctl.addView(tools);
        gridBtn = UiUtil.tv(c, "", 14, UiUtil.SUB, true);
        gridBtn.setPadding(d(8), d(8), 0, d(8));
        gridBtn.setOnClickListener(x -> { grid = !grid; refreshMain(); });
        ctl.addView(gridBtn);
        header.addView(ctl, new LayoutParams(-1, -2));

        mainList = new ListView(c);
        mainList.setDivider(null);
        mainList.setSelector(android.R.color.transparent);
        mainList.addHeaderView(header, null, false);
        songAdapter = new SongAdapter(c);
        songAdapter.actions = new SongAdapter.Actions() {
            public void pickImage(String key) { host.pickImage(key); }
            public void refreshAll() { refresh(); }
        };
        songAdapter.taps = new SongAdapter.Taps() {
            public void tap(int pos) {
                if (tab == 0 && pos >= 0 && pos < songAdapter.items.size()) {
                    PlayerState.start(ctx, songAdapter.items, pos, null);
                }
            }
            public void hold(View v, int pos) {
                if (tab == 0 && pos >= 0 && pos < songAdapter.items.size()) {
                    songAdapter.menu(v, songAdapter.items.get(pos));
                }
            }
        };
        mainList.setAdapter(songAdapter);
        shown = songAdapter;
        listener = () -> songAdapter.notifyDataSetChanged();
        groupCb = new GroupAdapter.OnGroup() {
            public void click(MusicLibrary.Group g) { open(g); }
            public void longClick(MusicLibrary.Group g) { groupMenu(g); }
        };

        empty = UiUtil.tv(c, "", 15, UiUtil.SUB, false);
        empty.setSingleLine(false);
        empty.setGravity(Gravity.CENTER);
        detail = new DetailPage(c, h, () -> closeDetail(), () -> refreshMain());
        detail.setVisibility(GONE);

        FrameLayout content = new FrameLayout(c);
        content.addView(mainList, new FrameLayout.LayoutParams(-1, -1));
        content.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        content.addView(detail, new FrameLayout.LayoutParams(-1, -1));
        addView(content, new LayoutParams(-1, 0, 1f));
        refreshMain();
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
        if (inDetail) { closeDetail(); return true; }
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
        if (search.getVisibility() == VISIBLE) toggleSearch();
        inDetail = true;
        detail.show(g);
        detail.setVisibility(VISIBLE);
        mainList.setVisibility(GONE);
        empty.setVisibility(GONE);
        topRow.setVisibility(GONE);
    }

    void closeDetail() {
        inDetail = false;
        detail.setVisibility(GONE);
        mainList.setVisibility(VISIBLE);
        topRow.setVisibility(VISIBLE);
        refreshMain();
    }

    void groupMenu(final MusicLibrary.Group g) {
        if (g.liked) return;
        List<Sheet.Opt> o = new ArrayList<>();
        o.add(new Sheet.Opt("Change picture", () -> host.pickImage(g.key)).icon(Icons.PALETTE));
        o.add(new Sheet.Opt("Remove picture", () -> {
            ImagePicks.remove(ctx, g.key);
            CoverLoader.clear();
            refresh();
        }).icon(Icons.CLOSE));
        if (g.playlist) {
            o.add(new Sheet.Opt("Rename", () -> Dialogs.rename(ctx, g, () -> refresh())));
            o.add(new Sheet.Opt("Delete playlist", () -> Dialogs.confirmDelete(ctx, g, () -> refresh())).red());
        }
        Sheet.menu(ctx, g.name, o.toArray(new Sheet.Opt[0]));
    }

    View topTile(final MusicLibrary.Group g) {
        LinearLayout t = new LinearLayout(ctx);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setBackground(UiUtil.rounded(UiUtil.CARD, d(6)));
        UiUtil.clip(t, false, d(6));
        FrameLayout box = new FrameLayout(ctx);
        ImageView iv = UiUtil.cover(ctx);
        box.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        if (g.liked) {
            iv.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF6D5BFF, 0xFF3EC6FF}));
            ImageView hrt = new ImageView(ctx);
            hrt.setImageDrawable(Icons.get(Icons.HEART, 0xFFFFFFFF));
            hrt.setPadding(d(14), d(14), d(14), d(14));
            box.addView(hrt, new FrameLayout.LayoutParams(-1, -1));
        } else {
            iv.setBackgroundColor(UiUtil.hashColor(g.name));
            CoverLoader.load(iv, g.key, g.tracks.isEmpty() ? null : g.tracks.get(0), 150);
        }
        t.addView(box, new LayoutParams(d(52), d(52)));
        TextView n = UiUtil.tv(ctx, g.name, 13, UiUtil.TEXT, true);
        n.setPadding(d(10), 0, d(6), 0);
        t.addView(n, new LayoutParams(0, -2, 1f));
        t.setOnClickListener(x -> open(g));
        t.setOnLongClickListener(x -> { groupMenu(g); return true; });
        return t;
    }

    void refreshTop() {
        topBox.removeAllViews();
        boolean show = query.trim().isEmpty() && !MusicLibrary.all.isEmpty();
        topBox.setVisibility(show ? VISIBLE : GONE);
        if (!show) return;
        List<MusicLibrary.Group> l = new ArrayList<>();
        l.add(MusicLibrary.likedGroup());
        l.addAll(Usage.top(7));
        for (int i = 0; i < l.size(); i += 2) {
            LinearLayout row = new LinearLayout(ctx);
            for (int j = 0; j < 2; j++) {
                LayoutParams lp = new LayoutParams(0, d(52), 1f);
                lp.setMargins(d(4), d(4), d(4), d(4));
                if (i + j < l.size()) row.addView(topTile(l.get(i + j)), lp);
                else row.addView(new View(ctx), lp);
            }
            topBox.addView(row, new LayoutParams(-1, -2));
        }
    }

    public void refresh() {
        refreshMain();
        if (inDetail) detail.refresh();
    }

    void refreshMain() {
        boolean realAlb = Usage.realAlbums();
        chips[1].setVisibility(realAlb ? VISIBLE : GONE);
        if (tab == 1 && !realAlb) tab = 0;
        for (int i = 0; i < 4; i++) UiUtil.selectPill(chips[i], i == tab);
        sortBtn.setText("Sort: " + SORTS[sort]);
        gridBtn.setVisibility(tab == 0 ? INVISIBLE : VISIBLE);
        gridBtn.setText(grid ? "Grid" : "List");
        refreshTop();
        String q = query.trim().toLowerCase();
        if (tab == 0) {
            List<Track> tl = new ArrayList<>();
            for (Track t : MusicLibrary.all) {
                if (q.isEmpty() || t.title.toLowerCase().contains(q) || t.artistRaw.toLowerCase().contains(q)) tl.add(t);
            }
            MusicLibrary.sortTracks(tl, sort);
            songAdapter.items = tl;
            if (shown != songAdapter) {
                mainList.setAdapter(songAdapter);
                shown = songAdapter;
            }
            songAdapter.notifyDataSetChanged();
            empty.setText(MusicLibrary.all.isEmpty() ? msg : "No songs match");
            empty.setVisibility(tl.isEmpty() ? VISIBLE : GONE);
        } else {
            List<MusicLibrary.Group> gl = new ArrayList<>();
            List<MusicLibrary.Group> src = tab == 1 ? MusicLibrary.albums : tab == 2 ? MusicLibrary.artists : Playlists.list;
            for (MusicLibrary.Group g : src) {
                if (q.isEmpty() || g.name.toLowerCase().contains(q)) gl.add(g);
            }
            MusicLibrary.sortGroups(gl, sort);
            if (tab == 3 && q.isEmpty()) gl.add(0, MusicLibrary.likedGroup());
            GroupAdapter ga = new GroupAdapter(ctx, grid, tab == 2, groupCb);
            ga.items = gl;
            mainList.setAdapter(ga);
            shown = ga;
            if (MusicLibrary.all.isEmpty()) {
                empty.setText(msg);
                empty.setVisibility(VISIBLE);
            } else if (tab == 3 && Playlists.list.isEmpty() && q.isEmpty()) {
                empty.setText("No playlists yet. Tap + to make one.");
                empty.setVisibility(VISIBLE);
            } else {
                empty.setVisibility(GONE);
            }
        }
    }
                }
