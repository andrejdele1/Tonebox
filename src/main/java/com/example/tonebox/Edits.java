package com.example.tonebox;

import android.content.Context;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.*;

public class Edits {
    public static class E {
        public String title, artist, album;
        public int no = -1;
    }

    static Context app;
    static final Map<Long, E> map = new HashMap<>();
    static final Map<String, List<Long>> order = new HashMap<>();
    static final String NULL = "\u0001";

    public static void init(Context c) { app = c.getApplicationContext(); }

    static File file(String n) { return new File(app.getFilesDir(), n); }

    static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    static String enc(String s) { return s == null ? NULL : clean(s); }

    static String dec(String s) { return NULL.equals(s) ? null : s; }

    public static synchronized void load() {
        map.clear();
        order.clear();
        if (app == null) return;
        try {
            BufferedReader r = new BufferedReader(new FileReader(file("edits.txt")));
            String line;
            while ((line = r.readLine()) != null) {
                try {
                    String[] p = line.split("\t", -1);
                    if (p.length < 5) continue;
                    E e = new E();
                    e.title = dec(p[1]);
                    e.artist = dec(p[2]);
                    e.album = dec(p[3]);
                    e.no = Integer.parseInt(p[4]);
                    map.put(Long.parseLong(p[0]), e);
                } catch (Exception x) { }
            }
            r.close();
        } catch (Exception x) { }
        try {
            BufferedReader r = new BufferedReader(new FileReader(file("order.txt")));
            String line;
            while ((line = r.readLine()) != null) {
                try {
                    int i = line.indexOf('\t');
                    if (i <= 0) continue;
                    List<Long> ids = new ArrayList<>();
                    for (String s : line.substring(i + 1).split(",")) {
                        if (!s.isEmpty()) ids.add(Long.parseLong(s));
                    }
                    order.put(line.substring(0, i), ids);
                } catch (Exception x) { }
            }
            r.close();
        } catch (Exception x) { }
    }

    public static synchronized void saveEdits() {
        if (app == null) return;
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<Long, E> en : map.entrySet()) {
                E e = en.getValue();
                sb.append(en.getKey()).append('\t').append(enc(e.title)).append('\t').append(enc(e.artist))
                        .append('\t').append(enc(e.album)).append('\t').append(e.no).append('\n');
            }
            FileWriter w = new FileWriter(file("edits.txt"), false);
            w.write(sb.toString());
            w.close();
        } catch (Exception x) { }
    }

    public static synchronized void saveOrder(String key, List<Track> tracks) {
        List<Long> ids = new ArrayList<>();
        for (Track t : tracks) ids.add(t.id);
        order.put(key, ids);
        if (app == null) return;
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, List<Long>> en : order.entrySet()) {
                sb.append(clean(en.getKey())).append('\t');
                for (Long id : en.getValue()) sb.append(id).append(',');
                sb.append('\n');
            }
            FileWriter w = new FileWriter(file("order.txt"), false);
            w.write(sb.toString());
            w.close();
        } catch (Exception x) { }
    }

    // puts songs of an album in the saved order, new songs go to the end
    public static void orderTracks(String key, List<Track> tracks) {
        List<Long> ids = order.get(key);
        if (ids == null) return;
        final Map<Long, Integer> pos = new HashMap<>();
        for (int i = 0; i < ids.size(); i++) pos.put(ids.get(i), i);
        Collections.sort(tracks, (a, b) -> {
            Integer x = pos.get(a.id), y = pos.get(b.id);
            if (x == null && y == null) return 0;
            if (x == null) return 1;
            if (y == null) return -1;
            return Integer.compare(x, y);
        });
    }

    public static boolean has(Track t) { return map.containsKey(t.id); }

    static void restore(Track t) {
        t.title = t.origTitle;
        t.artist = t.origArtist;
        t.artistRaw = t.origArtistRaw;
        t.album = t.origAlbum;
        t.no = t.origNo;
    }

    public static void apply(Track t) {
        E e = map.get(t.id);
        if (e == null) return;
        if (e.title != null) t.title = e.title;
        if (e.artist != null) {
            t.artistRaw = e.artist;
            t.artist = e.artist;
        }
        if (e.album != null) t.album = e.album;
        if (e.no >= 0) t.no = e.no;
    }

    // remembers new info for a song; call saveEdits() and finish() afterwards
    public static void put(Track t, String title, String artist, String album, int no) {
        E e = new E();
        if (!title.equals(t.origTitle)) e.title = title;
        if (!artist.equals(t.origArtistRaw)) e.artist = artist;
        if (!album.equals(t.origAlbum)) e.album = album;
        if (no != t.origNo) e.no = no < 0 ? 0 : no;
        if (e.title == null && e.artist == null && e.album == null && e.no < 0) map.remove(t.id);
        else map.put(t.id, e);
        restore(t);
        apply(t);
    }

    public static void reset(Track t) {
        map.remove(t.id);
        restore(t);
    }

    public static void finish() {
        MusicLibrary.regroup();
        remapStats();
        PlayerState.notifyChanged();
    }

    // stats show the current names of songs that are still on the phone
    public static void remapStats() {
        synchronized (PlayLog.class) {
            for (PlayLog.Ev e : PlayLog.events) {
                Track t = MusicLibrary.byId.get(e.id);
                if (t == null) continue;
                e.title = clean(t.title);
                e.artist = clean(t.artist);
                e.album = clean(t.album);
            }
        }
    }
}
