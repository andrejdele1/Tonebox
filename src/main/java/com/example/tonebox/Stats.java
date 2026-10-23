package com.example.tonebox;

import java.text.SimpleDateFormat;
import java.util.*;

public class Stats {
    public static class Item {
        public String key, title, sub = "";
        public long id;
        public int plays;
        public Track track;
    }

    public long from, to;
    public int kind, back, minutes, plays, songCount, artistCount, bestDayMin, streak;
    public String bestDay = "";
    public List<Item> songs = new ArrayList<>(), artists = new ArrayList<>(), albums = new ArrayList<>();
    public int[] hourMin = new int[24], dayMin = new int[7];
    public List<String> newArtists = new ArrayList<>();

    static void zero(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
    }

    // kind: 0 week (Mon-Sun), 1 month, 2 year, 3 all time. back: 0 = current, 1 = previous...
    public static long[] range(int kind, int back) {
        if (kind > 2) return new long[]{0, Long.MAX_VALUE};
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        zero(c);
        long from, to;
        if (kind == 0) {
            c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
            c.add(Calendar.DAY_OF_MONTH, -7 * back);
            from = c.getTimeInMillis();
            c.add(Calendar.DAY_OF_MONTH, 7);
            to = c.getTimeInMillis();
        } else if (kind == 1) {
            c.set(Calendar.DAY_OF_MONTH, 1);
            c.add(Calendar.MONTH, -back);
            from = c.getTimeInMillis();
            c.add(Calendar.MONTH, 1);
            to = c.getTimeInMillis();
        } else {
            c.set(Calendar.MONTH, Calendar.JANUARY);
            c.set(Calendar.DAY_OF_MONTH, 1);
            c.add(Calendar.YEAR, -back);
            from = c.getTimeInMillis();
            c.add(Calendar.YEAR, 1);
            to = c.getTimeInMillis();
        }
        return new long[]{from, to};
    }

    public static String label(Stats s) {
        Locale en = Locale.ENGLISH;
        if (s.kind == 1) return new SimpleDateFormat("MMMM yyyy", en).format(new Date(s.from));
        if (s.kind == 2) return new SimpleDateFormat("yyyy", en).format(new Date(s.from));
        if (s.kind == 3) return "All time";
        Calendar a = Calendar.getInstance();
        a.setTimeInMillis(s.from);
        Calendar b = Calendar.getInstance();
        b.setTimeInMillis(s.to - 1);
        String first = a.get(Calendar.MONTH) == b.get(Calendar.MONTH)
                ? new SimpleDateFormat("d", en).format(new Date(s.from))
                : new SimpleDateFormat("d MMM", en).format(new Date(s.from));
        return first + "\u2013" + new SimpleDateFormat("d MMM", en).format(new Date(s.to - 1));
    }

    public static String heading(Stats s) {
        if (s.kind == 3) return "All time";
        String[] unit = {"week", "month", "year"};
        if (s.back == 0) return "This " + unit[s.kind];
        if (s.back == 1) return "Last " + unit[s.kind];
        return label(s);
    }

    public static String phrase(Stats s) {
        if (s.kind == 3) return "in total";
        String[] unit = {"week", "month", "year"};
        if (s.back == 0) return "this " + unit[s.kind];
        if (s.back == 1) return "last " + unit[s.kind];
        return "in " + label(s);
    }

    public static String recapName(Stats s) {
        if (s.kind == 0) return "Your week";
        if (s.kind == 1) return "Your " + new SimpleDateFormat("MMMM", Locale.ENGLISH).format(new Date(s.from));
        if (s.kind == 2) return "Your " + new SimpleDateFormat("yyyy", Locale.ENGLISH).format(new Date(s.from));
        return "Your all-time recap";
    }

    public static String plays(int n) { return n + (n == 1 ? " play" : " plays"); }

    public static MusicLibrary.Group groupOf(boolean artist, String name) {
        for (MusicLibrary.Group g : artist ? MusicLibrary.artists : MusicLibrary.albums) {
            if (g.name.equals(name)) return g;
        }
        return null;
    }

    static Track first(MusicLibrary.Group g) {
        return g == null || g.tracks.isEmpty() ? null : g.tracks.get(0);
    }

    static void bump(Map<String, Item> m, String key, String title, String sub, long id) {
        Item it = m.get(key);
        if (it == null) {
            it = new Item();
            it.key = key;
            it.title = title;
            it.sub = sub == null ? "" : sub;
            it.id = id;
            m.put(key, it);
        }
        it.plays++;
    }

    static List<Item> sorted(Map<String, Item> m) {
        List<Item> l = new ArrayList<>(m.values());
        Collections.sort(l, (a, b) -> a.plays != b.plays ? Integer.compare(b.plays, a.plays) : a.title.compareToIgnoreCase(b.title));
        return l;
    }

    public static Stats of(int kind, int back) {
        Stats s = new Stats();
        long[] r = range(kind, back);
        s.kind = kind;
        s.back = back;
        s.from = r[0];
        s.to = r[1];
        List<PlayLog.Ev> ev;
        Map<Long, Integer> hr;
        synchronized (PlayLog.class) {
            ev = new ArrayList<>(PlayLog.events);
            hr = new HashMap<>(PlayLog.hours);
        }
        Map<String, Item> sm = new HashMap<>(), am = new HashMap<>(), bm = new HashMap<>();
        Set<String> before = new HashSet<>();
        for (PlayLog.Ev e : ev) {
            if (e.ts < s.from) { before.add(e.artist); continue; }
            if (e.ts >= s.to) continue;
            s.plays++;
            bump(sm, String.valueOf(e.id), e.title, e.artist, e.id);
            bump(am, e.artist, e.artist, null, 0);
            bump(bm, e.album, e.album, e.artist, 0);
        }
        s.songs = sorted(sm);
        s.artists = sorted(am);
        s.albums = sorted(bm);
        s.songCount = s.songs.size();
        s.artistCount = s.artists.size();
        for (Item it : s.songs) it.track = MusicLibrary.byId.get(it.id);
        for (Item it : s.artists) it.track = first(groupOf(true, it.title));
        for (Item it : s.albums) it.track = first(groupOf(false, it.title));
        for (Item it : s.artists) if (!before.contains(it.title)) s.newArtists.add(it.title);

        TimeZone tz = TimeZone.getDefault();
        Calendar c = Calendar.getInstance();
        long total = 0;
        int[] hs = new int[24], ds = new int[7];
        Map<Long, Integer> dayMap = new HashMap<>();
        Map<Long, Long> dayTs = new HashMap<>();
        for (Map.Entry<Long, Integer> e : hr.entrySet()) {
            long ts = e.getKey() * 3600000L;
            if (ts < s.from || ts >= s.to) continue;
            int sec = e.getValue();
            c.setTimeInMillis(ts);
            total += sec;
            hs[c.get(Calendar.HOUR_OF_DAY)] += sec;
            ds[(c.get(Calendar.DAY_OF_WEEK) + 5) % 7] += sec;
            long dn = (ts + tz.getOffset(ts)) / 86400000L;
            Integer old = dayMap.get(dn);
            dayMap.put(dn, (old == null ? 0 : old) + sec);
            dayTs.put(dn, ts);
        }
        s.minutes = (int) (total / 60);
        for (int i = 0; i < 24; i++) s.hourMin[i] = hs[i] / 60;
        for (int i = 0; i < 7; i++) s.dayMin[i] = ds[i] / 60;
        long bestDn = -1;
        int bestSec = 0;
        for (Map.Entry<Long, Integer> e : dayMap.entrySet()) {
            if (e.getValue() > bestSec) { bestSec = e.getValue(); bestDn = e.getKey(); }
        }
        if (bestDn >= 0) {
            s.bestDay = new SimpleDateFormat("EEEE d MMM", Locale.ENGLISH).format(new Date(dayTs.get(bestDn)));
            s.bestDayMin = bestSec / 60;
        }
        List<Long> dl = new ArrayList<>(dayMap.keySet());
        Collections.sort(dl);
        int run = 0;
        long prev = -10;
        for (long dn : dl) {
            run = dn == prev + 1 ? run + 1 : 1;
            s.streak = Math.max(s.streak, run);
            prev = dn;
        }
        return s;
    }

    // for every artist: in how many weeks they were in the weekly top 5 (all history)
    public static Map<String, Integer> weeksTop5() {
        List<PlayLog.Ev> ev;
        synchronized (PlayLog.class) { ev = new ArrayList<>(PlayLog.events); }
        TimeZone tz = TimeZone.getDefault();
        Map<Long, Map<String, Integer>> wk = new HashMap<>();
        for (PlayLog.Ev e : ev) {
            long dn = (e.ts + tz.getOffset(e.ts)) / 86400000L;
            long w = Math.floorDiv(dn - 4, 7L);
            Map<String, Integer> m = wk.get(w);
            if (m == null) { m = new HashMap<>(); wk.put(w, m); }
            Integer old = m.get(e.artist);
            m.put(e.artist, (old == null ? 0 : old) + 1);
        }
        Map<String, Integer> out = new HashMap<>();
        for (Map<String, Integer> m : wk.values()) {
            List<Map.Entry<String, Integer>> es = new ArrayList<>(m.entrySet());
            Collections.sort(es, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
            for (int i = 0; i < Math.min(5, es.size()); i++) {
                String k = es.get(i).getKey();
                Integer old = out.get(k);
                out.put(k, (old == null ? 0 : old) + 1);
            }
        }
        return out;
    }

    public static List<Stats> pastList(int kind, int max) {
        List<Stats> out = new ArrayList<>();
        if (kind > 2) return out;
        long earliest = Long.MAX_VALUE;
        synchronized (PlayLog.class) {
            if (!PlayLog.events.isEmpty()) earliest = PlayLog.events.get(0).ts;
            for (Long h : PlayLog.hours.keySet()) earliest = Math.min(earliest, h * 3600000L);
        }
        for (int b = 1; b <= 60 && out.size() < max; b++) {
            long[] r = range(kind, b);
            if (r[1] <= earliest) break;
            Stats s = of(kind, b);
            if (s.plays > 0) out.add(s);
        }
        return out;
    }
        }
