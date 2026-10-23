package com.example.tonebox;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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

public class MainActivity extends Activity implements LibraryScreen.Host {
    LibraryScreen lib;
    MiniPlayerView mini;
    NowPlayingScreen now;
    StatsScreen stats;
    String pickKey;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        MusicLibrary.sp = getSharedPreferences("tonebox", 0);
        PlayerState.loadFx(MusicLibrary.sp);
        CoverLoader.init(this);
        PlayLog.init(this);
        getWindow().setStatusBarColor(UiUtil.BG);
        getWindow().setNavigationBarColor(UiUtil.BG);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(UiUtil.BG);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        lib = new LibraryScreen(this, this);
        col.addView(lib, new LinearLayout.LayoutParams(-1, 0, 1f));
        mini = new MiniPlayerView(this, () -> now.open());
        col.addView(mini, new LinearLayout.LayoutParams(-1, -2));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        now = new NowPlayingScreen(this, () -> lib.refresh(), this);
        now.setVisibility(View.GONE);
        root.addView(now, new FrameLayout.LayoutParams(-1, -1));
        stats = new StatsScreen(this);
        stats.setVisibility(View.GONE);
        root.addView(stats, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        startUp();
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
        if (code != 1) return;
        if (hasAudio()) loadLibrary();
        else lib.setMessage("Music access was denied.\nAllow it in Settings > Apps > Tonebox > Permissions.");
    }

    void loadLibrary() {
        new Thread(() -> {
            MusicLibrary.load(getApplicationContext());
            PlayLog.init(getApplicationContext());
            PlayLog.load();
            runOnUiThread(() -> {
                if (MusicLibrary.all.isEmpty()) lib.setMessage("No music found on this phone.");
                else lib.refresh();
                batteryTip();
            });
        }).start();
    }

    void batteryTip() {
        if (MusicLibrary.sp.getBoolean("tip_battery", false)) return;
        MusicLibrary.sp.edit().putBoolean("tip_battery", true).apply();
        new AlertDialog.Builder(this).setTitle("Keep music playing")
                .setMessage("Music keeps playing when you close the app. To stop Honor from killing it, open App info > Battery and set it to Unrestricted. If you see auto-launch or background activity, allow those too.")
                .setPositiveButton("Open app settings", (d, w) -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))))
                .setNegativeButton("Later", null).show();
    }

    public void openStats() {
        stats.open();
    }

    public void pickImage(String key) {
        pickKey = key;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        startActivityForResult(i, 3);
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 3 && res == RESULT_OK && data != null && data.getData() != null && pickKey != null) {
            boolean ok = ImagePicks.save(this, data.getData(), pickKey);
            CoverLoader.clear();
            lib.refresh();
            now.reset();
            if (!ok) Toast.makeText(this, "Couldn't use that picture", Toast.LENGTH_SHORT).show();
        }
    }

    public void onBackPressed() {
        if (stats.getVisibility() == View.VISIBLE) stats.onBack();
        else if (now.isOpen()) now.close();
        else if (!lib.onBack()) super.onBackPressed();
    }
}
