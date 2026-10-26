package com.example.tonebox;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements LibraryScreen.Host {
    LibraryScreen lib;
    HomeScreen home;
    MiniPlayerView mini;
    NowPlayingScreen now;
    StatsScreen stats;
    NavBar nav;
    int tab = 0;
    String pickKey;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        MusicLibrary.sp = getSharedPreferences("tonebox", 0);
        Theme.load(this, MusicLibrary.sp);
        Beat.load(MusicLibrary.sp);
        Edits.init(this);
        PlayerState.loadFx(MusicLibrary.sp);
        CoverLoader.init(this);
        PlayLog.init(this);
        getWindow().setStatusBarColor(UiUtil.BG);
        getWindow().setNavigationBarColor(UiUtil.BG);
        getWindow().getDecorView().setSystemUiVisibility(Theme.light
                ? (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : 0);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(UiUtil.BG);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        FrameLayout content = new FrameLayout(this);
        home = new HomeScreen(this, g -> openGroup(g));
        lib = new LibraryScreen(this, this);
        stats = new StatsScreen(this) {
            protected void onVisibilityChanged(View changed, int vis) {
                super.onVisibilityChanged(changed, vis);
                if (changed == this) syncNav();
            }
        };
        stats.setVisibility(View.GONE);
        lib.setVisibility(View.GONE);
        content.addView(home, new FrameLayout.LayoutParams(-1, -1));
        content.addView(lib, new FrameLayout.LayoutParams(-1, -1));
        content.addView(stats, new FrameLayout.LayoutParams(-1, -1));
        col.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        mini = new MiniPlayerView(this, () -> now.open());
        col.addView(mini, new LinearLayout.LayoutParams(-1, -2));
        nav = new NavBar(this, i -> show(i));
        col.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        now = new NowPlayingScreen(this, () -> lib.refresh(), this);
        now.setVisibility(View.GONE);
        root.addView(now, new FrameLayout.LayoutParams(-1, -1));
        Sheet.init(root);
        setContentView(root);
        syncNav();
        startUp();
    }

    void show(int t) {
        if (t == 2) {
            stats.open();
        } else {
            tab = t;
            stats.setVisibility(View.GONE);
            home.setVisibility(t == 0 ? View.VISIBLE : View.GONE);
            lib.setVisibility(t == 1 ? View.VISIBLE : View.GONE);
            if (t == 0) home.refresh();
        }
        syncNav();
    }

    void syncNav() {
        if (nav == null || stats == null) return;
        nav.select(stats.getVisibility() == View.VISIBLE ? 2 : tab);
    }

    void openGroup(MusicLibrary.Group g) {
        show(1);
        lib.open(g);
    }

    boolean hasAudio() {
        String perm = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    void startUp() {
        if (hasAudio()) {
            loadLibrary();
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
            }
        } else if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS}, 1);
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
        }
    }

    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == 6) {
            boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
            Beat.setReal(ok);
            Toast.makeText(this, ok ? "The background now follows the bass" : "No permission, so it keeps a steady beat", Toast.LENGTH_LONG).show();
            return;
        }
        if (code != 1) return;
        if (hasAudio()) loadLibrary();
        else lib.setMessage("Music access was denied.\nAllow it in Settings > Apps > Tonebox > Permissions.");
    }

    void loadLibrary() {
        if (Theme.skipScan && !MusicLibrary.all.isEmpty()) {
            Theme.skipScan = false;
            lib.refresh();
            home.refresh();
            return;
        }
        Theme.skipScan = false;
        new Thread(() -> {
            MusicLibrary.load(getApplicationContext());
            PlayLog.init(getApplicationContext());
            PlayLog.load();
            Edits.remapStats();
            runOnUiThread(() -> {
                if (MusicLibrary.all.isEmpty()) lib.setMessage("No music found on this phone.");
                else lib.refresh();
                home.refresh();
                batteryTip();
            });
        }).start();
    }

    void batteryTip() {
        if (MusicLibrary.sp.getBoolean("tip_battery", false)) return;
        MusicLibrary.sp.edit().putBoolean("tip_battery", true).apply();
        Sheet.confirm(this, "Keep music playing",
                "Music keeps playing when you close the app. To stop Honor from killing it, open App info > Battery and set it to Unrestricted. If you see auto-launch or background activity, allow those too.",
                "Open app settings", "Later", false,
                () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }

    public void openStats() {
        show(2);
    }

    public void openStyle() {
        StylePanel.open(this);
    }

    void pickPicture(String key) {
        pickKey = key;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        startActivityForResult(i, 3);
    }

    public void pickImage(String key) {
        pickPicture(key);
    }

    public void pickForSongs() {
        pickPicture("@songs");
    }

    public void backup() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        i.putExtra(Intent.EXTRA_TITLE, "tonebox-backup-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".zip");
        startActivityForResult(i, 4);
    }

    public void restore() {
        Sheet.confirm(this, "Restore a backup?",
                "This replaces your playlists, likes, edited song info, pictures and stats with the ones in the backup file.",
                "Choose file", "Cancel", true, () -> {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    startActivityForResult(i, 5);
                });
    }

    void songsPicture(Uri u) {
        final String shared = "shared:" + System.currentTimeMillis();
        if (!ImagePicks.save(this, u, shared)) {
            Toast.makeText(this, "Couldn't use that picture", Toast.LENGTH_SHORT).show();
            return;
        }
        List<Track> all = new ArrayList<>(MusicLibrary.all);
        MusicLibrary.sortTracks(all, 1);
        Pickers.songs(this, "Put this picture on", "Apply", all, null, Tools.shortcuts(), picked -> {
            for (Track t : picked) ImagePicks.link(this, CoverLoader.songKey(t), shared);
            CoverLoader.clear();
            lib.refresh();
            home.refresh();
            now.reset();
            Toast.makeText(this, "Picture set on " + picked.size() + " songs", Toast.LENGTH_SHORT).show();
        });
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri u = data.getData();
        if (req == 3 && pickKey != null) {
            if ("@songs".equals(pickKey)) {
                songsPicture(u);
                return;
            }
            boolean ok = ImagePicks.save(this, u, pickKey);
            CoverLoader.clear();
            lib.refresh();
            home.refresh();
            now.reset();
            if (!ok) Toast.makeText(this, "Couldn't use that picture", Toast.LENGTH_SHORT).show();
        } else if (req == 4) {
            new Thread(() -> {
                String msg;
                try {
                    Backup.write(this, u);
                    msg = "Backup saved";
                } catch (Exception e) {
                    msg = "Backup failed";
                }
                final String m = msg;
                runOnUiThread(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show());
            }).start();
        } else if (req == 5) {
            new Thread(() -> {
                boolean ok;
                try {
                    Backup.read(this, u);
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
                final boolean good = ok;
                runOnUiThread(() -> {
                    if (good) {
                        ImagePicks.reset();
                        CoverLoader.clear();
                        Theme.skipScan = false;
                        Toast.makeText(this, "Backup restored", Toast.LENGTH_SHORT).show();
                        recreate();
                    } else {
                        Toast.makeText(this, "That doesn't look like a Tonebox backup", Toast.LENGTH_LONG).show();
                    }
                });
            }).start();
        }
    }

    public void onBackPressed() {
        if (Sheet.isOpen()) Sheet.dismiss();
        else if (now.isOpen()) now.close();
        else if (stats.getVisibility() == View.VISIBLE) stats.onBack();
        else if (tab == 1) {
            if (!lib.onBack()) show(0);
        } else super.onBackPressed();
    }
}
