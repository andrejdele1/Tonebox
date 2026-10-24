package com.example.tonebox;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class Backup {
    static final String[] FILES = {"plays.log", "hours.txt", "listen.log", "edits.txt", "order.txt", "aliases.txt"};

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r");
    }

    static String unesc(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 'n' ? '\n' : n == 't' ? '\t' : n == 'r' ? '\r' : n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static void put(ZipOutputStream z, String name, byte[] data) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(data);
        z.closeEntry();
    }

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toByteArray();
    }

    static byte[] fileBytes(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            return readAll(in);
        } finally {
            in.close();
        }
    }

    static void writeFile(File f, byte[] d) throws IOException {
        FileOutputStream o = new FileOutputStream(f);
        try {
            o.write(d);
        } finally {
            o.close();
        }
    }

    public static void write(Context c, Uri out) throws Exception {
        PlayLog.flush();
        SharedPreferences sp = MusicLibrary.sp;
        OutputStream os = c.getContentResolver().openOutputStream(out);
        ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(os));
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            Object v = e.getValue();
            String type;
            if (v instanceof Boolean) type = "B";
            else if (v instanceof Integer) type = "I";
            else if (v instanceof Long) type = "L";
            else if (v instanceof Float) type = "F";
            else if (v instanceof String) type = "S";
            else continue;
            sb.append(esc(e.getKey())).append('\t').append(type).append('\t').append(esc(String.valueOf(v))).append('\n');
        }
        put(z, "prefs.txt", sb.toString().getBytes("UTF-8"));
        for (String n : FILES) {
            File f = new File(c.getFilesDir(), n);
            if (f.exists()) put(z, "files/" + n, fileBytes(f));
        }
        File[] pics = new File(c.getFilesDir(), "pics").listFiles();
        if (pics != null) {
            for (File f : pics) put(z, "pics/" + f.getName(), fileBytes(f));
        }
        z.close();
    }

    public static void read(Context c, Uri in) throws Exception {
        InputStream is = c.getContentResolver().openInputStream(in);
        ZipInputStream zi = new ZipInputStream(new BufferedInputStream(is));
        byte[] prefs = null;
        Map<String, byte[]> files = new LinkedHashMap<>(), pics = new LinkedHashMap<>();
        ZipEntry e;
        while ((e = zi.getNextEntry()) != null) {
            String name = e.getName();
            byte[] data = readAll(zi);
            if (name.equals("prefs.txt")) {
                prefs = data;
            } else if (name.startsWith("files/") || name.startsWith("pics/")) {
                String n = name.substring(name.indexOf('/') + 1);
                if (n.isEmpty() || n.contains("/") || n.contains("..")) continue;
                if (name.startsWith("files/")) files.put(n, data);
                else pics.put(n, data);
            }
        }
        zi.close();
        if (prefs == null) throw new IOException("Not a Tonebox backup");

        for (String n : FILES) new File(c.getFilesDir(), n).delete();
        File pd = new File(c.getFilesDir(), "pics");
        File[] old = pd.listFiles();
        if (old != null) {
            for (File f : old) f.delete();
        }
        pd.mkdirs();
        for (Map.Entry<String, byte[]> en : files.entrySet()) {
            boolean known = false;
            for (String n : FILES) {
                if (n.equals(en.getKey())) known = true;
            }
            if (known) writeFile(new File(c.getFilesDir(), en.getKey()), en.getValue());
        }
        for (Map.Entry<String, byte[]> en : pics.entrySet()) {
            writeFile(new File(pd, en.getKey()), en.getValue());
        }
        SharedPreferences.Editor ed = MusicLibrary.sp.edit();
        ed.clear();
        for (String line : new String(prefs, "UTF-8").split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length < 3) continue;
            String k = unesc(p[0]);
            String v = unesc(p[2]);
            try {
                switch (p[1]) {
                    case "B": ed.putBoolean(k, Boolean.parseBoolean(v)); break;
                    case "I": ed.putInt(k, Integer.parseInt(v)); break;
                    case "L": ed.putLong(k, Long.parseLong(v)); break;
                    case "F": ed.putFloat(k, Float.parseFloat(v)); break;
                    default: ed.putString(k, v);
                }
            } catch (Exception x) { }
        }
        ed.commit();
    }
}
