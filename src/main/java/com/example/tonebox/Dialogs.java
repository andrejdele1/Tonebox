package com.example.tonebox;

import android.content.Context;
import android.widget.Toast;
import java.util.*;

public class Dialogs {
    public static void newPlaylist(final Context c, final Track add, final Runnable done) {
        Sheet.input(c, "New playlist", "", "Playlist name", "Create", s -> {
            MusicLibrary.Group g = Playlists.create(s);
            if (add != null) {
                Playlists.add(g, Collections.singletonList(add));
                Toast.makeText(c, "Added to " + g.name, Toast.LENGTH_SHORT).show();
            }
            if (done != null) done.run();
        });
    }

    public static void rename(Context c, final MusicLibrary.Group g, final Runnable done) {
        Sheet.input(c, "Rename playlist", g.name, "Playlist name", "Save", s -> {
            Playlists.rename(g, s);
            if (done != null) done.run();
        });
    }

    public static void confirmDelete(final Context c, final MusicLibrary.Group g, final Runnable done) {
        Sheet.confirm(c, "Delete playlist?", "\"" + g.name + "\" will be removed. Your songs stay on the phone.",
                "Delete", "Cancel", true, () -> {
                    Playlists.delete(c, g);
                    CoverLoader.clear();
                    if (done != null) done.run();
                });
    }

    public static void addToPlaylist(final Context c, final Track t, final Runnable done) {
        List<Sheet.Opt> o = new ArrayList<>();
        o.add(new Sheet.Opt("New playlist", () -> newPlaylist(c, t, done)).icon(Icons.PLUS));
        for (final MusicLibrary.Group g : Playlists.list) {
            o.add(new Sheet.Opt(g.name, () -> {
                Playlists.add(g, Collections.singletonList(t));
                Toast.makeText(c, "Added to " + g.name, Toast.LENGTH_SHORT).show();
                if (done != null) done.run();
            }));
        }
        Sheet.menu(c, "Add to playlist", o.toArray(new Sheet.Opt[0]));
    }

    public static void pickSongs(Context c, final MusicLibrary.Group g, final Runnable done) {
        List<Track> cand = new ArrayList<>();
        for (Track t : MusicLibrary.all) {
            if (!g.tracks.contains(t)) cand.add(t);
        }
        if (cand.isEmpty()) {
            Toast.makeText(c, "Every song is already in this playlist", Toast.LENGTH_SHORT).show();
            return;
        }
        MusicLibrary.sortTracks(cand, 1);
        Pickers.songs(c, "Add songs", "Add", cand, null, null, picked -> {
            Playlists.add(g, picked);
            if (done != null) done.run();
        });
    }
}
