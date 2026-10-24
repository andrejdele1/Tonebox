package com.example.tonebox;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class StatsScreen extends FrameLayout {
    Context ctx;
    int kind = 0, back = 0, colW;
    Stats cur;
    LinearLayout content;
    ScrollView sv;
    TextView[] pills = new TextView[4];
    RankScreen rank;
    RecapScreen recap;

    int d(float v) { return UiUtil.dp(ctx, v); }

    public StatsScreen(Context c) {
        super(c);
        ctx = c;
        setBackgroundColor(UiUtil.BG);
        setClickable(true);
        int sw = c.getResources().getDisplayMetrics().widthPixels;
        colW = (sw - d(24)) / 2 - d(12);
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(d(16), d(12), d(16), d(4));
        TextView bk = UiUtil.tv(c, "\u2190", 26, UiUtil.TEXT, true);
        bk.setPadding(0, 0, d(16), 0);
        bk.setOnClickListener(x -> onBack());
        bar.addView(bk);
        bar.addView(UiUtil.tv(c, "Listening stats", 20, UiUtil.TEXT, true));
        page.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout pr = new LinearLayout(c);
        pr.setPadding(d(16), d(8), d(16), d(8));
        String[] names = {"Week", "Month", "Year", "All time"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView t = UiUtil.pill(c, names[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = d(8);
            pr.addView(t, lp);
            pills[i] = t;
            t.setOnClickListener(x -> { kind = idx; back = 0; render(); });
        }
        hs.addView(pr);
        page.addView(hs, new LinearLayout.LayoutParams(-1, -2));

        sv = new ScrollView(c);
        content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content, new FrameLayout.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        addView(page, new FrameLayout.LayoutParams(-1, -1));

        rank = new RankScreen(c);
        rank.setVisibility(GONE);
        addView(rank, new FrameLayout.LayoutParams(-1, -1));
        recap = new RecapScreen(c);
        recap.setVisibility(GONE);
        addView(recap, new FrameLayout.LayoutParams(-1, -1));
    }

    public void open() {
        back = 0;
        setVisibility(VISIBLE);
        render();
    }

    public boolean onBack() {
        if (recap.isOpen()) { recap.close(); return true; }
        if (rank.getVisibility() == VISIBLE) { rank.setVisibility(GONE); return true; }
        if (back > 0) { back = 0; render(); return true; }
        setVisibility(GONE);
        return true;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout card(String label, View.OnClickListener click) {
        LinearLayout c = col();
        c.setPadding(d(16), d(14), d(16), d(16));
        c.setBackground(UiUtil.rounded(UiUtil.CARD, d(12)));
        c.addView(UiUtil.tv(ctx, label, 13, UiUtil.SUB, false));
        if (click != null) c.setOnClickListener(click);
        return c;
    }

    void put(LinearLayout column, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(d(6), d(6), d(6), d(6));
        column.addView(v, lp);
    }

    void addPic(LinearLayout card, String key, Track t, boolean round) {
        ImageView iv = UiUtil.cover(ctx);
        iv.setBackgroundColor(UiUtil.hashColor(key));
        UiUtil.clip(iv, round, d(8));
        CoverLoader.load(iv, key, t, 400);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(colW - d(32), colW - d(32));
        lp.topMargin = d(10);
        card.addView(iv, lp);
    }

    void render() {
        for (int i = 0; i < 4; i++) UiUtil.selectPill(pills[i], i == kind);
        cur = Stats.of(kind, back);
        content.removeAllViews();

        LinearLayout head = new LinearLayout(ctx);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(d(16), d(12), d(16), d(8));
        LinearLayout ht = col();
        ht.addView(UiUtil.tv(ctx, Stats.heading(cur), 26, UiUtil.TEXT, true));
        ht.addView(UiUtil.tv(ctx, Stats.label(cur), 14, UiUtil.SUB, false));
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView rc = UiUtil.pill(ctx, "Recap \u25B6");
        rc.setOnClickListener(x -> {
            if (cur.plays == 0) Toast.makeText(ctx, "Nothing to recap yet", Toast.LENGTH_SHORT).show();
            else recap.show(cur);
        });
        head.addView(rc);
        content.addView(head);

        if (cur.plays == 0 && cur.minutes == 0) {
            TextView n = UiUtil.tv(ctx, "Nothing here yet. Stats count from the day this update was installed, and a song counts as played after 30 seconds.", 14, UiUtil.SUB, false);
            n.setSingleLine(false);
            n.setPadding(d(16), d(8), d(16), d(8));
            content.addView(n);
        }

        LinearLayout left = col(), right = col();
        LinearLayout c1 = card("Minutes listened", null);
        c1.addView(UiUtil.tv(ctx, String.valueOf(cur.minutes), 44, UiUtil.TEXT, true));
        put(left, c1);
        if (!cur.artists.isEmpty()) {
            Stats.Item a = cur.artists.get(0);
            LinearLayout c2 = card("Top artist", x -> rank.show(cur, 1));
            c2.addView(UiUtil.tv(ctx, a.title, 20, UiUtil.TEXT, true));
            addPic(c2, "artist:" + a.title, a.track, true);
            put(left, c2);
        }
        LinearLayout c3 = card("Total plays", null);
        c3.addView(UiUtil.tv(ctx, String.valueOf(cur.plays), 44, UiUtil.TEXT, true));
        c3.addView(UiUtil.tv(ctx, cur.songCount + " songs \u2022 " + cur.artistCount + " artists", 12, UiUtil.SUB, false));
        put(left, c3);
        if (!cur.songs.isEmpty()) {
            Stats.Item s = cur.songs.get(0);
            LinearLayout c4 = card("Top song", x -> rank.show(cur, 0));
            c4.addView(UiUtil.tv(ctx, s.title, 20, UiUtil.TEXT, true));
            addPic(c4, s.track != null ? CoverLoader.albumKey(s.track) : "song:" + s.id, s.track, false);
            put(right, c4);
        }
        if (!cur.albums.isEmpty()) {
            Stats.Item b = cur.albums.get(0);
            LinearLayout c5 = card("Top album", x -> rank.show(cur, 2));
            c5.addView(UiUtil.tv(ctx, b.title, 20, UiUtil.TEXT, true));
            addPic(c5, "album:" + b.title, b.track, false);
            put(right, c5);
        }
        LinearLayout cols = new LinearLayout(ctx);
        cols.setPadding(d(12), 0, d(12), 0);
        cols.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        cols.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
        content.addView(cols);

        if (kind < 3) {
            List<Stats> past = Stats.pastList(kind, 12);
            if (!past.isEmpty()) {
                TextView h = UiUtil.tv(ctx, kind == 0 ? "Past weeks" : kind == 1 ? "Past months" : "Past years", 22, UiUtil.TEXT, true);
                h.setPadding(d(16), d(20), d(16), d(8));
                content.addView(h);
                for (Stats ps : past) content.addView(pastRow(ps));
            }
        }
        View gap = new View(ctx);
        content.addView(gap, new LinearLayout.LayoutParams(1, d(32)));
    }

    View pastRow(final Stats ps) {
        LinearLayout row = new LinearLayout(ctx);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(d(14), d(12), d(14), d(12));
        row.setBackground(UiUtil.rounded(UiUtil.CARD, d(12)));
        Stats.Item a = ps.artists.isEmpty() ? null : ps.artists.get(0);
        ImageView iv = UiUtil.cover(ctx);
        iv.setBackgroundColor(UiUtil.hashColor(a == null ? "x" : a.title));
        UiUtil.clip(iv, true, 0);
        if (a != null) CoverLoader.load(iv, "artist:" + a.title, a.track, 200);
        row.addView(iv, new LinearLayout.LayoutParams(d(56), d(56)));
        LinearLayout info = col();
        info.setPadding(d(14), 0, d(8), 0);
        info.addView(UiUtil.tv(ctx, Stats.label(ps), 17, UiUtil.TEXT, true));
        info.addView(UiUtil.tv(ctx, a == null ? "" : a.title, 14, UiUtil.SUB, false));
        info.addView(UiUtil.tv(ctx, a == null ? "" : "Top artist \u2022 " + Stats.plays(a.plays), 13, UiUtil.SUB, false));
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(UiUtil.tv(ctx, "\u203A", 26, UiUtil.SUB, true));
        row.setOnClickListener(x -> {
            back = ps.back;
            render();
            sv.scrollTo(0, 0);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(d(16), d(6), d(16), d(6));
        row.setLayoutParams(lp);
        return row;
    }
                                         }
