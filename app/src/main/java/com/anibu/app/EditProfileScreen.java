package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** Change photo, name, bio and avatar border. */
final class EditProfileScreen extends Screen {
    private String newPhoto;          // base64, null = unchanged
    private String border;
    private EditText name, bio;
    private LinearLayout preview, borderBox;
    private TextView saveBtn;
    private boolean saving;

    EditProfileScreen(MainActivity a) { super(a); }

    @Override View create() {
        Session.Profile p = Session.me;
        border = p == null ? "" : p.border;
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Edit profil", true));
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        col.addView(box);
        if (p == null) {
            box.addView(Rows.note(act, "Masuk dulu untuk mengedit profil."));
            return sv;
        }

        preview = new LinearLayout(act);
        preview.setGravity(Gravity.CENTER);
        box.addView(preview, new LinearLayout.LayoutParams(-1, Ui.dp(130)));
        box.addView(Rows.softButton(act, "Ganti foto", new Runnable() {
            @Override public void run() {
                act.pickImage(uri -> {
                    try {
                        newPhoto = Profiles.encodePhoto(act, uri);
                        refreshPreview();
                    } catch (Exception e) {
                        Ui.toast(act, e.getMessage() == null ? "Foto gagal dibaca." : e.getMessage());
                    }
                });
            }
        }));
        Rows.gap(box, 10);

        box.addView(label("Nama"));
        name = field(p.username, 20);
        box.addView(name, new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(box, 10);
        box.addView(label("Bio"));
        bio = field(p.bio, 60);
        box.addView(bio, new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(box, 10);

        box.addView(label("Border avatar"));
        borderBox = new LinearLayout(act);
        borderBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(borderBox);
        refreshBorders();
        Rows.gap(box, 14);

        saveBtn = Rows.button(act, "Simpan", new Runnable() {
            @Override public void run() { save(); }
        });
        box.addView(saveBtn);
        refreshPreview();
        return sv;
    }

    private TextView label(String s) {
        TextView t = Ui.text(act, s, 14, Color.WHITE, true);
        t.setPadding(0, Ui.dp(4), 0, Ui.dp(6));
        return t;
    }

    private EditText field(String v, int max) {
        EditText e = new EditText(act);
        e.setText(v);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(Ui.MUTED);
        e.setTextSize(14);
        e.setSingleLine(true);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
        e.setBackground(Ui.round(0xCC1E1836, 14, 1, 0x665F4B91));
        e.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        return e;
    }

    private void refreshPreview() {
        preview.removeAllViews();
        Session.Profile p = Session.me;
        String photo = newPhoto != null ? newPhoto : Session.photo;
        preview.addView(new AvatarView(act, 120).bind(p.username, photo, border), new LinearLayout.LayoutParams(Ui.dp(120), Ui.dp(120)));
    }

    private void refreshBorders() {
        borderBox.removeAllViews();
        final Session.Profile p = Session.me;
        java.util.ArrayList<String> files = Borders.list(act);
        FlowLayout flow = new FlowLayout(act);
        flow.addView(borderChip("Tanpa", "", true));
        for (String f : files) {
            boolean ok = Borders.isFree(f) || p.ownedBorders.contains(f);
            flow.addView(borderChip(Borders.label(f), f, ok));
        }
        borderBox.addView(flow);
        if (files.isEmpty()) borderBox.addView(Rows.note(act, "Belum ada border. Admin bisa menambahkan file ke folder assets/borders."));
        else borderBox.addView(Rows.note(act, "Border bertanda 🔒 adalah hadiah eksklusif dari admin."));
    }

    private View borderChip(String label, final String file, final boolean unlocked) {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
        boolean sel = file.equals(border);
        c.setBackground(Ui.round(sel ? 0x667A3FE0 : 0x66302447, 14, 1, sel ? Ui.PURPLE : 0x554F3C70));
        android.widget.FrameLayout fl = new android.widget.FrameLayout(act);
        if (file.isEmpty()) {
            fl.addView(Ui.avatar(act, Session.me.username, 52), new android.widget.FrameLayout.LayoutParams(Ui.dp(52), Ui.dp(52), Gravity.CENTER));
        } else {
            android.widget.ImageView iv = new android.widget.ImageView(act);
            iv.setImageDrawable(Borders.load(act, file));
            iv.setAlpha(unlocked ? 1f : 0.35f);
            fl.addView(iv, new android.widget.FrameLayout.LayoutParams(-1, -1));
        }
        c.addView(fl, new LinearLayout.LayoutParams(Ui.dp(64), Ui.dp(64)));
        c.addView(Ui.text(act, (unlocked ? "" : "🔒 ") + label, 10.5f, Color.WHITE, false));
        c.setOnClickListener(v -> {
            if (!unlocked) { Ui.toast(act, "Border ini eksklusif, minta admin untuk membukanya."); return; }
            border = file;
            refreshBorders();
            refreshPreview();
        });
        ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(Ui.dp(84), -2);
        lp.setMargins(Ui.dp(3), Ui.dp(3), Ui.dp(3), Ui.dp(3));
        c.setLayoutParams(lp);
        return c;
    }


    private void save() {
        if (saving) return;
        String n = name.getText().toString().trim();
        if (n.length() < 3 || n.length() > 20) { Ui.toast(act, "Nama 3–20 karakter."); return; }
        Map<String, Object> patch = new HashMap<>();
        patch.put("username", n);
        patch.put("bio", bio.getText().toString().trim());
        patch.put("border", border);
        saving = true;
        saveBtn.setText("Menyimpan…");
        final boolean[] answered = {false};
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable timeout = new Runnable() {
            @Override public void run() {
                if (answered[0]) return;
                saving = false;
                saveBtn.setText("Simpan");
                diagnose();
            }
        };
        h.postDelayed(timeout, 15000);
        Profiles.saveOwn(patch, newPhoto, (ok, msg) -> {
            answered[0] = true;
            h.removeCallbacks(timeout);
            saving = false;
            saveBtn.setText("Simpan");
            if (ok) {
                Ui.toast(act, "Profil tersimpan.");
                act.pop();
            } else {
                alert("Gagal menyimpan: " + msg + (msg != null && msg.contains("PERMISSION")
                        ? "\n\nPublish firestore.rules terbaru di Firebase Console dulu, lalu coba lagi." : ""));
            }
        });
    }

    /** The save did not get an answer: test whether the Firestore server is reachable at all. */
    private void diagnose() {
        Session.db.collection("users").document(Session.uid()).get(com.google.firebase.firestore.Source.SERVER)
                .addOnCompleteListener(t -> {
                    if (t.isSuccessful()) {
                        alert("Server Firebase terjangkau, tetapi penyimpanan belum dikonfirmasi. Perubahan sudah antre dan akan "
                                + "tersimpan otomatis. Jika tidak berubah setelah beberapa saat, publish firestore.rules terbaru.");
                    } else {
                        alert("Server Firebase tidak terjangkau dari jaringan ini: "
                                + (t.getException() == null ? "" : t.getException().getMessage())
                                + "\n\nCoba ganti jaringan (WiFi/data), matikan VPN/DNS khusus, lalu coba lagi.");
                    }
                });
    }

    private void alert(String msg) {
        new android.app.AlertDialog.Builder(act).setMessage(msg).setPositiveButton("OK", null).show();
    }
}
