package com.example.tonebox;

import android.content.Context;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayLog {
    public static class Ev {
        public long ts, id;
        public String title, artist, album;
    }

    static Context app;
    public static final List<Ev> events = new ArrayList<>();
    public static final Map<Long, Integer> hours = new HashMap<>(); // epoch hour -> seconds listened
    public static final List<long[]> segs = new ArrayList<>(); // {timestamp, trackId, seconds listened}

    static Track cur;
    static long lastTick, curMs, msAcc, sinceWrite, segMs;
    static boolean counted, dirty;

    public static void init(Context c) { app = c.getApplicationContext(); }

    static File file(String name) { return new File(app.getFilesDir(), name); }

    static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    public static synchronized void load() {
        if (app == null) return;
        List<Ev> ev = new ArrayList<>();
        Map<Long, Integer> hr = new HashMap<>();
        List<long[]> sg = new ArrayList<>();
        try {
            BufferedReader r = new BufferedReader(new FileReader(file("plays.log")));
            String line;
            while ((line = r.readLine()) != null) {
                try {
                    String[] p = line.split("\t", -1);
                    if (p.length < 5) continue;
                    Ev e = new Ev();
                    e.ts = Long.parseLong(p[0]);
                    e.id = Long.parseLong(p[1]);
                    e.artist = p[2];
                    e.album = p[3];
                    e.title = p[4];
                    ev.add(e);
                } catch (Exception x) { }
            }
            r.close();
        } catch (Exception x) { }
        try {
            BufferedReader r = new BufferedReader(new FileReader(file("hours.txt")));
            String line;
            while ((line = r.readLine()) != null) {
                try {
                    String[] p = line.split("\t");
                    hr.put(Long.parseLong(p[0]), Integer.parseInt(p[1]));
                } catch (Exception x) { }
            }
            r.close();
        } catch (Exception x) { }
        try {
            BufferedReader r = new BufferedReader(new FileReader(file("listen.log")));
            String line;
            while ((line = r.readLine()) != null) {
                try {
                    String[] p = line.split("\t");
                    sg.add(new long[]{Long.parseLong(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2])});
                } catch (Exception x) { }
            }
            r.close();
        } catch (Exception x) { }
        events.clear();
        events.addAll(ev);
        hours.clear();
        hours.putAll(hr);
        segs.clear();
        segs.addAll(sg);
    }

    public static synchronized void start(Track t) {
        flush();
        cur = t;
        curMs = 0;
        segMs = 0;
        counted = false;
        lastTick = SystemClock.elapsedRealtime();
    }

    // called every second by the player service
    public static synchronized void tick(boolean playing) {
        long now = SystemClock.elapsedRealtime();
        long d = Math.min(now - lastTick, 2500);
        lastTick = now;
        if (!playing || cur == null || app == null) return;
        curMs += d;
        segMs += d;
        msAcc += d;
        sinceWrite += d;
        if (msAcc >= 1000) {
            int s = (int) (msAcc / 1000);
            msAcc %= 1000;
            long h = System.currentTimeMillis() / 3600000L;
            Integer v = hours.get(h);
            hours.put(h, (v == null ? 0 : v) + s);
            dirty = true;
        }
        if (!counted && curMs >= 30000) {
            counted = true;
            record(cur);
        }
        if (sinceWrite >= 60000) flush();
    }

    static void record(Track t) {
        Ev e = new Ev();
        e.ts = System.currentTimeMillis();
        e.id = t.id;
        e.title = clean(t.title);
        e.artist = clean(t.artist);
        e.album = clean(t.album);
        events.add(e);
        try {
            FileWriter w = new FileWriter(file("plays.log"), true);
            w.write(e.ts + "\t" + e.id + "\t" + e.artist + "\t" + e.album + "\t" + e.title + "\n");
            w.close();
        } catch (Exception x) { }
        Usage.play(t, PlayerState.sourceKey);
    }

    // writes how many seconds you listened to the current song since the last write
    static void writeSeg() {
        if (cur == null || segMs < 1000) return;
        long sec = segMs / 1000;
        segMs %= 1000;
        long ts = System.currentTimeMillis();
        segs.add(new long[]{ts, cur.id, sec});
        try {
            FileWriter w = new FileWriter(file("listen.log"), true);
            w.write(ts + "\t" + cur.id + "\t" + sec + "\n");
            w.close();
        } catch (Exception x) { }
    }

    public static synchronized void flush() {
        sinceWrite = 0;
        if (app == null) return;
        writeSeg();
        if (!dirty) return;
        dirty = false;
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<Long, Integer> e : hours.entrySet()) {
                sb.append(e.getKey()).append('\t').append(e.getValue()).append('\n');
            }
            FileWriter w = new FileWriter(file("hours.txt"), false);
            w.write(sb.toString());
            w.close();
        } catch (Exception x) { }
    }
}
