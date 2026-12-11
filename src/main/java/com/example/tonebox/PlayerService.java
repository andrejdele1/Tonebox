package com.example.tonebox;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.view.KeyEvent;

public class PlayerService extends PlayerBase {
    public static final String A_PLAY = "tb.play", A_TOGGLE = "tb.toggle", A_NEXT = "tb.next",
            A_PREV = "tb.prev", A_SLEEP = "tb.sleep";
    static final String CH = "tonebox";
    static final int NID = 7;
    public static PlayerService inst;

    final Runnable sleepRun = () -> { PlayerState.sleepAt = 0; pause(6000); };
    final Runnable ticker = new Runnable() {
        public void run() {
            PlayLog.tick(PlayerState.playing);
            handler.postDelayed(this, 1000);
        }
    };
    final Runnable nextListener = () -> prepareNext();
    final Runnable watch = new Runnable() {
        public void run() {
            try {
                checkCross();
            } catch (Exception e) { }
            handler.postDelayed(this, 250);
        }
    };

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

    public void onCreate() {
        super.onCreate();
        inst = this;
        CoverLoader.init(this);
        PlayLog.init(this);
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH, "Playback", NotificationManager.IMPORTANCE_LOW));
        try {
            session = am.generateAudioSessionId();
        } catch (Exception e) {
            session = 0;
        }
        mediaSession = new MediaSession(this, "Tonebox");
        mediaSession.setCallback(new MediaSession.Callback() {
            // optional: ignore hardware "next / previous" keys (some phones turn a long
            // press on the volume buttons into a track skip)
            public boolean onMediaButtonEvent(Intent e) {
                try {
                    if (MusicLibrary.sp != null && MusicLibrary.sp.getBoolean("ignore_skip_keys", false)) {
                        KeyEvent k = e.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                        if (k != null) {
                            int code = k.getKeyCode();
                            if (code == KeyEvent.KEYCODE_MEDIA_NEXT
                                    || code == KeyEvent.KEYCODE_MEDIA_PREVIOUS
                                    || code == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
                                    || code == KeyEvent.KEYCODE_MEDIA_REWIND
                                    || code == KeyEvent.KEYCODE_MEDIA_SKIP_FORWARD
                                    || code == KeyEvent.KEYCODE_MEDIA_SKIP_BACKWARD) {
                                return true;
                            }
                        }
                    }
                } catch (Exception x) { }
                return super.onMediaButtonEvent(e);
            }
            public void onPlay() { resume(); }
            public void onPause() { pause(); }
            public void onStop() { pause(); }
            public void onSkipToNext() { skip(true); }
            public void onSkipToPrevious() { skip(false); }
            public void onSeekTo(long p) { seek((int) p); }
        });
        mediaSession.setActive(true);
        registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        PlayerState.listeners.add(nextListener);
        handler.postDelayed(ticker, 1000);
        handler.postDelayed(watch, 250);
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
        PlayerState.listeners.remove(nextListener);
        handler.removeCallbacks(sleepRun);
        handler.removeCallbacks(ticker);
        handler.removeCallbacks(watch);
        PlayLog.flush();
        PlayerState.sleepAt = 0;
        PlayerState.sleepAfterSong = false;
        release();
        PlayerState.playing = false;
        TbWidget.update(this, null);
        try { unregisterReceiver(noisy); } catch (Exception e) { }
        if (focus != null) am.abandonAudioFocusRequest(focus);
        mediaSession.release();
        super.onDestroy();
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

    void loadArt(final Track t) {
        CoverLoader.pool.execute(() -> {
            final Bitmap b = CoverLoader.get(CoverLoader.albumKey(t), t, 512);
            CoverLoader.main.post(() -> {
                if (PlayerState.current() == t && inst == this) { art = b; afterChange(); }
            });
        });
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
        try {
            mp = newPlayer(t);
            mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        } catch (Exception e) {
            onBad();
            return;
        }
        applyFx();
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
        loadArt(t);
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
        finishCross(false);
        if (linked && nextMp != null && nextReady && nextTrack != null && nextTrack == upcoming()) {
            promote();
            return;
        }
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
        finishCross(false);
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
            mediaSession.setMetadata(mb.build());
        }
        int st = PlayerState.playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO;
        mediaSession.setPlaybackState(new PlaybackState.Builder().setActions(actions).setState(st, pos(), 1f).build());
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
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(PlayerState.playing);
        if (art != null) b.setLargeIcon(art);
        b.addAction(noteAction(android.R.drawable.ic_media_previous, "Previous", A_PREV, 1));
        b.addAction(noteAction(PlayerState.playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                PlayerState.playing ? "Pause" : "Play", A_TOGGLE, 2));
        b.addAction(noteAction(android.R.drawable.ic_media_next, "Next", A_NEXT, 3));
        b.setStyle(new Notification.MediaStyle()
                .setMediaSession(mediaSession.getSessionToken())
                .setShowActionsInCompactView(0, 1, 2));
        return b.build();
    }

    Notification.Action noteAction(int icon, String label, String act, int code) {
        PendingIntent pi = PendingIntent.getService(this, code,
                new Intent(this, PlayerService.class).setAction(act),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(Icon.createWithResource(this, icon), label, pi).build();
    }
}
