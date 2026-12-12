package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

/** Found a clan: tag, name, description and a logo photo. The founder joins it automatically. */
final class CreateClanScreen extends Screen {
    private String photo = "";
    private LinearLayout preview;
    private TextView saveBtn;
    private boolean busy;

    CreateClanScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Buat clan", true));
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        col.addView(box);
        if (!Session.loggedIn() || Session.me == null) {
            box.addView(Rows.note(act, "Masuk dulu untuk membuat clan."));
            return sv;
        }
        if (!Session.me.clanTag.isEmpty()) {
            box.addView(Rows.note(act, "Kamu sudah ada di clan [" + Session.me.clanTag + "]. Keluar dulu untuk membuat clan baru."));
            return sv;
        }
        preview = new LinearLayout(act);
        preview.setGravity(Gravity.CENTER);
        box.addView(preview, new LinearLayout.LayoutParams(-1, Ui.dp(100)));
        refreshPreview("");
        box.addView(Rows.softButton(act, "Pilih foto clan", new Runnable() {
            @Override public void run() {
                act.pickImage(uri -> {
                    try {
                        photo = Profiles.encodePhoto(act, uri);
                        refreshPreview(photo);
                    } catch (Exception e) {
                        Ui.toast(act, e.getMessage() == null ? "Foto gagal dibaca." : e.getMessage());
                    }
                });
            }
        }));
        final EditText tag = field("Tag clan (2–6 huruf/angka)", 6);
        final EditText name = field("Nama clan (3–24 karakter)", 24);
        final EditText desc = field("Deskripsi singkat (opsional)", 120);
        box.addView(tag);
        Rows.gap(box, 8);
        box.addView(name);
        Rows.gap(box, 8);
        box.addView(desc);
        Rows.gap(box, 12);
        saveBtn = Rows.button(act, "Buat clan", new Runnable() {
            @Override public void run() { save(tag.getText().toString(), name.getText().toString(), desc.getText().toString()); }
        });
        box.addView(saveBtn);
        return sv;
    }

    private EditText field(String hint, int max) {
        EditText e = new EditText(act);
        e.setHint(hint);
        e.setHintTextColor(Ui.MUTED);
        e.setTextColor(Color.WHITE);
        e.setTextSize(14);
        e.setSingleLine(true);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
        e.setBackground(Ui.round(0xCC1E1836, 14, 1, 0x665F4B91));
        e.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        return e;
    }

    private void refreshPreview(String p) {
        preview.removeAllViews();
        preview.addView(new AvatarView(act, 90).bind("Clan", p, ""), new LinearLayout.LayoutParams(Ui.dp(90), Ui.dp(90)));
    }

    private void save(String tagIn, String nameIn, String descIn) {
        if (busy) return;
        final String tag = tagIn.trim().toUpperCase();
        final String name = nameIn.trim();
        if (!tag.matches("[A-Z0-9]{2,6}")) { Ui.toast(act, "Tag harus 2–6 huruf/angka tanpa spasi."); return; }
        if (name.length() < 3) { Ui.toast(act, "Nama clan minimal 3 karakter."); return; }
        busy = true;
        saveBtn.setText("Membuat…");
        final String id = tag.toLowerCase();
        Session.db.collection("clans").document(id).get().addOnCompleteListener(t -> {
            if (t.isSuccessful() && t.getResult() != null && t.getResult().exists()) {
                finish("Tag [" + tag + "] sudah dipakai clan lain.", false);
                return;
            }
            Map<String, Object> m = new HashMap<>();
            m.put("name", name);
            m.put("tag", tag);
            m.put("desc", descIn.trim());
            m.put("photo", photo);
            m.put("level", 1L);
            m.put("points", 0L);
            m.put("ownerUid", Session.uid());
            m.put("ownerName", Session.me.username);
            m.put("createdAt", FieldValue.serverTimestamp());
            WriteBatch b = Session.db.batch();
            b.set(Session.db.collection("clans").document(id), m);
            Profiles.clanOps(b, tag);
            b.commit().addOnCompleteListener(x -> {
                if (x.isSuccessful()) {
                    Profiles.afterClanChange(tag);
                    Ui.toast(act, "Clan [" + tag + "] dibuat. Kamu ketuanya.");
                    busy = false;
                    act.pop();
                    act.pop();
                    act.push(new ClansScreen(act));
                } else {
                    finish("Gagal membuat clan: " + (x.getException() == null ? "" : x.getException().getMessage())
                            + "\n\nJika tertulis PERMISSION_DENIED, publish firestore.rules terbaru di Firebase Console.", true);
                }
            });
        });
    }

    private void finish(String msg, boolean dialog) {
        busy = false;
        saveBtn.setText("Buat clan");
        if (dialog) new android.app.AlertDialog.Builder(act).setMessage(msg).setPositiveButton("OK", null).show();
        else Ui.toast(act, msg);
    }
}
