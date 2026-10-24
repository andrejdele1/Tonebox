package com.example.tonebox;

import android.content.Context;
import android.widget.Toast;
import java.util.*;

public class Tools {
    static class Change {
        Track t;
        String title, artist;
    }

    public static void open(final Context c, final LibraryScreen.Host host, final Runnable refresh) {
        Sheet.menu(c, "Tools",
                new Sheet.Opt("Edit several songs", () -> editMany(c, refresh)).icon(Icons.SLIDERS),
                new Sheet.Opt("Clean up song names", () -> cleanList(c, MusicLibrary.all, refresh)).icon(Icons.CHECK),
                new Sheet.Opt("Add a picture to songs", () -> host.pickForSongs()).icon(Icons.PALETTE),
                new Sheet.Opt("Remove pictures from songs", () -> removePics(c, refresh)).icon(Icons.CLOSE),
                new Sheet.Opt("Back up to a file", () -> host.backup()).icon(Icons.DOWN),
                new Sheet.Opt("Restore from a backup", () -> host.restore()).icon(Icons.UP));
    }

    public static List<Pickers.Shortcut> shortcuts() {
        List<Pickers.Shortcut> l = new ArrayList<>();
        List<MusicLibrary.Group> a = new ArrayList<>(MusicLibrary.artists);
        Collections.sort(a, (x, y) -> Integer.compare(y.tracks.size(), x.tracks.size()));
        for (int i = 0; i < Math.min(10, a.size()); i++) {
            l.add(new Pickers.Shortcut("All: " + a.get(i).name, a.get(i).tracks));
        }
        List<MusicLibrary.Group> b = new ArrayList<>(MusicLibrary.albums);
        Collections.sort(b, (x, y) -> Integer.compare(y.tracks.size(), x.tracks.size()));
        for (int i = 0; i < Math.min(10, b.size()); i++) {
            l.add(new Pickers.Shortcut("Album: " + b.get(i).name, b.get(i).tracks));
        }
        return l;
    }

    static void editMany(final Context c, final Runnable refresh) {
        List<Track> all = new ArrayList<>(MusicLibrary.all);
        MusicLibrary.sortTracks(all, 1);
        Pickers.songs(c, "Choose songs", "Next", all, null, shortcuts(), picked -> {
            final List<Track> sel = picked;
            Sheet.menu(c, sel.size() + (sel.size() == 1 ? " song" : " songs"),
                    new Sheet.Opt("Set artist", () -> Sheet.input(c, "Set artist", "", "Artist name", "Apply", s -> {
                        if (!s.trim().isEmpty()) setFields(sel, s.trim(), null, refresh);
                    })),
                    new Sheet.Opt("Set album", () -> Sheet.input(c, "Set album", "", "Album name", "Apply", s -> {
                        if (!s.trim().isEmpty()) setFields(sel, null, s.trim(), refresh);
                    })),
                    new Sheet.Opt("Clean up names", () -> cleanList(c, sel, refresh)));
        });
    }

    static void setFields(List<Track> sel, String artist, String album, Runnable refresh) {
        for (Track t : sel) {
            Edits.put(t, t.title, artist != null ? artist : t.artistRaw, album != null ? album : t.album, t.no);
        }
        Edits.saveEdits();
        Edits.finish();
        refresh.run();
    }

    static void removePics(final Context c, final Runnable refresh) {
        List<Track> with = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            if (ImagePicks.has(c, CoverLoader.songKey(t))) with.add(t);
        }
        if (with.isEmpty()) {
            Toast.makeText(c, "No songs have their own picture", Toast.LENGTH_SHORT).show();
            return;
        }
        MusicLibrary.sortTracks(with, 1);
        Pickers.songs(c, "Remove pictures", "Remove", with, null, null, picked -> {
            for (Track t : picked) ImagePicks.remove(c, CoverLoader.songKey(t));
            CoverLoader.clear();
            refresh.run();
        });
    }

    static String norm(String s) { return s.trim().toLowerCase(); }

    static boolean unknown(String a) {
        String n = norm(a);
        return n.isEmpty() || n.equals("unknown artist") || n.equals("<unknown>");
    }

    // removes track numbers like "01. ", "01 - ", "1) " or "01 " at the start
    static String stripNum(String s) {
        String r = s.trim();
        String a = r.replaceFirst("^\\(?\\d{1,3}\\)?\\s*(?:[.)](?!\\d)\\s*|-\\s+|_+)", "");
        if (a.equals(r)) a = r.replaceFirst("^0\\d\\s+", "");
        return a.trim();
    }

    // cuts "ft." and "feat." parts off an artist name
    static String featCut(String s) {
        String l = s.toLowerCase();
        String[] keys = {" ft.", " ft ", " feat.", " feat ", " featuring", " (ft", " (feat"};
        int best = -1;
        for (String k : keys) {
            int i = l.indexOf(k);
            if (i > 0 && (best < 0 || i < best)) best = i;
        }
        return best < 0 ? s.trim() : s.substring(0, best).trim();
    }

    static boolean bad(String n) {
        String[] w = {"remix", "live", "mix", "version", "edit", "intro", "outro", "instrumental", "remaster", "acoustic", "skit", "freestyle"};
        for (String x : w) {
            if (n.contains(x)) return true;
        }
        return n.length() < 2;
    }

    static void bump(Map<String, Integer> m, String k) {
        Integer v = m.get(k);
        m.put(k, v == null ? 1 : v + 1);
    }

    static List<Change> plan(List<Track> sel) {
        Map<String, Integer> cnt = new HashMap<>();
        Set<String> known = new HashSet<>();
        for (Track t : MusicLibrary.all) {
            if (!unknown(t.artistRaw)) known.add(norm(t.artistRaw));
            if (!unknown(t.artist)) known.add(norm(t.artist));
            String s = stripNum(t.title);
            int i = s.indexOf(" - ");
            if (i > 0 && s.indexOf(" - ", i + 3) < 0) {
                bump(cnt, norm(s.substring(0, i)));
                bump(cnt, norm(featCut(s.substring(i + 3))));
            }
        }
        for (Map.Entry<String, Integer> e : cnt.entrySet()) {
            if (e.getValue() >= 2 && !bad(e.getKey())) known.add(e.getKey());
        }
        List<Change> out = new ArrayList<>();
        for (Track t : sel) {
            String s = stripNum(t.title);
            String artist = null;
            int i = s.indexOf(" - ");
            if (i > 0 && s.indexOf(" - ", i + 3) < 0) {
                String a = s.substring(0, i).trim();
                String b = s.substring(i + 3).trim();
                String bn = featCut(b);
                if (known.contains(norm(a))) {
                    artist = a;
                    s = b;
                } else if (known.contains(norm(bn))) {
                    artist = bn;
                    String tail = b.substring(bn.length()).trim();
                    s = tail.isEmpty() ? a : a + " (" + tail + ")";
                }
            }
            s = s.replaceAll("\\s+", " ").trim();
            if (s.isEmpty()) continue;
            boolean setArtist = artist != null && unknown(t.artistRaw);
            if (!s.equals(t.title) || setArtist) {
                Change ch = new Change();
                ch.t = t;
                ch.title = s;
                ch.artist = setArtist ? artist : null;
                out.add(ch);
            }
        }
        return out;
    }

    static void cleanList(final Context c, List<Track> sel, final Runnable refresh) {
        final List<Change> ch = plan(sel);
        if (ch.isEmpty()) {
            Toast.makeText(c, "Nothing to clean up", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder(ch.size() + (ch.size() == 1 ? " song will change." : " songs will change."));
        for (int i = 0; i < Math.min(4, ch.size()); i++) {
            Change x = ch.get(i);
            sb.append("\n\n").append(x.t.title).append("\n\u2192 ").append(x.title);
            if (x.artist != null) sb.append("  (artist: ").append(x.artist).append(")");
        }
        Sheet.confirm(c, "Clean up names", sb.toString(), "Apply", "Cancel", false, () -> {
            for (Change x : ch) {
                Edits.put(x.t, x.title, x.artist != null ? x.artist : x.t.artistRaw, x.t.album, x.t.no);
            }
            Edits.saveEdits();
            Edits.finish();
            refresh.run();
        });
    }
}
