package com.example.tonebox;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class Pickers {
    public interface Done { void got(List<Track> picked); }

    public static class Shortcut {
        public String label;
        public List<Track> tracks;

        public Shortcut(String l, List<Track> t) {
            label = l;
            tracks = t;
        }
    }

    static class St {
        List<Track> shown = new ArrayList<>();
        Set<Long> sel = new HashSet<>();
        BaseAdapter ad;
        TextView all, ok;
        String okLabel;
    }

    static class Row {
        LinearLayout root;
        ImageView iv, check;
        TextView title, artist;

        Row(Context c) {
            root = new LinearLayout(c);
            root.setGravity(Gravity.CENTER_VERTICAL);
            root.setPadding(0, UiUtil.dp(c, 6), 0, UiUtil.dp(c, 6));
            iv = UiUtil.cover(c);
            UiUtil.clip(iv, false, UiUtil.dp(c, 6));
            root.addView(iv, new LinearLayout.LayoutParams(UiUtil.dp(c, 44), UiUtil.dp(c, 44)));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(UiUtil.dp(c, 12), 0, UiUtil.dp(c, 8), 0);
            title = UiUtil.tv(c, "", 15, UiUtil.TEXT, true);
            artist = UiUtil.tv(c, "", 12, UiUtil.SUB, false);
            col.addView(title);
            col.addView(artist);
            root.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            check = new ImageView(c);
            root.addView(check, new LinearLayout.LayoutParams(UiUtil.dp(c, 28), UiUtil.dp(c, 28)));
        }
    }

    static void upd(St st) {
        boolean allOn = !st.shown.isEmpty();
        for (Track t : st.shown) {
            if (!st.sel.contains(t.id)) { allOn = false; break; }
        }
        st.all.setText(allOn ? "Clear these" : "Select all (" + st.shown.size() + ")");
        st.ok.setText(st.okLabel + (st.sel.isEmpty() ? "" : " " + st.sel.size()));
        st.ok.setAlpha(st.sel.isEmpty() ? 0.45f : 1f);
    }

    public static void songs(final Context c, String title, final String okLabel, final List<Track> cand,
                             Set<Long> pre, List<Shortcut> shortcuts, final Done done) {
        LinearLayout body = Sheet.open(c, title, true);
        final St st = new St();
        st.okLabel = okLabel;
        if (pre != null) st.sel.addAll(pre);
        st.shown.addAll(cand);

        final EditText q = new EditText(c);
        q.setSingleLine(true);
        q.setHint("Search songs");
        q.setTextColor(UiUtil.TEXT);
        q.setHintTextColor(UiUtil.SUB);
        q.setBackground(UiUtil.rounded(UiUtil.CARD, UiUtil.dp(c, 12)));
        q.setPadding(UiUtil.dp(c, 14), UiUtil.dp(c, 10), UiUtil.dp(c, 14), UiUtil.dp(c, 10));
        body.addView(q, new LinearLayout.LayoutParams(-1, -2));

        if (shortcuts != null && !shortcuts.isEmpty()) {
            HorizontalScrollView hs = new HorizontalScrollView(c);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(c);
            row.setPadding(0, UiUtil.dp(c, 10), 0, 0);
            for (final Shortcut s : shortcuts) {
                TextView t = UiUtil.pill(c, s.label);
                t.setOnClickListener(x -> {
                    for (Track tr : s.tracks) st.sel.add(tr.id);
                    st.ad.notifyDataSetChanged();
                    upd(st);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.rightMargin = UiUtil.dp(c, 8);
                row.addView(t, lp);
            }
            hs.addView(row);
            body.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        }

        ListView lv = new ListView(c);
        lv.setDivider(null);
        lv.setSelector(android.R.color.transparent);
        st.ad = new BaseAdapter() {
            public int getCount() { return st.shown.size(); }
            public Object getItem(int i) { return st.shown.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int pos, View v, ViewGroup parent) {
                Row h;
                if (v == null) {
                    h = new Row(c);
                    v = h.root;
                    v.setTag(h);
                } else {
                    h = (Row) v.getTag();
                }
                Track t = st.shown.get(pos);
                h.title.setText(t.title);
                h.artist.setText(t.artistRaw);
                h.iv.setBackgroundColor(UiUtil.hashColor(t.album));
                CoverLoader.load(h.iv, CoverLoader.albumKey(t), t, 100);
                if (st.sel.contains(t.id)) {
                    h.check.setImageDrawable(Icons.get(Icons.CHECK, UiUtil.ON_ACCENT));
                    h.check.setBackground(UiUtil.rounded(UiUtil.ACCENT, UiUtil.dp(c, 14)));
                    h.check.setPadding(UiUtil.dp(c, 4), UiUtil.dp(c, 4), UiUtil.dp(c, 4), UiUtil.dp(c, 4));
                } else {
                    h.check.setImageDrawable(Icons.get(Icons.CIRCLE, UiUtil.SUB));
                    h.check.setBackground(null);
                    h.check.setPadding(0, 0, 0, 0);
                }
                return v;
            }
        };
        lv.setAdapter(st.ad);
        lv.setOnItemClickListener((a, v, pos, id) -> {
            Track t = st.shown.get(pos);
            if (!st.sel.remove(t.id)) st.sel.add(t.id);
            st.ad.notifyDataSetChanged();
            upd(st);
        });
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, 0, 1f);
        ll.topMargin = UiUtil.dp(c, 8);
        body.addView(lv, ll);

        st.all = Sheet.button(c, "", false, false);
        st.ok = Sheet.button(c, okLabel, true, false);
        st.all.setOnClickListener(x -> {
            boolean allOn = !st.shown.isEmpty();
            for (Track t : st.shown) {
                if (!st.sel.contains(t.id)) { allOn = false; break; }
            }
            for (Track t : st.shown) {
                if (allOn) st.sel.remove(t.id); else st.sel.add(t.id);
            }
            st.ad.notifyDataSetChanged();
            upd(st);
        });
        st.ok.setOnClickListener(x -> {
            if (st.sel.isEmpty()) return;
            List<Track> out = new ArrayList<>();
            for (Track t : cand) {
                if (st.sel.contains(t.id)) out.add(t);
            }
            Sheet.close(false);
            done.got(out);
        });
        body.addView(Sheet.buttons(c, st.all, st.ok), new LinearLayout.LayoutParams(-1, -2));
        upd(st);

        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
            public void onTextChanged(CharSequence s, int a, int b, int n) {
                String k = s.toString().trim().toLowerCase();
                st.shown.clear();
                for (Track t : cand) {
                    if (k.isEmpty() || t.title.toLowerCase().contains(k) || t.artistRaw.toLowerCase().contains(k)
                            || t.album.toLowerCase().contains(k)) st.shown.add(t);
                }
                st.ad.notifyDataSetChanged();
                upd(st);
            }
            public void afterTextChanged(Editable e) { }
        });
    }
}
