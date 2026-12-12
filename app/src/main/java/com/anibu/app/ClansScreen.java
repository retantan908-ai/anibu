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

/** Clan ranking; members can found a clan, join one, or leave. */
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
        if (Session.loggedIn() && Session.me != null) {
            if (Session.me.clanTag.isEmpty()) {
                list.addView(Rows.button(act, "+  Buat clan baru", new Runnable() {
                    @Override public void run() { act.push(new CreateClanScreen(act)); }
                }));
            } else {
                list.addView(Rows.note(act, "Kamu ada di clan [" + Session.me.clanTag + "]."));
                list.addView(Rows.softButton(act, "Keluar dari clan", new Runnable() {
                    @Override public void run() { setClan(""); }
                }));
            }
        }
        final LinearLayout items = new LinearLayout(act);
        items.setOrientation(LinearLayout.VERTICAL);
        list.addView(items);
        items.addView(Rows.note(act, "Memuat clan…"));
        Session.db.collection("clans").orderBy("points", Query.Direction.DESCENDING).limit(30).get()
                .addOnCompleteListener(task -> {
                    items.removeAllViews();
                    if (!task.isSuccessful() || task.getResult() == null) {
                        items.addView(Rows.note(act, "Clan gagal dimuat."));
                        return;
                    }
                    if (task.getResult().isEmpty()) {
                        items.addView(Rows.note(act, "Belum ada clan."));
                        return;
                    }
                    int rank = 1;
                    for (DocumentSnapshot d : task.getResult().getDocuments()) {
                        items.addView(row(rank++, d));
                    }
                });
        return sv;
    }

    private void setClan(final String tag) {
        if (Session.me == null) return;
        com.google.firebase.firestore.WriteBatch b = Session.db.batch();
        Profiles.clanOps(b, tag);
        b.commit().addOnCompleteListener(t -> {
            if (t.isSuccessful()) {
                Profiles.afterClanChange(tag);
                Ui.toast(act, tag.isEmpty() ? "Kamu keluar dari clan." : "Kamu bergabung ke clan [" + tag + "].");
                act.pop();
                act.push(new ClansScreen(act));
            } else Ui.toast(act, "Gagal: " + (t.getException() == null ? "" : t.getException().getMessage()));
        });
    }

    private View row(int rank, final DocumentSnapshot d) {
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
        String photo = d.getString("photo");
        if (photo != null && !photo.isEmpty()) {
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40));
            pp.leftMargin = Ui.dp(10);
            r.addView(new AvatarView(act, 40).bind(d.getString("name"), photo, ""), pp);
        }
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, 0, 0);
        String name = d.getString("name") == null ? "Clan" : d.getString("name");
        String tag = d.getString("tag") == null ? "" : d.getString("tag");
        tx.addView(Ui.text(act, tag.isEmpty() ? name : name + "  [" + tag + "]", 14.5f, Color.WHITE, true));
        Long lv = d.getLong("level"), pts = d.getLong("points");
        tx.addView(Ui.text(act, "Lv. " + (lv == null ? 1 : lv) + "  •  " + Ui.compact(pts == null ? 0 : pts) + " poin",
                12, Ui.MUTED, false));
        String desc = d.getString("desc");
        if (desc != null && !desc.isEmpty()) {
            TextView dt = Ui.text(act, desc, 11.5f, 0xFFD2C8E4, false);
            dt.setMaxLines(2);
            tx.addView(dt);
        }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        final String clanTag = tag;
        if (Session.loggedIn() && Session.me != null && Session.me.clanTag.isEmpty() && !clanTag.isEmpty()) {
            TextView join = Ui.text(act, "Gabung", 12, Color.WHITE, true);
            join.setPadding(Ui.dp(12), Ui.dp(7), Ui.dp(12), Ui.dp(7));
            join.setBackground(Ui.round(0xFF6A32DD, 14, 1, 0xFFB99BFF));
            join.setOnClickListener(v -> setClan(clanTag));
            r.addView(join);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        r.setLayoutParams(lp);
        return r;
    }
}
