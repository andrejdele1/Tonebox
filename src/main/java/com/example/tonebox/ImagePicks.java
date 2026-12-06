package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class ImagePicks {
    // key -> shared picture key, so one picture file can serve many songs
    static final Map<String, String> alias = new HashMap<>();
    static boolean loaded;

    static synchronized void ensure(Context c) {
        if (loaded) return;
        loaded = true;
        alias.clear();
        try {
            BufferedReader r = new BufferedReader(new FileReader(new File(c.getFilesDir(), "aliases.txt")));
            String line;
            while ((line = r.readLine()) != null) {
                int i = line.indexOf('\t');
                if (i > 0) alias.put(line.substring(0, i), line.substring(i + 1));
            }
            r.close();
        } catch (Exception e) { }
    }

    public static synchronized void reset() { loaded = false; }

    static void saveAlias(Context c) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : alias.entrySet()) {
                sb.append(e.getKey()).append('\t').append(e.getValue()).append('\n');
            }
            FileWriter w = new FileWriter(new File(c.getFilesDir(), "aliases.txt"), false);
            w.write(sb.toString());
            w.close();
        } catch (Exception e) { }
    }

    static File own(Context c, String key) {
        return new File(new File(c.getFilesDir(), "pics"), Integer.toHexString(key.hashCode()) + ".jpg");
    }

    static void cleanup(Context c, String target) {
        if (!target.startsWith("shared:")) return;
        if (alias.containsValue(target)) return;
        own(c, target).delete();
    }

    static synchronized void dropAlias(Context c, String key) {
        ensure(c);
        String old = alias.remove(key);
        if (old != null) {
            saveAlias(c);
            cleanup(c, old);
        }
    }

    public static synchronized File file(Context c, String key) {
        ensure(c);
        String t = alias.get(key);
        return own(c, t != null ? t : key);
    }

    public static boolean has(Context c, String key) {
        return file(c, key).exists();
    }

    public static synchronized void link(Context c, String key, String target) {
        ensure(c);
        own(c, key).delete();
        String old = alias.put(key, target);
        saveAlias(c);
        if (old != null && !old.equals(target)) cleanup(c, old);
    }

    public static synchronized void remove(Context c, String key) {
        ensure(c);
        dropAlias(c, key);
        own(c, key).delete();
    }

    // "skinbg:<n>" keys are full-screen backgrounds for the player styles: kept big and not cropped square
    public static boolean save(Context c, Uri u, String key) {
        try {
            dropAlias(c, key);
            boolean bg = key.startsWith("skinbg:");
            int limit = bg ? 1400 : 600;
            InputStream in = c.getContentResolver().openInputStream(u);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            o.inSampleSize = CoverLoader.sample(o.outWidth, o.outHeight, limit);
            o.inJustDecodeBounds = false;
            in = c.getContentResolver().openInputStream(u);
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            in.close();
            if (b == null) return false;
            Bitmap fin;
            if (bg) {
                float sc = Math.min(1f, 1600f / Math.max(b.getWidth(), b.getHeight()));
                if (sc < 1f) {
                    fin = Bitmap.createScaledBitmap(b, Math.max(1, (int) (b.getWidth() * sc)),
                            Math.max(1, (int) (b.getHeight() * sc)), true);
                } else {
                    fin = b;
                }
            } else {
                int m = Math.min(b.getWidth(), b.getHeight());
                Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - m) / 2, (b.getHeight() - m) / 2, m, m);
                int out = Math.min(512, m);
                fin = Bitmap.createScaledBitmap(sq, out, out, true);
            }
            File f = own(c, key);
            f.getParentFile().mkdirs();
            FileOutputStream fo = new FileOutputStream(f);
            fin.compress(Bitmap.CompressFormat.JPEG, bg ? 85 : 88, fo);
            fo.close();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
