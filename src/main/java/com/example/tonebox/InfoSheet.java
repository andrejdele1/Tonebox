package com.example.tonebox;

import android.content.Context;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class InfoSheet {
    public static void open(final Context c, final Track t) {
        new Thread(() -> {
            final List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Title", t.title});
            rows.add(new String[]{"Artist", t.artistRaw});
            rows.add(new String[]{"Album", t.album});
            if (t.no > 0) rows.add(new String[]{"Track number", String.valueOf(t.no)});
            rows.add(new String[]{"Length", UiUtil.time(t.durationMs)});
            try {
                Cursor cur = c.getContentResolver().query(t.uri, new String[]{"_display_name", "relative_path", "_size"}, null, null, null);
                if (cur != null) {
                    if (cur.moveToFirst()) {
                        rows.add(new String[]{"File", cur.getString(0)});
                        String rp = cur.getString(1);
                        if (rp != null) rows.add(new String[]{"Folder", rp});
                        long size = cur.getLong(2);
                        rows.add(new String[]{"Size", String.format(Locale.US, "%.1f MB", size / 1048576.0)});
                    }
                    cur.close();
                }
            } catch (Exception e) { }
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(c, t.uri);
                String br = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
                String mime = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE);
                if (mime != null) rows.add(new String[]{"Format", mime.replace("audio/", "")});
                if (br != null) rows.add(new String[]{"Bitrate", (Integer.parseInt(br) / 1000) + " kbps"});
            } catch (Exception e) {
            } finally {
                try {
                    r.release();
                } catch (Exception e) { }
            }
            rows.add(new String[]{"Added", new SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(new Date(t.added * 1000L))});
            int plays = 0;
            long last = 0, sec = 0;
            synchronized (PlayLog.class) {
                for (PlayLog.Ev ev : PlayLog.events) {
                    if (ev.id == t.id) {
                        plays++;
                        last = Math.max(last, ev.ts);
                    }
                }
                for (long[] sg : PlayLog.segs) {
                    if (sg[1] == t.id) sec += sg[2];
                }
            }
            rows.add(new String[]{"Plays", String.valueOf(plays)});
            rows.add(new String[]{"Time listened", (sec / 60) + " min"});
            if (last > 0) {
                rows.add(new String[]{"Last played", new SimpleDateFormat("d MMM yyyy, HH:mm", Locale.ENGLISH).format(new Date(last))});
            }
            CoverLoader.main.post(() -> show(c, rows));
        }).start();
    }

    static void show(Context c, List<String[]> rows) {
        LinearLayout body = Sheet.open(c, "Song info", true);
        ScrollView sv = new ScrollView(c);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        for (String[] row : rows) {
            TextView l = UiUtil.tv(c, row[0], 12, UiUtil.SUB, true);
            l.setPadding(0, UiUtil.dp(c, 12), 0, 0);
            TextView v = UiUtil.tv(c, row[1], 15, UiUtil.TEXT, false);
            v.setSingleLine(false);
            col.addView(l);
            col.addView(v);
        }
        body.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        TextView done = Sheet.button(c, "Close", false, false);
        done.setOnClickListener(x -> Sheet.close(true));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
        dl.topMargin = UiUtil.dp(c, 10);
        body.addView(done, dl);
    }
}
