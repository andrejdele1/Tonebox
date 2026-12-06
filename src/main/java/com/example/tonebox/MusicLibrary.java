package com.example.tonebox;

import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.provider.MediaStore;
import java.util.*;

public class MusicLibrary {
    public static class Group {
        public String name, sub, key;
        public boolean liked, playlist;
        public long plId;
        public List<Track> tracks = new ArrayList<>();
        public int recent = Integer.MAX_VALUE;
        public long added;
    }

    public static List<Track> all = new ArrayList<>();
    public static List<Group> albums = new ArrayList<>();
    public static List<Group> artists = new ArrayList<>();
    public static Map<Long, Track> byId = new HashMap<>();
    static final Set<Long> liked = new HashSet<>();
    static final List<Long> recent = new ArrayList<>();
    static SharedPreferences sp;

    static String nz(String s, String def) {
        return (s == null || s.trim().isEmpty() || s.equals("<unknown>")) ? def : s.trim();
    }

    static String first(String s) {
        int i = s.indexOf(',');
        return (i > 0 ? s.substring(0, i) : s).trim();
    }

    static void readIds(String s, Collection<Long> out) {
        out.clear();
        for (String p : s.split(",")) {
            try { if (!p.isEmpty()) out.add(Long.parseLong(p)); } catch (Exception e) { }
        }
    }

    static void save(String key, Collection<Long> ids) {
        if (sp == null) return;
        StringBuilder sb = new StringBuilder();
        for (Long l : ids) sb.append(l).append(',');
        sp.edit().putString(key, sb.toString()).apply();
    }

    public static synchronized void load(Context c) {
        sp = c.getSharedPreferences("tonebox", 0);
        readIds(sp.getString("liked", ""), liked);
        readIds(sp.getString("recent", ""), recent);
        Edits.load();
        boolean aaOk = Build.VERSION.SDK_INT >= 30;
        String[] base = {"_id", "title", "artist", "album", "duration", "date_added", "album_id", "track", "_size"};
        String[] cols;
        if (aaOk) {
            cols = Arrays.copyOf(base, base.length + 1);
            cols[base.length] = "album_artist";
        } else {
            cols = base;
        }
        String sel = "(is_music != 0 OR mime_type = 'audio/mpeg') AND duration > 20000";
        List<Track> list = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols, sel, null, "_id ASC");
            while (cur != null && cur.moveToNext()) {
                Track t = new Track();
                t.id = cur.getLong(0);
                t.title = nz(cur.getString(1), "Unknown title");
                t.artistRaw = nz(cur.getString(2), "Unknown artist");
                String aa = aaOk ? cur.getString(9) : null;
                t.artist = nz(aa, "").isEmpty() ? first(t.artistRaw) : aa.trim();
                t.album = nz(cur.getString(3), "Unknown album");
                t.durationMs = cur.getLong(4);
                t.added = cur.getLong(5);
                t.albumId = cur.getLong(6);
                t.no = cur.getInt(7) % 1000;
                long size = cur.getLong(8);
                t.uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, t.id);
                t.origTitle = t.title;
                t.origArtist = t.artist;
                t.origArtistRaw = t.artistRaw;
                t.origAlbum = t.album;
                t.origNo = t.no;
                // the phone sometimes lists one file twice: same title, same length, same size
                String dup = t.origTitle + "\u0001" + (t.durationMs / 1000) + "\u0001" + size;
                if (!seen.add(dup)) continue;
                Edits.apply(t);
                list.add(t);
            }
        } catch (Exception e) {
        } finally {
            if (cur != null) cur.close();
        }
        Map<Long, Track> idm = new HashMap<>();
        for (Track t : list) idm.put(t.id, t);
        byId = idm;
        all = list;
        group(list);
        Usage.load(sp);
        Playlists.load();
        rank();
    }

    static void group(List<Track> list) {
        Map<String, Group> am = new LinkedHashMap<>(), rm = new LinkedHashMap<>();
        for (Track t : list) {
            String ak = t.album + "\u0001" + t.artist;
            Group a = am.get(ak);
            if (a == null) {
                a = new Group();
                a.name = t.album;
                a.sub = "Album \u2022 " + t.artist;
                a.key = "album:" + t.album;
                am.put(ak, a);
            }
            a.tracks.add(t);
            Group r = rm.get(t.artist);
            if (r == null) {
                r = new Group();
                r.name = t.artist;
                r.key = "artist:" + t.artist;
                rm.put(t.artist, r);
            }
            r.tracks.add(t);
        }
        for (Group a : am.values()) {
            Collections.sort(a.tracks, (x, y) -> x.no != y.no ? Integer.compare(x.no, y.no) : x.title.compareToIgnoreCase(y.title));
            Edits.orderTracks(a.key, a.tracks);
        }
        for (Group r : rm.values()) {
            Collections.sort(r.tracks, (x, y) -> x.title.compareToIgnoreCase(y.title));
            r.sub = "Artist \u2022 " + r.tracks.size() + " songs";
        }
        albums = new ArrayList<>(am.values());
        artists = new ArrayList<>(rm.values());
    }

    // rebuild albums and artists after songs were renamed or moved
    public static synchronized void regroup() {
        group(all);
        rank();
    }

    public static Group find(String key) {
        if (key == null) return null;
        List<Group> src = key.startsWith("artist:") ? artists : albums;
        for (Group g : src) {
            if (key.equals(g.key)) return g;
        }
        return null;
    }

    static synchronized void rank() {
        Map<Long, Integer> r = new HashMap<>();
        for (int i = 0; i < recent.size(); i++) r.put(recent.get(i), i);
        for (Track t : all) {
            Integer v = r.get(t.id);
            t.recent = v == null ? Integer.MAX_VALUE : v;
        }
        for (Group g : albums) calc(g);
        for (Group g : artists) calc(g);
        for (Group g : Playlists.list) calc(g);
    }

    static void calc(Group g) {
        g.recent = Integer.MAX_VALUE;
        g.added = 0;
        for (Track t : g.tracks) {
            g.recent = Math.min(g.recent, t.recent);
            g.added = Math.max(g.added, t.added);
        }
    }

    public static boolean isLiked(Track t) { return liked.contains(t.id); }

    public static void toggleLike(Track t) {
        if (!liked.remove(t.id)) liked.add(t.id);
        save("liked", liked);
    }

    public static List<Track> likedTracks() {
        List<Track> l = new ArrayList<>();
        for (Track t : all) if (liked.contains(t.id)) l.add(t);
        sortTracks(l, 2);
        return l;
    }

    public static Group likedGroup() {
        Group g = new Group();
        g.liked = true;
        g.name = "Liked Songs";
        g.key = "liked";
        g.tracks = likedTracks();
        g.sub = "Playlist \u2022 " + g.tracks.size() + " songs";
        return g;
    }

    public static synchronized void played(Track t) {
        recent.remove(Long.valueOf(t.id));
        recent.add(0, t.id);
        while (recent.size() > 300) recent.remove(recent.size() - 1);
        save("recent", recent);
        rank();
    }

    public static void sortTracks(List<Track> l, final int mode) {
        Collections.sort(l, (a, b) -> {
            if (mode == 1) return a.title.compareToIgnoreCase(b.title);
            if (mode == 2) return Long.compare(b.added, a.added);
            int c = Integer.compare(a.recent, b.recent);
            return c != 0 ? c : Long.compare(b.added, a.added);
        });
    }

    public static void sortGroups(List<Group> l, final int mode) {
        Collections.sort(l, (a, b) -> {
            if (mode == 1) return a.name.compareToIgnoreCase(b.name);
            if (mode == 2) return Long.compare(b.added, a.added);
            int c = Integer.compare(a.recent, b.recent);
            return c != 0 ? c : Long.compare(b.added, a.added);
        });
    }
}
