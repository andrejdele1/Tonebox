package com.example.tonebox;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.util.*;

public class PlayerState {
    public static List<Track> original = new ArrayList<>(), queue = new ArrayList<>();
    public static int index = -1, repeat = 0; // repeat: 0 off, 1 all, 2 one
    public static boolean shuffle = false, playing = false;
    public static String sourceKey;
    public static long sleepAt = 0;
    public static boolean sleepAfterSong = false;
    public static boolean virtOn = false;
    public static int virtStrength = 700;
    public static float speed = 1f;
    public static int trans = 1; // 0 off, 1 gapless, 3 / 6 / 10 = crossfade seconds
    // equalizer: each band is -100..100 (percent of the phone's band range)
    public static boolean eqOn = false, bassOn = false;
    public static int eqPreset = 0; // index of the preset, -1 = custom
    public static int bassStrength = 600; // 0..1000
    public static int[] eqBands = new int[5];
    public static final List<Runnable> listeners = new ArrayList<>();

    public static Track current() {
        return index >= 0 && index < queue.size() ? queue.get(index) : null;
    }

    public static void notifyChanged() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    public static void setQueue(List<Track> list, int start) {
        original = new ArrayList<>(list);
        queue = new ArrayList<>(list);
        index = Math.max(0, Math.min(start, list.size() - 1));
        if (shuffle) shuffleKeepCurrent();
    }

    static void shuffleKeepCurrent() {
        Track cur = current();
        List<Track> l = new ArrayList<>(original);
        if (cur != null) l.remove(cur);
        Collections.shuffle(l);
        if (cur != null) l.add(0, cur);
        queue = l;
        index = cur != null ? 0 : -1;
    }

    public static void start(Context c, List<Track> list, int pos) {
        start(c, list, pos, null);
    }

    public static void start(Context c, List<Track> list, int pos, String source) {
        if (list.isEmpty()) return;
        sourceKey = source;
        setQueue(list, pos);
        cmd(c, PlayerService.A_PLAY);
    }

    public static void startShuffled(Context c, List<Track> list, String source) {
        if (list.isEmpty()) return;
        shuffle = true;
        start(c, list, new Random().nextInt(list.size()), source);
    }

    public static void toggleShuffle() {
        shuffle = !shuffle;
        Track cur = current();
        if (shuffle) shuffleKeepCurrent();
        else {
            queue = new ArrayList<>(original);
            index = cur == null ? -1 : queue.indexOf(cur);
        }
        notifyChanged();
    }

    public static void cycleRepeat() {
        repeat = (repeat + 1) % 3;
        notifyChanged();
    }

    public static boolean next() {
        if (queue.isEmpty()) return false;
        if (index + 1 < queue.size()) { index++; return true; }
        if (repeat == 1) { index = 0; return true; }
        return false;
    }

    public static void prev() {
        if (index > 0) index--;
        else if (repeat == 1 && !queue.isEmpty()) index = queue.size() - 1;
    }

    public static void playNext(Context c, Track t) {
        if (queue.isEmpty()) {
            List<Track> l = new ArrayList<>();
            l.add(t);
            start(c, l, 0);
            return;
        }
        queue.add(index + 1, t);
        original.add(t);
        notifyChanged();
    }

    // puts the song at the very end of the queue
    public static void addToQueue(Context c, Track t) {
        if (queue.isEmpty()) {
            List<Track> l = new ArrayList<>();
            l.add(t);
            start(c, l, 0);
            return;
        }
        queue.add(t);
        original.add(t);
        notifyChanged();
    }

    public static void jumpTo(Context c, int i) {
        if (i < 0 || i >= queue.size()) return;
        index = i;
        cmd(c, PlayerService.A_PLAY);
    }

    public static void removeAt(int i) {
        if (i < 0 || i >= queue.size() || i == index) return;
        Track t = queue.remove(i);
        original.remove(t);
        if (i < index) index--;
        notifyChanged();
    }

    public static int position() {
        return PlayerService.inst == null ? 0 : PlayerService.inst.pos();
    }

    public static void seek(int ms) {
        if (PlayerService.inst != null) PlayerService.inst.seek(ms);
    }

    public static void cmd(Context c, String action) {
        Intent i = new Intent(c, PlayerService.class).setAction(action);
        try {
            if (PlayerService.A_PLAY.equals(action) && PlayerService.inst == null) c.startForegroundService(i);
            else c.startService(i);
        } catch (Exception e) {
            Toast.makeText(c, "Couldn't start the player: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
        }
    }

    // minutes: 0 = off, -1 = end of this song
    public static void setSleep(Context c, int minutes) {
        c.startService(new Intent(c, PlayerService.class).setAction(PlayerService.A_SLEEP).putExtra("min", minutes));
    }

    public static void loadFx(SharedPreferences sp) {
        virtOn = sp.getBoolean("virt_on", false);
        virtStrength = sp.getInt("virt_str", 700);
        speed = sp.getFloat("speed", 1f);
        trans = sp.getInt("trans", 1);
        eqOn = sp.getBoolean("eq_on", false);
        eqPreset = sp.getInt("eq_preset", 0);
        bassOn = sp.getBoolean("bass_on", false);
        bassStrength = sp.getInt("bass_str", 600);
        try {
            String[] p = sp.getString("eq_bands", "0,0,0,0,0").split(",");
            for (int i = 0; i < 5 && i < p.length; i++) {
                eqBands[i] = Math.max(-100, Math.min(100, Integer.parseInt(p[i].trim())));
            }
        } catch (Exception e) { }
    }

    public static void setFx(boolean on, int strength) {
        virtOn = on;
        virtStrength = strength;
        if (MusicLibrary.sp != null) {
            MusicLibrary.sp.edit().putBoolean("virt_on", on).putInt("virt_str", strength).apply();
        }
        if (PlayerService.inst != null) PlayerService.inst.applyFx();
    }

    // saves the equalizer / bass boost settings and applies them right away
    public static void eqChanged() {
        if (MusicLibrary.sp != null) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < eqBands.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(eqBands[i]);
            }
            MusicLibrary.sp.edit()
                    .putBoolean("eq_on", eqOn)
                    .putInt("eq_preset", eqPreset)
                    .putString("eq_bands", sb.toString())
                    .putBoolean("bass_on", bassOn)
                    .putInt("bass_str", bassStrength)
                    .apply();
        }
        if (PlayerService.inst != null) PlayerService.inst.applyEq();
    }

    public static void setSpeed(float s) {
        speed = s;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putFloat("speed", s).apply();
        if (PlayerService.inst != null) PlayerService.inst.applySpeed();
        notifyChanged();
    }

    public static void setTrans(int v) {
        trans = v;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putInt("trans", v).apply();
        if (PlayerService.inst != null) PlayerService.inst.applyTrans();
    }
}
