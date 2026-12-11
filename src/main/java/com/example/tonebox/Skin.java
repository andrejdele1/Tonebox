package com.example.tonebox;

import java.util.ArrayList;

public class Skin {
    public static final int DOWN = 0, NPL = 1, INFO = 2, QUEUE = 3, COVER = 4, TITLE = 5, ARTIST = 6,
            HEART = 7, SEEK = 8, CUR = 9, TOT = 10, SHUF = 11, PREV = 12, PLAY = 13, NEXT = 14,
            REP = 15, B15 = 16, SLEEP = 17, SOUND = 18, F15 = 19, N = 20;
    public static final String[] NAMES = {"Classic", "Boombox", "DJ deck", "Stage", "Graffiti wall"};
    static final float[][][] T = new float[5][][];
    static int cur;
    static boolean reduce, loaded;

    static void put(float[][] t, int id, float x, float y, float w, float h) {
        t[id] = new float[]{x, y, w, h};
    }

    static {
        for (int s = 1; s <= 4; s++) {
            float[][] t = new float[N][];
            T[s] = t;
            put(t, DOWN, .03f, .02f, .12f, .055f);
            put(t, NPL, .17f, .03f, .38f, .04f);
            put(t, INFO, .73f, .02f, .12f, .055f);
            put(t, QUEUE, .86f, .02f, .12f, .055f);
        }
        float[][] t = T[1]; // boombox
        put(t, COVER, .23f, .145f, .54f, .25f);
        put(t, SEEK, .09f, .425f, .82f, .04f);
        put(t, CUR, .10f, .465f, .20f, .03f);
        put(t, TOT, .70f, .465f, .20f, .03f);
        put(t, TITLE, .17f, .50f, .66f, .04f);
        put(t, ARTIST, .17f, .54f, .66f, .03f);
        put(t, HEART, .84f, .50f, .11f, .06f);
        put(t, SHUF, .18f, .635f, .14f, .06f);
        put(t, REP, .68f, .635f, .14f, .06f);
        put(t, SOUND, .43f, .60f, .14f, .055f);
        put(t, SLEEP, .43f, .67f, .14f, .08f);
        put(t, B15, .10f, .80f, .14f, .085f);
        put(t, PREV, .25f, .80f, .14f, .085f);
        put(t, PLAY, .40f, .795f, .20f, .095f);
        put(t, NEXT, .61f, .80f, .14f, .085f);
        put(t, F15, .76f, .80f, .14f, .085f);

        t = T[2]; // dj deck
        put(t, COVER, .32f, .187f, .36f, .166f);
        put(t, TITLE, .17f, .478f, .66f, .036f);
        put(t, ARTIST, .17f, .514f, .66f, .03f);
        put(t, HEART, .84f, .478f, .11f, .06f);
        put(t, SEEK, .08f, .56f, .84f, .045f);
        put(t, CUR, .08f, .605f, .20f, .03f);
        put(t, TOT, .72f, .605f, .20f, .03f);
        put(t, SLEEP, .07f, .672f, .18f, .08f);
        put(t, SOUND, .75f, .672f, .18f, .06f);
        put(t, B15, .30f, .678f, .14f, .06f);
        put(t, F15, .56f, .678f, .14f, .06f);
        put(t, SHUF, .06f, .772f, .16f, .08f);
        put(t, PREV, .24f, .772f, .16f, .08f);
        put(t, PLAY, .40f, .762f, .20f, .10f);
        put(t, NEXT, .60f, .772f, .16f, .08f);
        put(t, REP, .78f, .772f, .16f, .08f);

        t = T[3]; // stage
        put(t, COVER, .29f, .105f, .42f, .19f);
        put(t, TITLE, .17f, .315f, .66f, .036f);
        put(t, ARTIST, .17f, .35f, .66f, .03f);
        put(t, HEART, .84f, .315f, .11f, .06f);
        put(t, SEEK, .08f, .615f, .84f, .045f);
        put(t, CUR, .08f, .66f, .20f, .03f);
        put(t, TOT, .72f, .66f, .20f, .03f);
        put(t, SLEEP, .06f, .70f, .20f, .08f);
        put(t, B15, .28f, .706f, .16f, .065f);
        put(t, F15, .56f, .706f, .16f, .065f);
        put(t, SOUND, .76f, .706f, .16f, .065f);
        put(t, SHUF, .06f, .795f, .16f, .08f);
        put(t, PREV, .24f, .795f, .16f, .08f);
        put(t, PLAY, .40f, .785f, .20f, .10f);
        put(t, NEXT, .60f, .795f, .16f, .08f);
        put(t, REP, .78f, .795f, .16f, .08f);

        t = T[4]; // graffiti wall
        put(t, COVER, .21f, .115f, .58f, .27f);
        put(t, TITLE, .17f, .465f, .66f, .045f);
        put(t, ARTIST, .17f, .51f, .66f, .03f);
        put(t, HEART, .84f, .465f, .11f, .06f);
        put(t, SEEK, .08f, .57f, .84f, .045f);
        put(t, CUR, .08f, .615f, .20f, .03f);
        put(t, TOT, .72f, .615f, .20f, .03f);
        put(t, SLEEP, .06f, .67f, .20f, .08f);
        put(t, B15, .28f, .68f, .16f, .06f);
        put(t, F15, .56f, .68f, .16f, .06f);
        put(t, SOUND, .76f, .68f, .16f, .06f);
        put(t, SHUF, .06f, .78f, .16f, .08f);
        put(t, PREV, .24f, .78f, .16f, .08f);
        put(t, PLAY, .40f, .77f, .20f, .10f);
        put(t, NEXT, .60f, .78f, .16f, .08f);
        put(t, REP, .78f, .78f, .16f, .08f);
    }

    public static float[] r(int skin, int id) {
        if (skin < 1) skin = 1;
        return T[skin][id];
    }

    static void ensure() {
        if (!loaded && MusicLibrary.sp != null) {
            cur = MusicLibrary.sp.getInt("skin", 0);
            if (cur < 0 || cur > 4) cur = 0;
            reduce = MusicLibrary.sp.getBoolean("reduce_motion", false);
            loaded = true;
        }
    }

    public static int cur() {
        ensure();
        return cur;
    }

    public static boolean reduce() {
        ensure();
        return reduce;
    }

    public static void set(int s) {
        ensure();
        cur = s;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putInt("skin", s).apply();
        ping();
    }

    public static void setReduce(boolean r) {
        ensure();
        reduce = r;
        if (MusicLibrary.sp != null) MusicLibrary.sp.edit().putBoolean("reduce_motion", r).apply();
        ping();
    }

    static void ping() {
        for (Runnable r : new ArrayList<Runnable>(PlayerState.listeners)) r.run();
    }
}
