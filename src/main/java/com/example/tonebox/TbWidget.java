package com.example.tonebox;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.RemoteViews;

public class TbWidget extends AppWidgetProvider {
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        push(c, m, ids, null);
    }

    static PendingIntent svc(Context c, String action, int code) {
        Intent i = new Intent(c, PlayerService.class).setAction(action);
        return PendingIntent.getService(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void push(Context c, AppWidgetManager m, int[] ids, Bitmap art) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Track t = PlayerState.current();
        v.setTextViewText(R.id.w_title, t == null ? "Tonebox" : t.title);
        v.setTextViewText(R.id.w_artist, t == null ? "Open the app to pick a song" : t.artistRaw);
        if (art != null) {
            Bitmap small = art.getWidth() > 200 ? Bitmap.createScaledBitmap(art, 200, 200, true) : art;
            v.setImageViewBitmap(R.id.w_cover, small);
            v.setViewVisibility(R.id.w_cover, View.VISIBLE);
        } else {
            v.setViewVisibility(R.id.w_cover, View.GONE);
        }
        v.setImageViewResource(R.id.w_play, PlayerState.playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
        v.setInt(R.id.w_play, "setColorFilter", UiUtil.ACCENT);
        v.setOnClickPendingIntent(R.id.w_prev, svc(c, PlayerService.A_PREV, 1));
        v.setOnClickPendingIntent(R.id.w_play, svc(c, PlayerService.A_TOGGLE, 2));
        v.setOnClickPendingIntent(R.id.w_next, svc(c, PlayerService.A_NEXT, 3));
        PendingIntent open = PendingIntent.getActivity(c, 4, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.w_root, open);
        m.updateAppWidget(ids, v);
    }

    public static void update(Context c, Bitmap art) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, TbWidget.class));
            if (ids != null && ids.length > 0) push(c, m, ids, art);
        } catch (Throwable e) { }
    }
}
