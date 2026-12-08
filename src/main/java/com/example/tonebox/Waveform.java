package com.example.tonebox;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// scans a song once, keeps its loudness shape (160 values, 0..255) and saves it for next time
public class Waveform {
    public interface Cb { void got(byte[] w); }

    static final int BARS = 160;
    static final ExecutorService pool = Executors.newSingleThreadExecutor();
    static final Handler main = new Handler(Looper.getMainLooper());
    static final Map<Long, byte[]> mem = new LinkedHashMap<Long, byte[]>(16, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<Long, byte[]> e) { return size() > 12; }
    };

    static File file(Context c, Track t) {
        File d = new File(c.getFilesDir(), "wave");
        if (!d.exists()) d.mkdirs();
        return new File(d, t.id + ".w");
    }

    static byte[] cached(Context c, Track t) {
        synchronized (mem) {
            byte[] m = mem.get(t.id);
            if (m != null) return m;
        }
        File f = file(c, t);
        if (f.exists() && f.length() == BARS) {
            try (FileInputStream in = new FileInputStream(f)) {
                byte[] b = new byte[BARS];
                int off = 0;
                while (off < BARS) {
                    int n = in.read(b, off, BARS - off);
                    if (n < 0) break;
                    off += n;
                }
                if (off == BARS) {
                    synchronized (mem) { mem.put(t.id, b); }
                    return b;
                }
            } catch (Exception e) { }
        }
        return null;
    }

    public static void load(Context c, final Track t, final Cb cb) {
        final Context app = c.getApplicationContext();
        byte[] w = cached(app, t);
        if (w != null) {
            cb.got(w);
            return;
        }
        pool.execute(() -> {
            byte[] r = null;
            try {
                r = decode(app, t);
            } catch (Throwable e) { }
            if (r != null) {
                synchronized (mem) { mem.put(t.id, r); }
                try (FileOutputStream out = new FileOutputStream(file(app, t))) {
                    out.write(r);
                } catch (Exception e) { }
            }
            final byte[] res = r;
            main.post(() -> cb.got(res));
        });
    }

    static byte[] decode(Context c, Track t) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        try {
            ex.setDataSource(c, t.uri, null);
            int tr = -1;
            MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    tr = i;
                    fmt = f;
                    break;
                }
            }
            if (tr < 0 || fmt == null) return null;
            ex.selectTrack(tr);
            long durUs = fmt.containsKey(MediaFormat.KEY_DURATION) ? fmt.getLong(MediaFormat.KEY_DURATION) : 0;
            if (durUs <= 0) durUs = Math.max(1L, t.durationMs) * 1000L;
            codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
            codec.configure(fmt, null, null, 0);
            codec.start();

            double[] sum = new double[BARS];
            long[] cnt = new long[BARS];
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inDone = false, outDone = false;
            int guard = 0;
            while (!outDone && guard++ < 400000) {
                if (!inDone) {
                    int ii = codec.dequeueInputBuffer(5000);
                    if (ii >= 0) {
                        ByteBuffer ib = codec.getInputBuffer(ii);
                        int n = ib == null ? -1 : ex.readSampleData(ib, 0);
                        if (n < 0) {
                            codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inDone = true;
                        } else {
                            codec.queueInputBuffer(ii, 0, n, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                    }
                }
                int oi = codec.dequeueOutputBuffer(info, 5000);
                if (oi >= 0) {
                    ByteBuffer ob = codec.getOutputBuffer(oi);
                    if (ob != null && info.size > 0) {
                        ob.position(info.offset);
                        ob.limit(info.offset + info.size);
                        ShortBuffer sb = ob.order(ByteOrder.nativeOrder()).asShortBuffer();
                        int bucket = (int) Math.max(0, Math.min(BARS - 1, info.presentationTimeUs * BARS / durUs));
                        int n = sb.remaining();
                        double s = 0;
                        long k = 0;
                        for (int i = 0; i < n; i += 3) {
                            float v = sb.get(i) / 32768f;
                            s += v * v;
                            k++;
                        }
                        sum[bucket] += s;
                        cnt[bucket] += k;
                    }
                    codec.releaseOutputBuffer(oi, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true;
                }
            }

            float[] rms = new float[BARS];
            float mx = 0f;
            for (int i = 0; i < BARS; i++) {
                rms[i] = cnt[i] > 0 ? (float) Math.sqrt(sum[i] / cnt[i]) : 0f;
                if (rms[i] > mx) mx = rms[i];
            }
            if (mx <= 0.0001f) return null;
            for (int i = 1; i < BARS; i++) {
                if (rms[i] <= 0f) rms[i] = rms[i - 1];
            }
            byte[] out = new byte[BARS];
            for (int i = 0; i < BARS; i++) {
                float v = (float) Math.pow(rms[i] / mx, 0.8);
                out[i] = (byte) Math.round(Math.max(0.08f, Math.min(1f, v)) * 255f);
            }
            return out;
        } finally {
            try { if (codec != null) { codec.stop(); codec.release(); } } catch (Exception e) { }
            try { ex.release(); } catch (Exception e) { }
        }
    }
}
