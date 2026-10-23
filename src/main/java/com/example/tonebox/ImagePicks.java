package com.example.tonebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ImagePicks {
    public static File file(Context c, String key) {
        return new File(new File(c.getFilesDir(), "pics"), Integer.toHexString(key.hashCode()) + ".jpg");
    }

    public static boolean has(Context c, String key) {
        return file(c, key).exists();
    }

    public static void remove(Context c, String key) {
        file(c, key).delete();
    }

    public static boolean save(Context c, Uri u, String key) {
        try {
            InputStream in = c.getContentResolver().openInputStream(u);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            o.inSampleSize = CoverLoader.sample(o.outWidth, o.outHeight, 600);
            o.inJustDecodeBounds = false;
            in = c.getContentResolver().openInputStream(u);
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            in.close();
            if (b == null) return false;
            int m = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - m) / 2, (b.getHeight() - m) / 2, m, m);
            int out = Math.min(512, m);
            Bitmap fin = Bitmap.createScaledBitmap(sq, out, out, true);
            File f = file(c, key);
            f.getParentFile().mkdirs();
            FileOutputStream fo = new FileOutputStream(f);
            fin.compress(Bitmap.CompressFormat.JPEG, 88, fo);
            fo.close();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
