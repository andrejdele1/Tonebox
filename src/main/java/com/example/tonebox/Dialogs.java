package com.example.tonebox;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.Toast;
import java.util.*;

public class Dialogs {
    public static void newPlaylist(final Context c, final Track add, final Runnable done) {
        final EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setHint("Playlist name");
        new AlertDialog.Builder(c).setTitle("New playlist").setView(e)
                .setPositiveButton("Create", (d, w) -> {
                    MusicLibrary.Group g = Playlists.create(e.getText().toString());
                    if (add != null) {
                        Playlists.add(g, Collections.singletonList(add));
                        Toast.makeText(c, "Added to " + g.name, Toast.LENGTH_SHORT).show();
                    }
                    if (done != null) done.run();
                }).setNegativeButton("Cancel", null).show();
    }

    public static void rename(Context c, final MusicLibrary.Group g, final Runnable done) {
        final EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setText(g.name);
        e.setSelection(e.getText().length());
        new AlertDialog.Builder(c).setTitle("Rename playlist").setView(e)
                .setPositiveButton("Save", (d, w) -> {
                    Playlists.rename(g, e.getText().toString());
                    if (done != null) done.run();
                }).setNegativeButton("Cancel", null).show();
    }

    public static void confirmDelete(final Context c, final MusicLibrary.Group g, final Runnable done) {
        new AlertDialog.Builder(c).setTitle("Delete playlist?")
                .setMessage("\"" + g.name + "\" will be removed. Your songs stay on the phone.")
                .setPositiveButton("Delete", (d, w) -> {
                    Playlists.delete(c, g);
                    CoverLoader.clear();
                    if (done != null) done.run();
                }).setNegativeButton("Cancel", null).show();
    }

    public static void addToPlaylist(final Context c, final Track t, final Runnable done) {
        final List<MusicLibrary.Group> pl = Playlists.list;
        String[] names = new String[pl.size() + 1];
        names[0] = "+ New playlist";
        for (int i = 0; i < pl.size(); i++) names[i + 1] = pl.get(i).name;
        new AlertDialog.Builder(c).setTitle("Add to playlist").setItems(names, (d, w) -> {
            if (w == 0) {
                newPlaylist(c, t, done);
                return;
            }
            MusicLibrary.Group g = pl.get(w - 1);
            Playlists.add(g, Collections.singletonList(t));
            Toast.makeText(c, "Added to " + g.name, Toast.LENGTH_SHORT).show();
            if (done != null) done.run();
        }).show();
    }

    public static void pickSongs(Context c, final MusicLibrary.Group g, final Runnable done) {
        final List<Track> cand = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            if (!g.tracks.contains(t)) cand.add(t);
        }
        if (cand.isEmpty()) {
            Toast.makeText(c, "Every song is already in this playlist", Toast.LENGTH_SHORT).show();
            return;
        }
        MusicLibrary.sortTracks(cand, 1);
        String[] names = new String[cand.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = cand.get(i).title + " \u2013 " + cand.get(i).artistRaw;
        }
        final boolean[] sel = new boolean[names.length];
        new AlertDialog.Builder(c).setTitle("Add songs")
                .setMultiChoiceItems(names, sel, (d, i, on) -> sel[i] = on)
                .setPositiveButton("Add", (d, w) -> {
                    List<Track> pick = new ArrayList<>();
                    for (int i = 0; i < sel.length; i++) {
                        if (sel[i]) pick.add(cand.get(i));
                    }
                    Playlists.add(g, pick);
                    if (done != null) done.run();
                }).setNegativeButton("Cancel", null).show();
    }
}
