package com.example.tonebox;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.audiofx.Visualizer;

public class Beat {
    public static int mode = 0; // 0 off, 1 speaker, 2 crowd, 3 artist picture
    public static boolean real = false;
    static volatile float live = 0f;
    static Visualizer viz;

    public static void load(SharedPreferences sp) {
        mode = sp.getInt("bg_mode", 0);
        real = sp.getBoolean("beat_real", false);
    }

    public static void setMode(int m) {
        mode = m;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putInt("bg_mode", m).apply();
    }

    public static void setReal(boolean r) {
        real = r;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putBoolean("beat_real", r).apply();
        if (PlayerService.inst != null) PlayerService.inst.applyBeat();
    }

    // 0..1, how strong the beat is right now
    public static float level(long now, boolean playing) {
        if (!playing) return 0.1f;
        if (real && viz != null) return live;
        float period = 600f;
        float ph = (now % 600L) / period;
        return (float) Math.exp(-4.5 * ph) * 0.9f + 0.1f;
    }

    public static synchronized void detach() {
        if (viz != null) {
            try {
                viz.setEnabled(false);
                viz.release();
            } catch (Throwable e) { }
            viz = null;
        }
        live = 0f;
    }

    public static synchronized void attach(Context c, int session) {
        detach();
        if (!real) return;
        if (c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        try {
            Visualizer v = new Visualizer(session);
            int[] range = Visualizer.getCaptureSizeRange();
            v.setCaptureSize(Math.max(range[0], Math.min(512, range[1])));
            v.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                public void onWaveFormDataCapture(Visualizer vz, byte[] w, int rate) { }

                public void onFftDataCapture(Visualizer vz, byte[] fft, int rate) {
                    onFft(fft, rate);
                }
            }, Visualizer.getMaxCaptureRate() / 2, false, true);
            v.setEnabled(true);
            viz = v;
        } catch (Throwable e) {
            viz = null;
        }
    }

    // measures the low frequencies (about 20 to 160 Hz) in the sound
    static void onFft(byte[] fft, int rateMilliHz) {
        int n = fft.length;
        float binHz = rateMilliHz / 1000f / n;
        int kmax = Math.max(2, Math.min(n / 2 - 1, (int) (160f / Math.max(1f, binHz))));
        float sum = 0;
        for (int k = 1; k <= kmax; k++) {
            float re = fft[2 * k];
            float im = fft[2 * k + 1];
            sum += (float) Math.sqrt(re * re + im * im);
        }
        float v = Math.min(1f, (sum / kmax) / 45f);
        live = Math.max(v, live * 0.82f);
    }
}
