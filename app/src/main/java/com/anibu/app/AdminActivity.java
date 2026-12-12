package com.anibu.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Staff panel. Roles: moderator (chat moderation), admin (+ users, clans, announcements),
 * superadmin (+ staff roles and device approval). Access needs a verified email, a role document
 * and an approved device.
 */
public class AdminActivity extends Activity {
    private LinearLayout body, tabRow, content;
    private String role = "";
    private final OnFailureListener fail = new OnFailureListener() {
        @Override public void onFailure(Exception e) { toast("Gagal: " + e.getMessage()); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.edgeToEdge(this);
        Session.start();
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Ui.BG);
        frame.addView(new Backdrop(this), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        frame.addView(column, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frame);
        Ui.applyInsets(column, 0, 0, 0, 0, null);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(8));
        FrameLayout back = new FrameLayout(this);
        back.setBackground(Ui.circle(0xB0211A35, 1, 0x665F4B91));
        back.addView(new IconView(this, IconView.BACK, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));
        TextView title = Ui.text(this, "Admin Panel", 22, Color.WHITE, true);
        title.setPadding(Ui.dp(12), 0, 0, 0);
        bar.addView(title);
        column.addView(bar);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(24));
        sv.addView(body);
        column.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        gate();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void info(String s) { body.addView(Rows.note(this, s)); }

    // ------------------------------------------------------------------ gate

    private void gate() {
        body.removeAllViews();
        if (!Session.available) { info("Firebase belum terhubung."); return; }
        if (!Session.loggedIn()) {
            info("Masuk dulu dengan akun staf.");
            body.addView(Rows.button(this, "Masuk", new Runnable() {
                @Override public void run() { startActivity(new Intent(AdminActivity.this, AuthActivity.class)); }
            }));
            body.addView(Rows.softButton(this, "Periksa lagi", new Runnable() {
                @Override public void run() { gate(); }
            }));
            return;
        }
        info("Memeriksa akun…");
        Session.reloadUser(new Runnable() {
            @Override public void run() {
                body.removeAllViews();
                if (!Session.emailVerified) {
                    info("Langkah 1: verifikasi email. Kirim tautan, buka di email, lalu tekan Periksa lagi.");
                    body.addView(Rows.button(AdminActivity.this, "Kirim email verifikasi", new Runnable() {
                        @Override public void run() {
                            Session.auth.getCurrentUser().sendEmailVerification().addOnCompleteListener(t ->
                                    toast(t.isSuccessful() ? "Email verifikasi dikirim." : "Gagal mengirim email."));
                        }
                    }));
                    body.addView(Rows.softButton(AdminActivity.this, "Periksa lagi", new Runnable() {
                        @Override public void run() { gate(); }
                    }));
                    return;
                }
                Session.db.collection("roles").document(Session.uid()).get().addOnCompleteListener(t -> {
                    String r = (t.isSuccessful() && t.getResult() != null && t.getResult().exists())
                            ? t.getResult().getString("role") : null;
                    body.removeAllViews();
                    if (r == null) { info("Akun ini bukan staf Anibu."); return; }
                    role = r;
                    checkDevice();
                });
            }
        });
    }

    private void checkDevice() {
        SharedPreferences sp = getSharedPreferences("anibu", MODE_PRIVATE);
        String did = sp.getString("adminDeviceId", null);
        if (did == null) {
            did = UUID.randomUUID().toString().replace("-", "");
            sp.edit().putString("adminDeviceId", did).apply();
        }
        final String id = Session.uid() + "_" + did;
        final String deviceId = did;
        final DocumentReference ref = Session.db.collection("adminDevices").document(id);
        ref.get().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) { info("Gagal memeriksa perangkat: " + t.getException().getMessage()); return; }
            if (t.getResult().exists()) {
                if (Boolean.TRUE.equals(t.getResult().getBoolean("approved"))) panel(); else pending(id);
                return;
            }
            Map<String, Object> m = new HashMap<>();
            m.put("uid", Session.uid());
            m.put("deviceId", deviceId);
            m.put("model", Build.MANUFACTURER + " " + Build.MODEL);
            m.put("platform", "android");
            m.put("approved", isSuper());
            m.put("createdAt", System.currentTimeMillis());
            m.put("email", Session.me == null ? "" : Session.me.email);
            ref.set(m).addOnCompleteListener(s -> {
                if (!s.isSuccessful()) { info("Gagal mendaftarkan perangkat: " + s.getException().getMessage()); return; }
                if (isSuper()) panel(); else pending(id);
            });
        });
    }

    private void pending(String id) {
        body.removeAllViews();
        info("Langkah 2: perangkat ini menunggu persetujuan Super Admin.\n\nKode perangkat:\n" + id);
        body.addView(Rows.softButton(this, "Periksa lagi", new Runnable() {
            @Override public void run() { gate(); }
        }));
    }

    private boolean isSuper() { return "superadmin".equals(role); }
    private boolean isAdmin() { return "admin".equals(role) || isSuper(); }

    // ----------------------------------------------------------------- panel

    private void panel() {
        body.removeAllViews();
        TextView who = Ui.text(this, "Masuk sebagai " + (Session.me == null ? "" : Session.me.username)
                + "  •  " + roleLabel(), 12.5f, 0xFFD2C2F0, false);
        who.setPadding(0, 0, 0, Ui.dp(10));
        body.addView(who);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        tabRow = new LinearLayout(this);
        hs.addView(tabRow);
        body.addView(hs);
        Rows.gap(body, 12);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        body.addView(content);

        addTab("Dashboard");
        addTab("Chat");
        addTab("Laporan");
        if (isAdmin()) addTab("Saran");
        if (isAdmin()) { addTab("Pengguna"); addTab("Clan"); addTab("Pengumuman"); }
        if (isSuper()) addTab("Staf & Perangkat");
        open("Dashboard");
    }

    private String roleLabel() {
        return isSuper() ? "Super Admin" : isAdmin() ? "Admin" : "Moderator";
    }

    private void addTab(final String name) {
        TextView c = Rows.chip(this, name, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = Ui.dp(8);
        tabRow.addView(c, lp);
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { open(name); }
        });
    }

    private void open(String name) {
        for (int i = 0; i < tabRow.getChildCount(); i++) {
            TextView c = (TextView) tabRow.getChildAt(i);
            boolean on = c.getText().toString().equals(name);
            c.setBackground(on ? Ui.round(0xFF6A32DD, 18, 1, 0xFFB99BFF) : Ui.round(0xCC2A2144, 18, 1, 0x665B4B78));
        }
        content.removeAllViews();
        if (name.equals("Dashboard")) tabDashboard();
        else if (name.equals("Chat")) tabChat();
        else if (name.equals("Laporan")) tabInbox("reports");
        else if (name.equals("Saran")) tabInbox("suggestions");
        else if (name.equals("Pengguna")) tabUsers();
        else if (name.equals("Clan")) tabClans();
        else if (name.equals("Pengumuman")) tabNews();
        else tabStaff();
    }

    // ---------------------------------------------------------------- helpers

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(type != (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE));
        e.setHint(hint);
        e.setHintTextColor(Ui.MUTED);
        e.setTextColor(Color.WHITE);
        e.setTextSize(14);
        e.setInputType(type);
        e.setBackground(Ui.round(0xCC1E1836, 14, 1, 0x665F4B91));
        e.setPadding(Ui.dp(14), Ui.dp(11), Ui.dp(14), Ui.dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        e.setLayoutParams(lp);
        return e;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        c.setBackground(Ui.round(0xCC1E1836, 16, 1, 0x553F3458));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView mini(String label, final Runnable r) {
        TextView t = Ui.text(this, label, 12, Color.WHITE, true);
        t.setPadding(Ui.dp(12), Ui.dp(7), Ui.dp(12), Ui.dp(7));
        t.setBackground(Ui.round(0xFF4A2A9A, 14, 1, 0xFF8F5BFF));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = Ui.dp(8);
        lp.topMargin = Ui.dp(8);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
        return t;
    }

    private long num(EditText e) {
        try {
            long v = Long.parseLong(e.getText().toString().trim());
            return Math.max(0, Math.min(v, 1000000000L));
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    // -------------------------------------------------------------- dashboard

    private void tabDashboard() {
        String[][] cols = {{"users", "Pengguna"}, {"globalChat", "Pesan chat (semua)"}, {"clans", "Clan"},
                {"announcements", "Pengumuman"}, {"reports", "Laporan"}, {"suggestions", "Saran"}};
        for (final String[] c : cols) {
            final TextView row = Ui.text(this, c[1] + ": …", 15, Color.WHITE, true);
            LinearLayout card = card();
            card.addView(row);
            content.addView(card);
            Session.db.collection(c[0]).count().get(AggregateSource.SERVER).addOnCompleteListener(t ->
                    row.setText(c[1] + ": " + (t.isSuccessful() ? String.valueOf(t.getResult().getCount()) : "tidak bisa dihitung")));
        }
    }

    // ------------------------------------------------------------------- chat

    private void tabChat() {
        content.addView(Rows.note(this, "40 pesan terbaru. Hapus pesan yang melanggar atau blokir pengirimnya dari chat."));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        Session.db.collection("globalChat").orderBy("createdAt", Query.Direction.DESCENDING).limit(40).get()
                .addOnCompleteListener(t -> {
                    if (!t.isSuccessful()) { list.addView(Rows.note(this, "Gagal: " + t.getException().getMessage())); return; }
                    for (final DocumentSnapshot d : t.getResult().getDocuments()) {
                        final LinearLayout c = card();
                        String name = d.getString("name") == null ? "?" : d.getString("name");
                        c.addView(Ui.text(this, name, 13, 0xFFB48CFF, true));
                        c.addView(Ui.text(this, d.getString("text") == null ? "" : d.getString("text"), 14, Color.WHITE, false));
                        LinearLayout actions = new LinearLayout(this);
                        actions.addView(mini("Hapus", new Runnable() {
                            @Override public void run() {
                                d.getReference().delete().addOnSuccessListener(v -> { list.removeView(c); toast("Pesan dihapus."); })
                                        .addOnFailureListener(fail);
                            }
                        }));
                        final String uid = d.getString("uid");
                        if (uid != null) actions.addView(mini("Blokir pengirim", new Runnable() {
                            @Override public void run() {
                                Session.db.collection("users").document(uid).update("banned", true)
                                        .addOnSuccessListener(v -> toast("Pengguna diblokir dari chat."))
                                        .addOnFailureListener(fail);
                            }
                        }));
                        c.addView(actions);
                        list.addView(c);
                    }
                    if (t.getResult().isEmpty()) list.addView(Rows.note(this, "Belum ada pesan."));
                });
    }

    // ------------------------------------------------------------------ users

    private void tabUsers() {
        final EditText q = field("ID, username (persis) atau email", InputType.TYPE_CLASS_TEXT);
        content.addView(q);
        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(Rows.button(this, "Cari pengguna", new Runnable() {
            @Override public void run() {
                String s = q.getText().toString().trim();
                if (s.isEmpty()) return;
                Query query = s.matches("\\d{1,9}") ? Session.db.collection("users").whereEqualTo("numId", Long.parseLong(s))
                        : s.contains("@") ? Session.db.collection("users").whereEqualTo("email", s)
                        : Session.db.collection("users").whereEqualTo("username", s);
                query.limit(5).get().addOnCompleteListener(t -> {
                    results.removeAllViews();
                    if (!t.isSuccessful()) { results.addView(Rows.note(AdminActivity.this, "Gagal: " + t.getException().getMessage())); return; }
                    if (t.getResult().isEmpty()) { results.addView(Rows.note(AdminActivity.this, "Tidak ditemukan.")); return; }
                    for (DocumentSnapshot d : t.getResult().getDocuments()) results.addView(userCard(d));
                });
            }
        }));
        content.addView(results);
    }

    private View userCard(DocumentSnapshot d) {
        final DocumentReference ref = d.getReference();
        LinearLayout c = card();
        c.addView(Ui.text(this, d.getString("username") + "  •  " + d.getString("email"), 14, Color.WHITE, true));
        c.addView(Ui.text(this, "ID: " + (d.getLong("numId") == null ? "—" : d.getLong("numId")) + "   •   uid: " + d.getId(), 10.5f, Ui.MUTED, false));
        boolean verified = Boolean.TRUE.equals(d.getBoolean("verified"));
        boolean banned = Boolean.TRUE.equals(d.getBoolean("banned"));
        c.addView(Ui.text(this, "Centang: " + (verified ? "ya" : "tidak") + "  •  Diblokir chat: " + (banned ? "ya" : "tidak"),
                12, 0xFFD2C2F0, false));
        LinearLayout row = new LinearLayout(this);
        final boolean newBanned = !banned;
        row.addView(mini(banned ? "Buka blokir" : "Blokir chat", new Runnable() {
            @Override public void run() {
                ref.update("banned", newBanned).addOnSuccessListener(v -> toast("Tersimpan. Cari lagi untuk memuat ulang."))
                        .addOnFailureListener(fail);
            }
        }));
        if (isAdmin()) {
            final boolean newVerified = !verified;
            row.addView(mini(verified ? "Cabut centang" : "Beri centang", new Runnable() {
                @Override public void run() {
                    updateWithMirror(ref, "verified", newVerified).addOnSuccessListener(v -> toast("Tersimpan."))
                            .addOnFailureListener(fail);
                }
            }));
        }
        c.addView(row);
        if (isAdmin()) {
            List<String> owned = new ArrayList<>();
            Object ob = d.get("ownedBorders");
            if (ob instanceof List) for (Object o : (List<?>) ob) owned.add(String.valueOf(o));
            final EditText borders = field("Border eksklusif (nama file, pisah koma)", InputType.TYPE_CLASS_TEXT);
            borders.setText(android.text.TextUtils.join(", ", owned));
            c.addView(borders);
            c.addView(mini("Simpan border", new Runnable() {
                @Override public void run() {
                    List<String> out = new ArrayList<>();
                    for (String x : borders.getText().toString().split(",")) {
                        x = x.trim();
                        if (!x.isEmpty() && !out.contains(x)) out.add(x);
                    }
                    ref.update("ownedBorders", out).addOnSuccessListener(v -> toast("Tersimpan.")).addOnFailureListener(fail);
                }
            }));
            final EditText clan = field("Tag clan (kosongkan untuk melepas)", InputType.TYPE_CLASS_TEXT);
            clan.setText(d.getString("clanTag"));
            c.addView(clan);
            c.addView(mini("Simpan clan", new Runnable() {
                @Override public void run() {
                    String tag = clan.getText().toString().trim().toUpperCase();
                    updateWithMirror(ref, "clanTag", tag).addOnSuccessListener(v -> toast("Tersimpan.")).addOnFailureListener(fail);
                }
            }));
            for (final String[] f : new String[][]{{"exp", "EXP"}, {"anicoin", "Anicoin"}, {"points", "Collection Point"}}) {
                Long cur = d.getLong(f[0]);
                final EditText e = field(f[1], InputType.TYPE_CLASS_NUMBER);
                e.setText(String.valueOf(cur == null ? 0 : cur));
                c.addView(e);
                c.addView(mini("Set " + f[1], new Runnable() {
                    @Override public void run() {
                        long v = num(e);
                        if (v < 0) { toast("Isi angka yang valid."); return; }
                        ref.update(f[0], v).addOnSuccessListener(x -> toast("Tersimpan.")).addOnFailureListener(fail);
                    }
                }));
            }
        }
        return c;
    }

    /** Writes users/{uid} and, when it exists, the public profile mirror in the same batch (rules compare them). */
    private com.google.android.gms.tasks.Task<Void> updateWithMirror(final DocumentReference ref, final String field, final Object value) {
        final com.google.android.gms.tasks.TaskCompletionSource<Void> src = new com.google.android.gms.tasks.TaskCompletionSource<>();
        final DocumentReference prof = Session.db.collection("profiles").document(ref.getId());
        prof.get().addOnCompleteListener(t -> {
            com.google.firebase.firestore.WriteBatch b = Session.db.batch();
            b.update(ref, field, value);
            if (t.isSuccessful() && t.getResult().exists()) {
                Map<String, Object> m = new HashMap<>();
                m.put(field, value);
                b.set(prof, m, com.google.firebase.firestore.SetOptions.merge());
            }
            b.commit().addOnCompleteListener(x -> {
                if (x.isSuccessful()) src.setResult(null);
                else src.setException(x.getException() == null ? new Exception("gagal") : x.getException());
            });
        });
        return src.getTask();
    }

    // -------------------------------------------------- reports + suggestions

    private void tabInbox(final String coll) {
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        loadInbox(coll, list);
    }

    private void loadInbox(final String coll, final LinearLayout list) {
        list.removeAllViews();
        Session.db.collection(coll).orderBy("createdAt", Query.Direction.DESCENDING).limit(50).get().addOnCompleteListener(t -> {
            list.removeAllViews();
            if (!t.isSuccessful()) { list.addView(Rows.note(this, "Gagal memuat: " + t.getException().getMessage())); return; }
            if (t.getResult().isEmpty()) { list.addView(Rows.note(this, "Belum ada masuk.")); return; }
            for (final DocumentSnapshot d : t.getResult().getDocuments()) {
                final boolean done = "done".equals(d.getString("status"));
                LinearLayout c = card();
                boolean rep = coll.equals("reports");
                c.addView(Ui.text(this, (rep ? "[" + d.getString("type") + "] " : "") + d.getString("name")
                        + (done ? "  ✓ selesai" : ""), 13.5f, Color.WHITE, true));
                if (rep) {
                    c.addView(Ui.text(this, "Yang dilaporkan: " + d.getString("target"), 12.5f, 0xFFD2C8E4, false));
                    c.addView(Ui.text(this, "Alasan: " + d.getString("reason"), 12.5f, 0xFFD2C8E4, false));
                } else {
                    c.addView(Ui.text(this, d.getString("text"), 12.5f, 0xFFD2C8E4, false));
                }
                LinearLayout r = new LinearLayout(this);
                r.addView(mini(done ? "Buka lagi" : "Tandai selesai", new Runnable() {
                    @Override public void run() {
                        d.getReference().update("status", done ? "open" : "done")
                                .addOnSuccessListener(v -> loadInbox(coll, list)).addOnFailureListener(fail);
                    }
                }));
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        d.getReference().delete().addOnSuccessListener(v -> loadInbox(coll, list)).addOnFailureListener(fail);
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }

    // ------------------------------------------------------------------ clans

    private void tabClans() {
        final EditText name = field("Nama clan", InputType.TYPE_CLASS_TEXT);
        final EditText tag = field("Tag (2–6 huruf/angka)", InputType.TYPE_CLASS_TEXT);
        final EditText level = field("Level", InputType.TYPE_CLASS_NUMBER);
        final EditText points = field("Poin", InputType.TYPE_CLASS_NUMBER);
        content.addView(name);
        content.addView(tag);
        content.addView(level);
        content.addView(points);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(Rows.button(this, "Simpan clan (tag sama = perbarui)", new Runnable() {
            @Override public void run() {
                String n = name.getText().toString().trim();
                String tg = tag.getText().toString().trim().toUpperCase();
                long lv = num(level), pt = num(points);
                if (n.isEmpty() || !tg.matches("[A-Z0-9]{2,6}") || lv < 0 || pt < 0) {
                    toast("Lengkapi nama, tag (2–6 huruf/angka), level, dan poin.");
                    return;
                }
                Map<String, Object> m = new HashMap<>();
                m.put("name", n);
                m.put("tag", tg);
                m.put("level", lv);
                m.put("points", pt);
                Session.db.collection("clans").document(tg.toLowerCase()).set(m, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener(v -> { toast("Clan tersimpan."); loadClans(list); })
                        .addOnFailureListener(fail);
            }
        }));
        content.addView(list);
        loadClans(list);
    }

    private void loadClans(final LinearLayout list) {
        list.removeAllViews();
        Session.db.collection("clans").orderBy("points", Query.Direction.DESCENDING).limit(50).get().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) return;
            for (final DocumentSnapshot d : t.getResult().getDocuments()) {
                LinearLayout c = card();
                Long lv = d.getLong("level"), pt = d.getLong("points");
                c.addView(Ui.text(this, d.getString("name") + "  [" + d.getString("tag") + "]", 14, Color.WHITE, true));
                c.addView(Ui.text(this, "Lv. " + lv + "  •  " + pt + " poin", 12, Ui.MUTED, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        d.getReference().delete().addOnSuccessListener(v -> loadClans(list)).addOnFailureListener(fail);
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }

    // ---------------------------------------------------------- announcements

    private void tabNews() {
        final EditText title = field("Judul (maks 80)", InputType.TYPE_CLASS_TEXT);
        final EditText text = field("Isi pengumuman (maks 500)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        text.setMinLines(3);
        content.addView(title);
        content.addView(text);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(Rows.button(this, "Kirim pengumuman", new Runnable() {
            @Override public void run() {
                String t1 = title.getText().toString().trim(), b = text.getText().toString().trim();
                if (t1.isEmpty() || b.isEmpty() || t1.length() > 80 || b.length() > 500) {
                    toast("Isi judul (maks 80) dan isi pengumuman (maks 500).");
                    return;
                }
                Map<String, Object> m = new HashMap<>();
                m.put("title", t1);
                m.put("body", b);
                m.put("by", Session.uid());
                m.put("createdAt", FieldValue.serverTimestamp());
                Session.db.collection("announcements").add(m).addOnSuccessListener(v -> {
                    toast("Pengumuman terkirim.");
                    title.setText("");
                    text.setText("");
                    loadNews(list);
                }).addOnFailureListener(fail);
            }
        }));
        content.addView(list);
        loadNews(list);
    }

    private void loadNews(final LinearLayout list) {
        list.removeAllViews();
        Session.db.collection("announcements").orderBy("createdAt", Query.Direction.DESCENDING).limit(20).get().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) return;
            for (final DocumentSnapshot d : t.getResult().getDocuments()) {
                LinearLayout c = card();
                c.addView(Ui.text(this, d.getString("title"), 14, Color.WHITE, true));
                c.addView(Ui.text(this, d.getString("body"), 12.5f, 0xFFD2C8E4, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        d.getReference().delete().addOnSuccessListener(v -> loadNews(list)).addOnFailureListener(fail);
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }

    // ------------------------------------------------------------------ staff

    private void tabStaff() {
        content.addView(Ui.text(this, "Tambah / ubah staf", 16, Color.WHITE, true));
        Rows.gap(content, 8);
        final EditText mail = field("Email pengguna (harus sudah terdaftar)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        content.addView(mail);
        final String[] sel = {"moderator"};
        final LinearLayout chips = new LinearLayout(this);
        content.addView(chips);
        final String[] roles = {"moderator", "admin", "superadmin"};
        final Runnable[] paint = new Runnable[1];
        paint[0] = new Runnable() {
            @Override public void run() {
                chips.removeAllViews();
                for (final String r : roles) {
                    TextView c = Rows.chip(AdminActivity.this, r, r.equals(sel[0]));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                    lp.rightMargin = Ui.dp(8);
                    chips.addView(c, lp);
                    c.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { sel[0] = r; paint[0].run(); }
                    });
                }
            }
        };
        paint[0].run();
        final LinearLayout roleList = new LinearLayout(this);
        roleList.setOrientation(LinearLayout.VERTICAL);
        content.addView(Rows.button(this, "Simpan peran", new Runnable() {
            @Override public void run() {
                String e = mail.getText().toString().trim();
                if (e.isEmpty()) return;
                Session.db.collection("users").whereEqualTo("email", e).limit(1).get().addOnCompleteListener(t -> {
                    if (!t.isSuccessful() || t.getResult().isEmpty()) { toast("Pengguna dengan email itu tidak ditemukan."); return; }
                    String uid = t.getResult().getDocuments().get(0).getId();
                    Map<String, Object> m = new HashMap<>();
                    m.put("role", sel[0]);
                    m.put("email", e);
                    m.put("by", Session.uid());
                    Session.db.collection("roles").document(uid).set(m)
                            .addOnSuccessListener(v -> { toast("Peran tersimpan."); loadRoles(roleList); })
                            .addOnFailureListener(fail);
                });
            }
        }));
        content.addView(roleList);
        loadRoles(roleList);

        Rows.gap(content, 14);
        content.addView(Ui.text(this, "Perangkat staf", 16, Color.WHITE, true));
        Rows.gap(content, 8);
        final LinearLayout devList = new LinearLayout(this);
        devList.setOrientation(LinearLayout.VERTICAL);
        content.addView(devList);
        loadDevices(devList);
    }

    private void loadRoles(final LinearLayout list) {
        list.removeAllViews();
        Session.db.collection("roles").get().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) return;
            for (final DocumentSnapshot d : t.getResult().getDocuments()) {
                LinearLayout c = card();
                String e = d.getString("email");
                c.addView(Ui.text(this, (e == null ? d.getId() : e) + "  •  " + d.getString("role"), 13.5f, Color.WHITE, true));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini("Cabut peran", new Runnable() {
                    @Override public void run() {
                        if (d.getId().equals(Session.uid())) { toast("Kamu tidak bisa mencabut perannya sendiri."); return; }
                        d.getReference().delete().addOnSuccessListener(v -> loadRoles(list)).addOnFailureListener(fail);
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }

    private void loadDevices(final LinearLayout list) {
        list.removeAllViews();
        Session.db.collection("adminDevices").orderBy("createdAt", Query.Direction.DESCENDING).limit(50).get().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) { list.addView(Rows.note(this, "Gagal: " + t.getException().getMessage())); return; }
            for (final DocumentSnapshot d : t.getResult().getDocuments()) {
                final boolean ok = Boolean.TRUE.equals(d.getBoolean("approved"));
                LinearLayout c = card();
                c.addView(Ui.text(this, d.getString("email") + "  •  " + d.getString("platform"), 13.5f, Color.WHITE, true));
                c.addView(Ui.text(this, d.getString("model") + "  •  " + (ok ? "disetujui" : "MENUNGGU"), 12, ok ? 0xFF7BE0A0 : 0xFFFFC857, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini(ok ? "Cabut" : "Setujui", new Runnable() {
                    @Override public void run() {
                        d.getReference().update("approved", !ok).addOnSuccessListener(v -> loadDevices(list)).addOnFailureListener(fail);
                    }
                }));
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        d.getReference().delete().addOnSuccessListener(v -> loadDevices(list)).addOnFailureListener(fail);
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }
}
