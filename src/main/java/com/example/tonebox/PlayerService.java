package com.example.tonebox;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.media.*;
import android.media.audiofx.Virtualizer;
import android.media.session.*;
import android.os.*;
import android.widget.Toast;

public class PlayerService extends Service {
    public static final String A_PLAY = "tb.play", A_TOGGLE = "tb.toggle", A_NEXT = "tb.next",
            A_PREV = "tb.prev", A_SLEEP = "tb.sleep";
    static final String CH = "tonebox";
    static final int NID = 7;
    public static PlayerService inst;

    MediaPlayer mp;
    boolean prepared, resumeOnGain;
    int errors;
    MediaSession session;
    AudioManager am;
    AudioFocusRequest focus;
    NotificationManager nm;
    Bitmap art;
    Virtualizer virt;
    float vol = 1f;
    Runnable fadeTask;
    final Handler handler = new Handler(Looper.getMainLooper());
    final Runnable sleepRun = () -> { PlayerState.sleepAt = 0; pause(6000); };
    final Runnable ticker = new Runnable() {
        public void run() {
            PlayLog.tick(PlayerState.playing);
            handler.postDelayed(this, 1000);
        }
    };

    final AudioAttributes attrs = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();

    final BroadcastReceiver noisy = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { if (PlayerState.playing) pause(0); }
    };

    final AudioManager.OnAudioFocusChangeListener focusListener = ch -> {
        if (ch == AudioManager.AUDIOFOCUS_LOSS) {
            resumeOnGain = false;
            pause();
        } else if (ch == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            resumeOnGain = PlayerState.playing;
            pause();
        } else if (ch == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            cancelFade();
            vol = 0.3f;
            if (mp != null) mp.setVolume(0.3f, 0.3f);
        } else if (ch == AudioManager.AUDIOFOCUS_GAIN) {
            cancelFade();
            vol = 1f;
            if (mp != null) mp.setVolume(1f, 1f);
            if (resumeOnGain) { resumeOnGain = false; resume(); }
        }
    };

    void toast(String s) {
        try {
            Toast.makeText(this, s, Toast.LENGTH_LONG).show();
        } catch (Exception e) { }
    }

    public void onCreate() {
        super.onCreate();
        inst = this;
        CoverLoader.init(this);
        PlayLog.init(this);
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH, "Playback", NotificationManager.IMPORTANCE_LOW));
        session = new MediaSession(this, "Tonebox");
        session.setCallback(new MediaSession.Callback() {
            public void onPlay() { resume(); }
            public void onPause() { pause(); }
            public void onStop() { pause(); }
            public void onSkipToNext() { skip(true); }
            public void onSkipToPrevious() { skip(false); }
            public void onSeekTo(long p) { seek((int) p); }
        });
        session.setActive(true);
        registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        handler.postDelayed(ticker, 1000);
    }

    public int onStartCommand(Intent i, int flags, int id) {
        String a = i == null ? null : i.getAction();
        try {
            if (A_PLAY.equals(a) || PlayerState.playing) startForeground(NID, buildNotif());
        } catch (Exception e) { }
        if (PlayerState.current() == null) { stopSelf(); return START_NOT_STICKY; }
        try {
            if (A_PLAY.equals(a)) playCurrent();
            else if (A_TOGGLE.equals(a)) { if (PlayerState.playing) pause(); else resume(); }
            else if (A_NEXT.equals(a)) skip(true);
            else if (A_PREV.equals(a)) skip(false);
            else if (A_SLEEP.equals(a)) setSleep(i.getIntExtra("min", 0));
        } catch (Exception e) {
            PlayerState.playing = false;
            toast("Playback error: " + e.getClass().getSimpleName());
            afterChange();
        }
        return START_NOT_STICKY;
    }

    public IBinder onBind(Intent i) { return null; }

    public void onDestroy() {
        inst = null;
        handler.removeCallbacks(sleepRun);
        handler.removeCallbacks(ticker);
        PlayLog.flush();
        PlayerState.sleepAt = 0;
        PlayerState.sleepAfterSong = false;
        release();
        PlayerState.playing = false;
        TbWidget.update(this, null);
        try { unregisterReceiver(noisy); } catch (Exception e) { }
        if (focus != null) am.abandonAudioFocusRequest(focus);
        session.release();
        super.onDestroy();
    }

    void release() {
        cancelFade();
        Beat.detach();
        if (virt != null) { try { virt.release(); } catch (Exception e) { } virt = null; }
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
                return;
            }
            if (virt == null) virt = new Virtualizer(0, mp.getAudioSessionId());
            virt.setStrength((short) PlayerState.virtStrength);
            virt.setEnabled(true);
        } catch (Throwable e) {
            virt = null;
        }
    }

    // links the animated background to the music (only when "Follow the bass" is on)
    public void applyBeat() {
        try {
            Beat.detach();
            if (mp != null && prepared && Beat.real) Beat.attach(this, mp.getAudioSessionId());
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

    void setSleep(int min) {
        handler.removeCallbacks(sleepRun);
        PlayerState.sleepAt = 0;
        PlayerState.sleepAfterSong = false;
        if (min > 0) {
            PlayerState.sleepAt = SystemClock.elapsedRealtime() + min * 60000L;
            handler.postDelayed(sleepRun, min * 60000L);
        } else if (min < 0) {
            PlayerState.sleepAfterSong = true;
        }
        PlayerState.notifyChanged();
    }

    boolean getFocus() {
        if (focus == null) {
            focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs).setOnAudioFocusChangeListener(focusListener).build();
        }
        return am.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    void playCurrent() {
        try {
            play0();
        } catch (Exception e) {
            PlayerState.playing = false;
            toast("Couldn't play: " + e.getClass().getSimpleName());
            afterChange();
        }
    }

    void play0() {
        final Track t = PlayerState.current();
        if (t == null) { stopSelf(); return; }
        release();
        vol = 1f;
        art = null;
        mp = new MediaPlayer();
        mp.setAudioAttributes(attrs);
        mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        applyFx();
        try {
            mp.setDataSource(this, t.uri);
        } catch (Exception e) {
            onBad();
            return;
        }
        mp.setOnPreparedListener(m -> {
            prepared = true;
            errors = 0;
            if (getFocus()) {
                vol = 0f;
                m.setVolume(0f, 0f);
                m.start();
                PlayerState.playing = true;
                applySpeed();
                applyBeat();
                fade(1f, 250, null);
            } else {
                PlayerState.playing = false;
                toast("Another app is using the audio");
            }
            afterChange();
        });
        mp.setOnCompletionListener(m -> onDone());
        mp.setOnErrorListener((m, what, extra) -> { onBad(); return true; });
        PlayerState.playing = false;
        mp.prepareAsync();
        MusicLibrary.played(t);
        PlayLog.start(t);
        afterChange();
        CoverLoader.pool.execute(() -> {
            final Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 512);
            CoverLoader.main.post(() -> {
                if (PlayerState.current() == t && inst == this) { art = b; afterChange(); }
            });
        });
    }

    void onBad() {
        Track t = PlayerState.current();
        toast("Couldn't play " + (t == null ? "this song" : "\"" + t.title + "\""));
        errors++;
        if (errors < 5 && PlayerState.next()) playCurrent();
        else { PlayerState.playing = false; afterChange(); }
    }

    void onDone() {
        if (PlayerState.sleepAfterSong) {
            PlayerState.sleepAfterSong = false;
            PlayerState.playing = false;
            afterChange();
            return;
        }
        if (PlayerState.repeat == 2 && mp != null) { mp.seekTo(0); mp.start(); return; }
        if (PlayerState.next()) playCurrent();
        else { PlayerState.playing = false; afterChange(); }
    }

    void resume() {
        if (mp == null || !prepared) {
            if (PlayerState.current() != null) playCurrent();
            return;
        }
        if (!getFocus()) return;
        cancelFade();
        boolean audible = false;
        try {
            audible = mp.isPlaying();
        } catch (Exception e) { }
        if (!audible) {
            vol = 0f;
            mp.setVolume(0f, 0f);
        }
        mp.start();
        PlayerState.playing = true;
        applySpeed();
        fade(1f, 250, null);
        afterChange();
    }

    void pause() { pause(220); }

    void pause(final int ms) {
        final MediaPlayer m = mp;
        if (m != null && prepared && PlayerState.playing) {
            PlayerState.playing = false;
            afterChange();
            fade(0f, ms, () -> {
                try {
                    if (mp == m && prepared) m.pause();
                } catch (Exception e) { }
                vol = 1f;
                try {
                    if (mp == m) m.setVolume(1f, 1f);
                } catch (Exception e) { }
            });
            return;
        }
        PlayerState.playing = false;
        afterChange();
    }

    void skip(boolean fwd) {
        if (fwd) {
            if (PlayerState.next()) playCurrent();
        } else {
            if (pos() > 3000) { seek(0); return; }
            PlayerState.prev();
            playCurrent();
        }
    }

    public int pos() {
        try { return mp != null && prepared ? mp.getCurrentPosition() : 0; } catch (Exception e) { return 0; }
    }

    public void seek(int ms) {
        if (mp != null && prepared) {
            mp.seekTo(ms, MediaPlayer.SEEK_CLOSEST);
            updateSession();
        }
    }

    void afterChange() {
        updateSession();
        updateNotif();
        TbWidget.update(this, art);
        if (!PlayerState.playing) PlayLog.flush();
        PlayerState.notifyChanged();
    }

    void updateSession() {
        Track t = PlayerState.current();
        if (t != null) {
            MediaMetadata.Builder mb = new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, t.title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, t.artistRaw)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, t.album)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, t.durationMs);
            if (art != null) mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
            session.setMetadata(mb.build());
        }
        int st = PlayerState.playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO;
        session.setPlaybackState(new PlaybackState.Builder().setActions(actions).setState(st, pos(), 1f).build());
    }

    void updateNotif() {
        Notification n = buildNotif();
        if (PlayerState.playing) startForeground(NID, n);
        else { stopForeground(false); nm.notify(NID, n); }
    }

    Notification buildNotif() {
        Track t = PlayerState.current();
        Notification.Builder b = new Notification.Builder(this, CH)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(t == null ? "Tonebox" : t.title)
                .setContentText(t == null ? "" : t.artistRaw)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (art != null) b.setLargeIcon(art);
        b.addAction(act(android.R.drawable.ic_media_previous, "Previous", A_PREV));
        b.addAction(act(PlayerState.playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play, "Play/Pause", A_TOGGLE));
        b.addAction(act(android.R.drawable.ic_media_next, "Next", A_NEXT));
        b.setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0, 1, 2));
        return b.build();
    }

    Notification.Action act(int ic, String label, String a) {
        Intent i = new Intent(this, PlayerService.class).setAction(a);
        PendingIntent pi = PendingIntent.getService(this, a.hashCode(), i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(Icon.createWithResource(this, ic), label, pi).build();
    }
    }
