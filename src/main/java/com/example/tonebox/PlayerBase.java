package com.example.tonebox;

import android.app.*;
import android.graphics.Bitmap;
import android.media.*;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.Virtualizer;
import android.media.session.*;
import android.os.*;
import android.widget.Toast;

public abstract class PlayerBase extends Service {
    MediaPlayer mp, nextMp, outgoing;
    int session = 0;
    boolean prepared, resumeOnGain;
    boolean nextReady, linked, crossing;
    Track nextTrack;
    int errors;
    MediaSession mediaSession;
    AudioManager am;
    AudioFocusRequest focus;
    NotificationManager nm;
    Bitmap art;
    Virtualizer virt;
    Equalizer eq;
    BassBoost bass;
    float vol = 1f;
    Runnable fadeTask, xTask;
    final Handler handler = new Handler(Looper.getMainLooper());

    final AudioAttributes attrs = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();

    abstract void afterChange();
    abstract void onDone();
    abstract void onBad();
    abstract void loadArt(Track t);

    void toast(String s) {
        try {
            Toast.makeText(this, s, Toast.LENGTH_LONG).show();
        } catch (Exception e) { }
    }

    // a new player that shares one audio session, so effects keep working across songs
    MediaPlayer newPlayer(Track t) throws Exception {
        MediaPlayer m = new MediaPlayer();
        m.setAudioAttributes(attrs);
        try {
            if (session > 0) m.setAudioSessionId(session);
        } catch (Exception e) { }
        m.setDataSource(this, t.uri);
        return m;
    }

    void release() {
        cancelFade();
        finishCross(false);
        dropNext();
        Beat.detach();
        if (virt != null) { try { virt.release(); } catch (Exception e) { } virt = null; }
        if (eq != null) { try { eq.release(); } catch (Exception e) { } eq = null; }
        if (bass != null) { try { bass.release(); } catch (Exception e) { } bass = null; }
        if (mp != null) { try { mp.release(); } catch (Exception e) { } mp = null; }
        prepared = false;
    }

    void cancelFade() {
        if (fadeTask != null) {
            handler.removeCallbacks(fadeTask);
            fadeTask = null;
        }
    }

    // smooth volume change; ms = 0 does it instantly
    void fade(final float to, final int ms, final Runnable end) {
        cancelFade();
        final float from = vol;
        final long t0 = SystemClock.uptimeMillis();
        fadeTask = new Runnable() {
            public void run() {
                float f = ms <= 0 ? 1f : Math.min(1f, (SystemClock.uptimeMillis() - t0) / (float) ms);
                vol = from + (to - from) * f;
                try {
                    if (mp != null) mp.setVolume(vol, vol);
                } catch (Exception e) { }
                if (f < 1f) {
                    handler.postDelayed(this, 30);
                } else {
                    fadeTask = null;
                    if (end != null) end.run();
                }
            }
        };
        fadeTask.run();
    }

    public void applyFx() {
        try {
            if (!PlayerState.virtOn || mp == null) {
                if (virt != null) { virt.release(); virt = null; }
            } else {
                if (virt == null) virt = new Virtualizer(0, mp.getAudioSessionId());
                virt.setStrength((short) PlayerState.virtStrength);
                virt.setEnabled(true);
            }
        } catch (Throwable e) {
            virt = null;
        }
        applyEq();
    }

    // equalizer + bass boost, on the shared audio session
    public void applyEq() {
        try {
            if (!PlayerState.eqOn || mp == null) {
                if (eq != null) { eq.release(); eq = null; }
            } else {
                if (eq == null) eq = new Equalizer(0, mp.getAudioSessionId());
                short n = eq.getNumberOfBands();
                short[] range = eq.getBandLevelRange();
                int[] b = PlayerState.eqBands;
                for (short i = 0; i < n; i++) {
                    int src = n <= 1 ? 0 : Math.round(i * (b.length - 1) / (float) (n - 1));
                    int v = b[src];
                    int level = v >= 0 ? v * range[1] / 100 : -v * range[0] / 100;
                    eq.setBandLevel(i, (short) level);
                }
                eq.setEnabled(true);
            }
        } catch (Throwable e) {
            try { if (eq != null) eq.release(); } catch (Throwable x) { }
            eq = null;
        }
        try {
            if (!PlayerState.bassOn || mp == null) {
                if (bass != null) { bass.release(); bass = null; }
            } else {
                if (bass == null) bass = new BassBoost(0, mp.getAudioSessionId());
                if (bass.getStrengthSupported()) bass.setStrength((short) PlayerState.bassStrength);
                bass.setEnabled(true);
            }
        } catch (Throwable e) {
            try { if (bass != null) bass.release(); } catch (Throwable x) { }
            bass = null;
        }
    }

    // links the animated background to the music (only when "Follow the bass" is on)
    public void applyBeat() {
        try {
            if (!Beat.real) {
                Beat.detach();
                return;
            }
            if (Beat.viz != null) return;
            if (mp != null && prepared) Beat.attach(this, mp.getAudioSessionId());
        } catch (Throwable e) { }
    }

    public void applySpeed() {
        try {
            if (mp != null && prepared && PlayerState.playing) {
                PlaybackParams pp = mp.getPlaybackParams();
                pp.setSpeed(PlayerState.speed);
                mp.setPlaybackParams(pp);
            }
        } catch (Exception e) { }
    }

    // ---- the song that comes after this one ----

    Track upcoming() {
        if (PlayerState.repeat == 2 || PlayerState.sleepAfterSong) return null;
        int i = PlayerState.index + 1;
        if (i < PlayerState.queue.size()) return PlayerState.queue.get(i);
        if (PlayerState.repeat == 1 && !PlayerState.queue.isEmpty()) return PlayerState.queue.get(0);
        return null;
    }

    public void applyTrans() {
        if (crossing) return;
        dropNext();
        prepareNext();
    }

    void dropNext() {
        linked = false;
        try {
            if (mp != null) mp.setNextMediaPlayer(null);
        } catch (Exception e) { }
        if (nextMp != null) {
            MediaPlayer n = nextMp;
            nextMp = null;
            try {
                n.setOnPreparedListener(null);
                n.setOnErrorListener(null);
                n.release();
            } catch (Exception e) { }
        }
        nextTrack = null;
        nextReady = false;
    }

    // gets the upcoming song ready in the background
    void prepareNext() {
        if (mp == null || !prepared || crossing) return;
        Track want = PlayerState.trans == 0 ? null : upcoming();
        if (want == null) {
            if (nextMp != null) dropNext();
            return;
        }
        if (nextTrack == want && nextMp != null) return;
        dropNext();
        try {
            final MediaPlayer n = newPlayer(want);
            n.setOnPreparedListener(m -> {
                if (nextMp == m) {
                    nextReady = true;
                    link();
                }
            });
            n.setOnErrorListener((m, w, x) -> {
                if (nextMp == m) dropNext();
                return true;
            });
            nextMp = n;
            nextTrack = want;
            nextReady = false;
            n.prepareAsync();
        } catch (Exception e) {
            dropNext();
        }
    }

    // gapless: the system starts the next player the moment this one ends
    void link() {
        linked = false;
        if (PlayerState.trans != 1 || mp == null || !prepared || nextMp == null || !nextReady) return;
        try {
            mp.setNextMediaPlayer(nextMp);
            linked = true;
        } catch (Exception e) { }
    }

    // crossfade: starts the next song early and blends the two
    void checkCross() {
        if (PlayerState.trans < 3 || !PlayerState.playing || mp == null || !prepared || crossing) return;
        if (nextMp == null || !nextReady) return;
        Track t = PlayerState.current();
        if (t == null) return;
        int dur = mp.getDuration();
        if (dur <= 0) dur = (int) t.durationMs;
        int ms = Math.min(PlayerState.trans * 1000, dur / 3);
        if (ms < 500) return;
        if (dur - mp.getCurrentPosition() <= ms) startCross(ms);
    }

    void startCross(final int ms) {
        Track want = nextTrack;
        if (nextMp == null || !nextReady || want == null || want != upcoming()) return;
        final MediaPlayer old = mp;
        final MediaPlayer neu = nextMp;
        try {
            neu.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            neu.setVolume(0f, 0f);
            neu.start();
        } catch (Exception e) {
            dropNext();
            return;
        }
        nextMp = null;
        nextReady = false;
        nextTrack = null;
        linked = false;
        if (!PlayerState.next()) {
            try { neu.release(); } catch (Exception e) { }
            return;
        }
        try {
            old.setOnCompletionListener(null);
            old.setOnErrorListener(null);
        } catch (Exception e) { }
        outgoing = old;
        crossing = true;
        mp = neu;
        prepared = true;
        vol = 0f;
        neu.setOnCompletionListener(m -> onDone());
        neu.setOnErrorListener((m, w, x) -> { onBad(); return true; });
        onTrackStarted();
        final long t0 = SystemClock.uptimeMillis();
        xTask = new Runnable() {
            public void run() {
                float f = Math.min(1f, (SystemClock.uptimeMillis() - t0) / (float) ms);
                vol = f;
                try { old.setVolume(1f - f, 1f - f); } catch (Exception e) { }
                try { neu.setVolume(f, f); } catch (Exception e) { }
                if (f < 1f) {
                    handler.postDelayed(this, 30);
                } else {
                    xTask = null;
                    finishCross(true);
                }
            }
        };
        xTask.run();
    }

    void finishCross(boolean prep) {
        if (xTask != null) {
            handler.removeCallbacks(xTask);
            xTask = null;
        }
        if (outgoing != null) {
            try {
                outgoing.setOnCompletionListener(null);
                outgoing.release();
            } catch (Exception e) { }
            outgoing = null;
        }
        if (crossing) {
            crossing = false;
            vol = 1f;
            try {
                if (mp != null) mp.setVolume(1f, 1f);
            } catch (Exception e) { }
            if (prep) prepareNext();
        }
    }

    // the next song is already playing (started by the system): take it over
    void promote() {
        final MediaPlayer old = mp;
        final MediaPlayer neu = nextMp;
        nextMp = null;
        nextReady = false;
        nextTrack = null;
        linked = false;
        try {
            old.setOnCompletionListener(null);
            old.setOnErrorListener(null);
        } catch (Exception e) { }
        mp = neu;
        prepared = true;
        vol = 1f;
        try {
            neu.setOnCompletionListener(m -> onDone());
            neu.setOnErrorListener((m, w, x) -> { onBad(); return true; });
            neu.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            neu.setVolume(1f, 1f);
            if (!neu.isPlaying()) neu.start();
        } catch (Exception e) { }
        handler.postDelayed(() -> {
            try { old.release(); } catch (Exception e) { }
        }, 300);
        PlayerState.next();
        onTrackStarted();
    }

    // shared by gapless and crossfade, once the new song is playing
    void onTrackStarted() {
        Track t = PlayerState.current();
        if (t == null) return;
        art = null;
        applyFx();
        applyBeat();
        applySpeed();
        MusicLibrary.played(t);
        PlayLog.start(t);
        afterChange();
        loadArt(t);
    }
}
