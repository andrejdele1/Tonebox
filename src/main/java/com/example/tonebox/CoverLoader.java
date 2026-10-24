package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.File;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CoverLoader {
    static Context app;
    static final Handler main = new Handler(Looper.getMainLooper());
    static final ExecutorService pool = Executors.newFixedThreadPool(2);
    static final Set<String> missing = ConcurrentHashMap.newKeySet();
    static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    public static void init(Context c) { app = c.getApplicationContext(); }

    public static void clear() { cache.evictAll(); missing.clear(); }

    // a custom picture for the song wins, otherwise the album's picture
    public static String albumKey(Track t) {
        if (app != null && ImagePicks.has(app, "song:" + t.id)) return "song:" + t.id;
        return "album:" + t.album;
    }

    public static String songKey(Track t) { return "song:" + t.id; }

    static String key(String ck, Track t, int px) {
        return ck + "|" + (t == null ? 0 : t.id) + "|" + px;
    }

    static String label(String ck, Track t) {
        if (ck != null) {
            if (ck.startsWith("album:") || ck.startsWith("artist:")) return ck.substring(ck.indexOf(':') + 1);
            if (ck.startsWith("pl:")) {
                for (MusicLibrary.Group g : Playlists.list) {
                    if (ck.equals(g.key)) return g.name;
                }
            }
        }
        return t == null ? "?" : t.album;
    }

    static int sample(int w, int h, int px) {
        int s = 1;
        if (w <= 0 || h <= 0) return 1;
        while (w / (s * 2) >= px && h / (s * 2) >= px) s *= 2;
        return s;
    }

    public static Bitmap get(String ck, Track t, int px) {
        String k = key(ck, t, px);
        Bitmap b = cache.get(k);
        if (b != null) return b;
        if (missing.contains(k)) return null;
        File f = ck == null ? null : ImagePicks.file(app, ck);
        if (f != null && f.exists()) b = decodeFile(f.getPath(), px);
        if (b == null && t != null) b = embedded(t, px);
        if (b != null) cache.put(k, b); else missing.add(k);
        return b;
    }

    static Bitmap decodeFile(String path, int px) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            o.inSampleSize = sample(o.outWidth, o.outHeight, px);
            o.inJustDecodeBounds = false;
            return BitmapFactory.decodeFile(path, o);
        } catch (Throwable e) {
            return null;
        }
    }

    static Bitmap embedded(Track t, int px) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(app, t.uri);
            byte[] d = r.getEmbeddedPicture();
            if (d == null) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(d, 0, d.length, o);
            o.inSampleSize = sample(o.outWidth, o.outHeight, px);
            o.inJustDecodeBounds = false;
            return BitmapFactory.decodeByteArray(d, 0, d.length, o);
        } catch (Throwable e) {
            return null;
        } finally {
            try {
                r.release();
            } catch (Exception e) {
            }
        }
    }

    public static void load(final ImageView iv, final String ck, final Track t, final int px) {
        final String k = key(ck, t, px);
        iv.setTag(k);
        Bitmap b = cache.get(k);
        if (b != null) { iv.setImageBitmap(b); return; }
        iv.setImageDrawable(Covers.gen(label(ck, t)));
        pool.execute(new Runnable() {
            public void run() {
                final Bitmap bb = get(ck, t, px);
                main.post(new Runnable() {
                    public void run() {
                        if (bb != null && k.equals(iv.getTag())) iv.setImageBitmap(bb);
                    }
                });
            }
        });
    }

    public static int dominant(Bitmap b) {
        return dominant(b, null);
    }

    public static int dominant(Bitmap b, String seed) {
        if (b == null) return Covers.color(seed);
        Bitmap s = Bitmap.createScaledBitmap(b, 12, 12, true);
        long r = 0, g = 0, bl = 0;
        for (int x = 0; x < 12; x++) {
            for (int y = 0; y < 12; y++) {
                int p = s.getPixel(x, y);
                r += Color.red(p); g += Color.green(p); bl += Color.blue(p);
            }
        }
        float[] hsv = new float[3];
        Color.RGBToHSV((int) (r / 144), (int) (g / 144), (int) (bl / 144), hsv);
        hsv[1] = Math.min(1f, hsv[1] * 1.1f);
        hsv[2] = Math.max(0.25f, Math.min(hsv[2], 0.55f));
        return Color.HSVToColor(hsv);
    }
}
