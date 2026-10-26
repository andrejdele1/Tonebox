package com.example.tonebox;

import android.content.SharedPreferences;
import java.util.*;

public class Usage {
    static final Map<String, Integer> counts = new HashMap<>();
    static SharedPreferences sp;

    public static void load(SharedPreferences s) {
        sp = s;
        counts.clear();
        for (String line : s.getString("counts", "").split("\n")) {
            int i = line.indexOf('\t');
            if (i <= 0) continue;
            try {
                counts.put(line.substring(i + 1), Integer.parseInt(line.substring(0, i)));
            } catch (Exception e) { }
        }
    }

    public static int count(String key) {
        Integer v = counts.get(key);
        return v == null ? 0 : v;
    }

    static void inc(String key) { counts.put(key, count(key) + 1); }

    public static synchronized void play(Track t, String source) {
        String ak = "album:" + t.album, rk = "artist:" + t.artist;
        inc(ak);
        inc(rk);
        if (source != null && !source.equals(ak) && !source.equals(rk)) inc(source);
        save();
    }

    static void save() {
        if (sp == null) return;
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            sb.append(e.getValue()).append('\t').append(e.getKey()).append('\n');
        }
        sp.edit().putString("counts", sb.toString()).apply();
    }

    // true when the library has at least 2 albums that aren't "Unknown album"
    public static boolean realAlbums() {
        int n = 0;
        for (MusicLibrary.Group g : MusicLibrary.albums) {
            if (!g.name.equals("Unknown album")) n++;
        }
        return n >= 2;
    }

    public static List<MusicLibrary.Group> top(int limit) {
        List<MusicLibrary.Group> c = new ArrayList<>();
        c.addAll(Playlists.list);
        if (realAlbums()) c.addAll(MusicLibrary.albums);
        c.addAll(MusicLibrary.artists);
        Collections.sort(c, (a, b) -> {
            int x = Integer.compare(count(b.key), count(a.key));
            if (x != 0) return x;
            x = Integer.compare(a.recent, b.recent);
            return x != 0 ? x : Long.compare(b.added, a.added);
        });
        return new ArrayList<>(c.subList(0, Math.min(limit, c.size())));
    }
}
