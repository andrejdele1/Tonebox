package com.example.tonebox;

import java.util.*;

public class Smart {
    static final String[] KEYS = {"smart:most", "smart:repeat", "smart:forgot", "smart:unplayed", "smart:new"};
    static final String[] NAMES = {"Most played", "On repeat", "Forgotten favorites", "Not played yet", "Recently added"};

    static class St {
        int plays, recent;
        long last;
    }

    public static String nameOf(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) return NAMES[i];
        }
        return "Playlist";
    }

    static Map<Long, St> stats() {
        List<PlayLog.Ev> ev;
        synchronized (PlayLog.class) {
            ev = new ArrayList<>(PlayLog.events);
        }
        long now = System.currentTimeMillis();
        Map<Long, St> m = new HashMap<>();
        for (PlayLog.Ev e : ev) {
            St s = m.get(e.id);
            if (s == null) {
                s = new St();
                m.put(e.id, s);
            }
            s.plays++;
            s.last = Math.max(s.last, e.ts);
            if (now - e.ts < 14L * 86400000L) s.recent++;
        }
        return m;
    }

    static MusicLibrary.Group make(int i, List<Track> tracks) {
        MusicLibrary.Group g = new MusicLibrary.Group();
        g.name = NAMES[i];
        g.key = KEYS[i];
        g.tracks = tracks;
        g.sub = "Smart playlist \u2022 " + tracks.size() + " songs";
        return g;
    }

    static List<Track> top(List<Track> l, int n) {
        return new ArrayList<>(l.subList(0, Math.min(n, l.size())));
    }

    public static List<MusicLibrary.Group> all() {
        final Map<Long, St> m = stats();
        long now = System.currentTimeMillis();
        List<MusicLibrary.Group> out = new ArrayList<>();

        List<Track> a = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            if (m.containsKey(t.id)) a.add(t);
        }
        Collections.sort(a, (x, y) -> Integer.compare(m.get(y.id).plays, m.get(x.id).plays));
        out.add(make(0, top(a, 50)));

        List<Track> b = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            St s = m.get(t.id);
            if (s != null && s.recent >= 3) b.add(t);
        }
        Collections.sort(b, (x, y) -> Integer.compare(m.get(y.id).recent, m.get(x.id).recent));
        out.add(make(1, top(b, 30)));

        List<Track> f = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            St s = m.get(t.id);
            if (s != null && s.plays >= 3 && now - s.last > 30L * 86400000L) f.add(t);
        }
        Collections.sort(f, (x, y) -> Integer.compare(m.get(y.id).plays, m.get(x.id).plays));
        out.add(make(2, top(f, 50)));

        List<Track> u = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            if (!m.containsKey(t.id)) u.add(t);
        }
        MusicLibrary.sortTracks(u, 2);
        out.add(make(3, top(u, 200)));

        List<Track> n = new ArrayList<>(MusicLibrary.all);
        MusicLibrary.sortTracks(n, 2);
        out.add(make(4, top(n, 50)));
        return out;
    }

    public static MusicLibrary.Group find(String key) {
        for (MusicLibrary.Group g : all()) {
            if (g.key.equals(key)) return g;
        }
        return null;
    }
}
