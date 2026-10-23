package com.example.tonebox;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

public class Playlists {
    public static List<MusicLibrary.Group> list = new ArrayList<>();

    static SharedPreferences sp() { return MusicLibrary.sp; }

    public static String sub(MusicLibrary.Group g) {
        return "Playlist \u2022 " + g.tracks.size() + " songs";
    }

    static MusicLibrary.Group make(long id, String name, List<Track> tracks) {
        MusicLibrary.Group g = new MusicLibrary.Group();
        g.playlist = true;
        g.plId = id;
        g.name = name;
        g.key = "pl:" + id;
        g.tracks = tracks;
        g.sub = sub(g);
        return g;
    }

    public static void load() {
        List<MusicLibrary.Group> out = new ArrayList<>();
        SharedPreferences s = sp();
        if (s != null) {
            for (String p : s.getString("pl_ids", "").split(",")) {
                if (p.isEmpty()) continue;
                try {
                    long id = Long.parseLong(p);
                    List<Long> ids = new ArrayList<>();
                    MusicLibrary.readIds(s.getString("pl_" + id + "_songs", ""), ids);
                    List<Track> ts = new ArrayList<>();
                    for (Long l : ids) {
                        Track t = MusicLibrary.byId.get(l);
                        if (t != null) ts.add(t);
                    }
                    out.add(make(id, s.getString("pl_" + id + "_name", "Playlist"), ts));
                } catch (Exception e) { }
            }
        }
        list = out;
    }

    static void saveIds() {
        StringBuilder sb = new StringBuilder();
        for (MusicLibrary.Group g : list) sb.append(g.plId).append(',');
        sp().edit().putString("pl_ids", sb.toString()).apply();
    }

    static void saveSongs(MusicLibrary.Group g) {
        StringBuilder sb = new StringBuilder();
        for (Track t : g.tracks) sb.append(t.id).append(',');
        sp().edit().putString("pl_" + g.plId + "_songs", sb.toString()).apply();
        g.sub = sub(g);
        MusicLibrary.calc(g);
    }

    public static MusicLibrary.Group create(String name) {
        long id = System.currentTimeMillis();
        String n = name.trim().isEmpty() ? "New playlist" : name.trim();
        MusicLibrary.Group g = make(id, n, new ArrayList<Track>());
        list.add(g);
        sp().edit().putString("pl_" + id + "_name", n).apply();
        saveIds();
        saveSongs(g);
        return g;
    }

    public static void rename(MusicLibrary.Group g, String name) {
        String n = name.trim();
        if (n.isEmpty()) return;
        g.name = n;
        sp().edit().putString("pl_" + g.plId + "_name", n).apply();
    }

    public static void delete(Context c, MusicLibrary.Group g) {
        list.remove(g);
        sp().edit().remove("pl_" + g.plId + "_name").remove("pl_" + g.plId + "_songs").apply();
        saveIds();
        ImagePicks.remove(c, g.key);
    }

    public static void add(MusicLibrary.Group g, Collection<Track> ts) {
        for (Track t : ts) {
            if (!g.tracks.contains(t)) g.tracks.add(t);
        }
        saveSongs(g);
    }

    public static void remove(MusicLibrary.Group g, Track t) {
        g.tracks.remove(t);
        saveSongs(g);
    }
}
