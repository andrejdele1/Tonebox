package com.example.tonebox;

import java.util.ArrayList;
import java.util.List;

public class RecapSlides {
    public static class Slide {
        public int c1, c2, countTo = -1;
        public String kicker = "", big = "", sub = "", picKey;
        public Track picTrack;
        public boolean round;
        public List<String> lines = new ArrayList<>();
        public int[] bars;
        public String[] barLabels;
    }

    static final int[][] PAL = {
            {0xFF7B2FF7, 0xFF160A33}, {0xFFFF6B3D, 0xFF3A1208}, {0xFF1DB9A6, 0xFF06302B},
            {0xFFE5389A, 0xFF35091F}, {0xFF3D7BFF, 0xFF0A1A40}, {0xFFF2B01E, 0xFF3A2A04}};
    static final String[] DAYS = {"Mondays", "Tuesdays", "Wednesdays", "Thursdays", "Fridays", "Saturdays", "Sundays"};

    static Slide add(List<Slide> l, String kicker) {
        Slide s = new Slide();
        int[] p = PAL[l.size() % PAL.length];
        s.c1 = p[0];
        s.c2 = p[1];
        s.kicker = kicker;
        l.add(s);
        return s;
    }

    static String hour(int h) {
        if (h == 0) return "12 AM";
        if (h < 12) return h + " AM";
        if (h == 12) return "12 PM";
        return (h - 12) + " PM";
    }

    static int argmax(int[] a) {
        int b = 0;
        for (int i = 1; i < a.length; i++) if (a[i] > a[b]) b = i;
        return b;
    }

    static int sum(int[] a) {
        int t = 0;
        for (int v : a) t += v;
        return t;
    }

    public static List<Slide> build(Stats st) {
        List<Slide> l = new ArrayList<>();
        Slide s = add(l, "Tonebox Recap");
        s.big = Stats.recapName(st);
        s.sub = st.kind == 3 ? "Everything you've played" : Stats.label(st);

        if (st.minutes > 0) {
            s = add(l, "You listened for");
            s.countTo = st.minutes;
            s.big = "0";
            s.sub = "minutes";
            int hrs = st.minutes / 60;
            if (hrs > 0) s.lines.add("That's about " + hrs + (hrs == 1 ? " hour" : " hours") + " of music");
        }
        if (!st.songs.isEmpty()) {
            Stats.Item it = st.songs.get(0);
            s = add(l, "Your top song");
            s.big = it.title;
            s.sub = it.sub + " \u2022 " + Stats.plays(it.plays);
            s.picTrack = it.track;
            s.picKey = it.track == null ? null : CoverLoader.albumKey(it.track);
        }
        if (!st.artists.isEmpty()) {
            Stats.Item it = st.artists.get(0);
            s = add(l, "Your top artist");
            s.big = it.title;
            s.sub = Stats.plays(it.plays);
            s.picTrack = it.track;
            s.picKey = "artist:" + it.title;
            s.round = true;
        }
        if (!st.albums.isEmpty() && Usage.realAlbums()) {
            Stats.Item it = st.albums.get(0);
            s = add(l, "Your top album");
            s.big = it.title;
            s.sub = it.sub + " \u2022 " + Stats.plays(it.plays);
            s.picTrack = it.track;
            s.picKey = "album:" + it.title;
        }
        if (st.songs.size() > 1) {
            s = add(l, "Your top songs");
            for (int i = 0; i < Math.min(5, st.songs.size()); i++) {
                s.lines.add((i + 1) + "   " + st.songs.get(i).title + " \u2013 " + st.songs.get(i).sub);
            }
        }
        if (st.artists.size() > 1) {
            s = add(l, "Your top artists");
            for (int i = 0; i < Math.min(5, st.artists.size()); i++) {
                s.lines.add((i + 1) + "   " + st.artists.get(i).title);
            }
        }
        if (sum(st.hourMin) > 0) {
            s = add(l, "You listen most around");
            s.big = hour(argmax(st.hourMin));
            s.sub = "your peak hour";
            s.bars = st.hourMin;
            s.barLabels = new String[24];
            s.barLabels[0] = "12a";
            s.barLabels[6] = "6a";
            s.barLabels[12] = "12p";
            s.barLabels[18] = "6p";
        }
        if (sum(st.dayMin) > 0 && st.kind != 0) {
            s = add(l, "Your favorite day");
            s.big = DAYS[argmax(st.dayMin)];
            s.sub = "is when you play the most";
            s.bars = st.dayMin;
            s.barLabels = new String[]{"M", "T", "W", "T", "F", "S", "S"};
        }
        if (st.bestDayMin > 0) {
            s = add(l, "Your biggest day");
            s.big = st.bestDay;
            s.sub = st.bestDayMin + (st.bestDayMin == 1 ? " minute" : " minutes");
            if (st.streak > 1) s.lines.add("Longest streak: " + st.streak + " days in a row");
        }
        if (st.kind != 3 && !st.newArtists.isEmpty()) {
            s = add(l, "You discovered");
            s.countTo = st.newArtists.size();
            s.big = "0";
            s.sub = st.newArtists.size() == 1 ? "new artist" : "new artists";
            for (int i = 0; i < Math.min(5, st.newArtists.size()); i++) s.lines.add(st.newArtists.get(i));
        }
        s = add(l, "In total");
        s.countTo = st.plays;
        s.big = "0";
        s.sub = "plays across " + st.songCount + (st.songCount == 1 ? " song" : " songs")
                + " and " + st.artistCount + (st.artistCount == 1 ? " artist" : " artists");
        return l;
    }
}
