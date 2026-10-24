package com.example.tonebox;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class EditSheet {
    static EditText field(Context c, LinearLayout col, String label, String value, boolean number) {
        TextView l = UiUtil.tv(c, label, 12, UiUtil.SUB, true);
        l.setPadding(0, UiUtil.dp(c, 12), 0, UiUtil.dp(c, 4));
        col.addView(l);
        EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setText(value);
        e.setTextColor(UiUtil.TEXT);
        e.setHintTextColor(UiUtil.SUB);
        e.setBackground(UiUtil.rounded(UiUtil.CARD, UiUtil.dp(c, 12)));
        e.setPadding(UiUtil.dp(c, 14), UiUtil.dp(c, 12), UiUtil.dp(c, 14), UiUtil.dp(c, 12));
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        col.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return e;
    }

    public static void song(final Context c, final Track t, final Runnable done) {
        LinearLayout body = Sheet.open(c, "Edit song", true);
        ScrollView sv = new ScrollView(c);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        body.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final EditText title = field(c, col, "Title", t.title, false);
        final EditText artist = field(c, col, "Artist", t.artistRaw, false);
        final EditText album = field(c, col, "Album", t.album, false);
        final EditText no = field(c, col, "Track number", t.no > 0 ? String.valueOf(t.no) : "", true);
        TextView note = UiUtil.tv(c, "Saved inside Tonebox. The MP3 file itself isn't changed.", 12, UiUtil.SUB, false);
        note.setSingleLine(false);
        note.setPadding(0, UiUtil.dp(c, 14), 0, UiUtil.dp(c, 8));
        col.addView(note);

        if (Edits.has(t)) {
            TextView reset = Sheet.button(c, "Reset to original", false, true);
            reset.setOnClickListener(x -> {
                Edits.reset(t);
                Edits.saveEdits();
                Edits.finish();
                Sheet.close(false);
                done.run();
            });
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.topMargin = UiUtil.dp(c, 8);
            body.addView(reset, rl);
        }

        TextView cancel = Sheet.button(c, "Cancel", false, false);
        TextView save = Sheet.button(c, "Save", true, false);
        cancel.setOnClickListener(x -> Sheet.close(true));
        save.setOnClickListener(x -> {
            String nt = title.getText().toString().trim();
            if (nt.isEmpty()) {
                Toast.makeText(c, "Title can't be empty", Toast.LENGTH_SHORT).show();
                return;
            }
            String na = artist.getText().toString().trim();
            if (na.isEmpty()) na = "Unknown artist";
            String nb = album.getText().toString().trim();
            if (nb.isEmpty()) nb = "Unknown album";
            int n = 0;
            try {
                n = Integer.parseInt(no.getText().toString().trim());
            } catch (Exception ex) { }
            Edits.put(t, nt, na, nb, n);
            Edits.saveEdits();
            Edits.finish();
            Sheet.close(false);
            done.run();
        });
        body.addView(Sheet.buttons(c, cancel, save), new LinearLayout.LayoutParams(-1, -2));
    }
}
