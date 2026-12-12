package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

/** Ranking of the top clans (read-only; admins create clans from the Admin Panel). */
final class ClansScreen extends Screen {
    ClansScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Clan Teratas", true));
        final LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(list);
        if (!Session.available) {
            list.addView(Rows.note(act, "Firebase belum terhubung."));
            return sv;
        }
        list.addView(Rows.note(act, "Memuat clan…"));
        Session.db.collection("clans").orderBy("points", Query.Direction.DESCENDING).limit(30).get()
                .addOnCompleteListener(task -> {
                    list.removeAllViews();
                    if (!task.isSuccessful() || task.getResult() == null) {
                        list.addView(Rows.note(act, "Clan gagal dimuat."));
                        return;
                    }
                    if (task.getResult().isEmpty()) {
                        list.addView(Rows.note(act, "Belum ada clan."));
                        return;
                    }
                    int rank = 1;
                    for (DocumentSnapshot d : task.getResult().getDocuments()) {
                        list.addView(row(rank++, d));
                    }
                });
        return sv;
    }

    private View row(int rank, DocumentSnapshot d) {
        LinearLayout r = new LinearLayout(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        r.setBackground(Ui.round(0xCC1E1836, 18, 1, 0x553F3458));
        int[] medal = rank == 1 ? new int[]{0xFFFFD36B, 0xFFD58A10} : rank == 2 ? new int[]{0xFFE6E6F0, 0xFF9AA0B5}
                : rank == 3 ? new int[]{0xFFE8A06A, 0xFF9C5A2E} : new int[]{0xFF3B2C66, 0xFF241A44};
        TextView m = Ui.text(act, String.valueOf(rank), 13, rank <= 3 ? 0xFF2A1840 : Color.WHITE, true);
        m.setGravity(Gravity.CENTER);
        m.setBackground(Ui.grad(medal, android.graphics.drawable.GradientDrawable.Orientation.TL_BR, 16, 1.5f, 0x88FFFFFF));
        r.addView(m, new LinearLayout.LayoutParams(Ui.dp(32), Ui.dp(32)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, 0, 0);
        String name = d.getString("name") == null ? "Clan" : d.getString("name");
        String tag = d.getString("tag") == null ? "" : d.getString("tag");
        tx.addView(Ui.text(act, tag.isEmpty() ? name : name + "  [" + tag + "]", 14.5f, Color.WHITE, true));
        Long lv = d.getLong("level"), pts = d.getLong("points");
        tx.addView(Ui.text(act, "Lv. " + (lv == null ? 1 : lv) + "  •  " + Ui.compact(pts == null ? 0 : pts) + " poin",
                12, Ui.MUTED, false));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        r.setLayoutParams(lp);
        return r;
    }
}
