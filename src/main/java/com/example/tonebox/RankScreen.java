package com.example.tonebox;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class RankScreen extends FrameLayout {
    Context ctx;
    ListView list;
    TextView title, range, headline;
    RankAdapter adapter;
    int type; // 0 songs, 1 artists, 2 albums
    Map<String, Integer> weeks = new HashMap<>();

    int d(float v) { return UiUtil.dp(ctx, v); }

    class RankAdapter extends BaseAdapter {
        List<Stats.Item> items = new ArrayList<>();

        class H { TextView rank, name, sub, plays; ImageView iv; }

        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return i; }

        public View getView(int pos, View v, ViewGroup parent) {
            H h;
            if (v == null) {
                h = new H();
                LinearLayout row = new LinearLayout(ctx);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(d(16), d(10), d(16), d(10));
                h.rank = UiUtil.tv(ctx, "", 18, UiUtil.TEXT, true);
                h.rank.setGravity(Gravity.CENTER);
                row.addView(h.rank, new LinearLayout.LayoutParams(d(36), -2));
                h.iv = UiUtil.cover(ctx);
                UiUtil.clip(h.iv, type == 1, d(6));
                row.addView(h.iv, new LinearLayout.LayoutParams(d(64), d(64)));
                LinearLayout col = new LinearLayout(ctx);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(d(14), 0, d(8), 0);
                h.name = UiUtil.tv(ctx, "", 17, UiUtil.TEXT, true);
                h.sub = UiUtil.tv(ctx, "", 13, UiUtil.SUB, false);
                h.plays = UiUtil.tv(ctx, "", 13, UiUtil.SUB, false);
                col.addView(h.name);
                col.addView(h.sub);
                col.addView(h.plays);
                row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
                row.setTag(h);
                v = row;
            } else {
                h = (H) v.getTag();
            }
            Stats.Item it = items.get(pos);
            h.rank.setText(String.valueOf(pos + 1));
            h.name.setText(it.title);
            h.sub.setText(it.sub);
            h.sub.setVisibility(type == 1 ? View.GONE : View.VISIBLE);
            String pl = Stats.plays(it.plays);
            if (type == 1) {
                Integer w = weeks.get(it.title);
                if (w != null && w > 0) pl = pl + " \u2022 " + w + (w == 1 ? " week" : " weeks") + " in top 5";
            }
            h.plays.setText(pl);
            String key = type == 0 ? (it.track != null ? CoverLoader.albumKey(it.track) : "song:" + it.id)
                    : type == 1 ? "artist:" + it.title : "album:" + it.title;
            h.iv.setBackgroundColor(UiUtil.hashColor(it.title));
            CoverLoader.load(h.iv, key, it.track, 200);
            return v;
        }
    }

    public RankScreen(Context c) {
        super(c);
        ctx = c;
        setBackgroundColor(UiUtil.BG);
        setClickable(true);
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(d(16), d(12), d(16), d(8));
        TextView bk = UiUtil.tv(c, "\u2190", 26, UiUtil.TEXT, true);
        bk.setPadding(0, 0, d(16), 0);
        bk.setOnClickListener(x -> setVisibility(GONE));
        bar.addView(bk);
        title = UiUtil.tv(c, "", 18, UiUtil.TEXT, true);
        bar.addView(title);
        page.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(d(20), d(16), d(20), d(16));
        range = UiUtil.tv(c, "", 16, UiUtil.TEXT, false);
        headline = UiUtil.tv(c, "", 30, UiUtil.TEXT, true);
        headline.setSingleLine(false);
        headline.setMaxLines(4);
        headline.setPadding(0, d(10), 0, 0);
        head.addView(range);
        head.addView(headline);

        list = new ListView(c);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.addHeaderView(head, null, false);
        adapter = new RankAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((a, v, pos, id) -> {
            int i = pos - list.getHeaderViewsCount();
            if (i >= 0 && i < adapter.items.size()) playItem(i);
        });
        page.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
        addView(page, new FrameLayout.LayoutParams(-1, -1));
    }

    public void show(Stats s, int t) {
        type = t;
        List<Stats.Item> items = t == 0 ? s.songs : t == 1 ? s.artists : s.albums;
        weeks = t == 1 ? Stats.weeksTop5() : new HashMap<String, Integer>();
        title.setText(t == 0 ? "Top songs" : t == 1 ? "Top artists" : "Top albums");
        range.setText(Stats.label(s));
        int n = items.size();
        String noun = t == 0 ? (n == 1 ? "song" : "songs") : t == 1 ? (n == 1 ? "artist" : "artists") : (n == 1 ? "album" : "albums");
        String start = "You listened to ";
        SpannableString sp = new SpannableString(start + n + " " + noun + " " + Stats.phrase(s));
        int b = start.length() + String.valueOf(n).length() + 1 + noun.length();
        sp.setSpan(new ForegroundColorSpan(0xFF6CC4FF), start.length(), b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        headline.setText(sp);
        adapter = new RankAdapter();
        adapter.items = items;
        list.setAdapter(adapter);
        list.setSelection(0);
        setVisibility(VISIBLE);
    }

    void playItem(int i) {
        Stats.Item it = adapter.items.get(i);
        if (type == 0) {
            if (it.track == null) {
                Toast.makeText(ctx, "That song is no longer on the phone", Toast.LENGTH_SHORT).show();
                return;
            }
            List<Track> l = new ArrayList<>();
            int at = 0;
            for (int j = 0; j < adapter.items.size(); j++) {
                Track t = adapter.items.get(j).track;
                if (t == null) continue;
                if (j == i) at = l.size();
                l.add(t);
            }
            PlayerState.start(ctx, l, at, null);
        } else {
            MusicLibrary.Group g = Stats.groupOf(type == 1, it.title);
            if (g == null || g.tracks.isEmpty()) {
                Toast.makeText(ctx, "Not on the phone anymore", Toast.LENGTH_SHORT).show();
                return;
            }
            PlayerState.start(ctx, g.tracks, 0, g.key);
        }
    }
                  }
