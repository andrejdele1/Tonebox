package com.example.tonebox;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

public class QueueSheet {
    static class H {
        ImageView iv;
        TextView title, artist;
        ImageButton x;
    }

    public static void open(final Context c) {
        if (PlayerState.queue.isEmpty()) return;
        LinearLayout body = Sheet.open(c, "Queue", true);
        final ListView lv = new ListView(c);
        lv.setDivider(null);
        lv.setSelector(android.R.color.transparent);
        final BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return PlayerState.queue.size(); }
            public Object getItem(int i) { return PlayerState.queue.get(i); }
            public long getItemId(int i) { return i; }

            public View getView(final int pos, View v, ViewGroup parent) {
                H h;
                if (v == null) {
                    h = new H();
                    LinearLayout row = new LinearLayout(c);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(0, UiUtil.dp(c, 6), 0, UiUtil.dp(c, 6));
                    h.iv = UiUtil.cover(c);
                    UiUtil.clip(h.iv, false, UiUtil.dp(c, 6));
                    row.addView(h.iv, new LinearLayout.LayoutParams(UiUtil.dp(c, 44), UiUtil.dp(c, 44)));
                    LinearLayout col = new LinearLayout(c);
                    col.setOrientation(LinearLayout.VERTICAL);
                    col.setPadding(UiUtil.dp(c, 12), 0, UiUtil.dp(c, 8), 0);
                    h.title = UiUtil.tv(c, "", 15, UiUtil.TEXT, true);
                    h.artist = UiUtil.tv(c, "", 12, UiUtil.SUB, false);
                    col.addView(h.title);
                    col.addView(h.artist);
                    row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
                    h.x = Icons.button(c, Icons.CLOSE, 40, UiUtil.SUB);
                    row.addView(h.x, new LinearLayout.LayoutParams(UiUtil.dp(c, 40), UiUtil.dp(c, 40)));
                    row.setTag(h);
                    v = row;
                } else {
                    h = (H) v.getTag();
                }
                Track t = PlayerState.queue.get(pos);
                boolean cur = pos == PlayerState.index;
                h.title.setText(t.title);
                h.title.setTextColor(cur ? UiUtil.ACCENT : UiUtil.TEXT);
                h.artist.setText(t.artistRaw);
                h.iv.setBackgroundColor(UiUtil.hashColor(t.album));
                CoverLoader.load(h.iv, CoverLoader.albumKey(t), t, 100);
                h.x.setVisibility(cur ? View.INVISIBLE : View.VISIBLE);
                h.x.setOnClickListener(y -> {
                    PlayerState.removeAt(pos);
                    notifyDataSetChanged();
                });
                return v;
            }
        };
        lv.setAdapter(ad);
        lv.setOnItemClickListener((a, v, pos, id) -> {
            PlayerState.jumpTo(c, pos);
            ad.notifyDataSetChanged();
        });
        body.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1f));
        lv.setSelection(Math.max(0, PlayerState.index - 1));
        TextView done = Sheet.button(c, "Close", false, false);
        done.setOnClickListener(x -> Sheet.close(true));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
        dl.topMargin = UiUtil.dp(c, 10);
        body.addView(done, dl);
    }
}
