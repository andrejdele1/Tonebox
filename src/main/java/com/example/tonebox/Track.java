package com.example.tonebox;

import android.net.Uri;

public class Track {
    public long id, durationMs, added, albumId;
    public String title, artist, artistRaw, album;
    public String origTitle, origArtist, origArtistRaw, origAlbum;
    public int no, origNo, recent = Integer.MAX_VALUE;
    public Uri uri;
}
