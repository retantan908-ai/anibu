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

/** Profile tab: sign in/up for guests; stats, bio, email verification, admin entry and logout otherwise. */
final class ProfileScreen extends Screen {
    private LinearLayout box;

    ProfileScreen(MainActivity a) { super(a); }

    private final Runnable onSession = new Runnable() { @Override public void run() { render(); } };

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Profil", false));
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(box);
        return sv;
    }

    private void render() {
        if (box == null) return;
        box.removeAllViews();
        if (!Session.available) {
            box.addView(Rows.note(act, "Firebase belum terhubung, jadi akun belum bisa dipakai."));
            return;
        }
        if (!Session.loggedIn() || Session.me == null) {
            LinearLayout card = new LinearLayout(act);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(Ui.dp(20), Ui.dp(24), Ui.dp(20), Ui.dp(20));
            card.setBackground(Ui.round(0xD9211A35, 22, 1, Ui.STROKE));
            card.addView(new ProfileAvatarView(act), new LinearLayout.LayoutParams(Ui.dp(84), Ui.dp(84)));
            TextView t = Ui.text(act, "Selamat datang di Anibu", 19, Color.WHITE, true);
            t.setPadding(0, Ui.dp(14), 0, Ui.dp(4));
            card.addView(t);
            TextView s = Ui.text(act, "Masuk atau daftar untuk membuat profil, ikut Global Chat, dan bergabung dengan komunitas.",
                    13, Ui.MUTED, false);
            s.setGravity(Gravity.CENTER);
            s.setPadding(0, 0, 0, Ui.dp(16));
            card.addView(s);
            card.addView(Rows.button(act, "Masuk / Daftar", new Runnable() {
                @Override public void run() { act.openLogin(); }
            }));
            box.addView(card);
            return;
        }

        final Session.Profile p = Session.me;
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(16));
        card.setBackground(Ui.round(0xD9211A35, 22, 1, Ui.STROKE));
        LinearLayout top = new LinearLayout(act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.avatar(act, p.username, 64), new LinearLayout.LayoutParams(Ui.dp(64), Ui.dp(64)));
        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(14), 0, 0, 0);
        LinearLayout nameRow = new LinearLayout(act);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.addView(Ui.text(act, p.username, 20, Color.WHITE, true));
        if (p.verified) {
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(Ui.dp(18), Ui.dp(18));
            vp.leftMargin = Ui.dp(6);
            nameRow.addView(new IconView(act, IconView.CHECK, Color.WHITE), vp);
        }
        info.addView(nameRow);
        String sub = "Lv. " + p.level() + (p.clanTag.isEmpty() ? "" : "  •  " + p.clanTag);
        info.addView(Ui.text(act, sub, 13, 0xFFD2C2F0, false));
        TextView mail = Ui.text(act, p.email, 11.5f, Ui.MUTED, false);
        mail.setPadding(0, Ui.dp(3), 0, 0);
        info.addView(mail);
        top.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(top);

        LinearLayout stats = new LinearLayout(act);
        stats.addView(stat("EXP", p.exp), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(stat("Anicoin", p.anicoin), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(stat("Collection", p.points), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(14);
        card.addView(stats, sp);
        box.addView(card);
        Rows.gap(box, 14);

        if (!Session.emailVerified) {
            box.addView(Rows.note(act, "Emailmu belum diverifikasi. Ketuk tombol di bawah untuk mengirim tautan verifikasi, "
                    + "lalu buka tautannya dan kembali ke sini."));
            box.addView(Rows.softButton(act, "Kirim email verifikasi", new Runnable() {
                @Override public void run() {
                    Session.auth.getCurrentUser().sendEmailVerification().addOnCompleteListener(t ->
                            Ui.toast(act, t.isSuccessful() ? "Email verifikasi dikirim." : "Gagal mengirim email."));
                }
            }));
            box.addView(Rows.softButton(act, "Saya sudah verifikasi", new Runnable() {
                @Override public void run() {
                    Session.reloadUser(new Runnable() {
                        @Override public void run() {
                            Ui.toast(act, Session.emailVerified ? "Email terverifikasi." : "Belum terverifikasi.");
                        }
                    });
                }
            }));
        }

        TextView bioTitle = Ui.text(act, "Bio", 16, Color.WHITE, true);
        bioTitle.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
        box.addView(bioTitle);
        final EditText bio = new EditText(act);
        bio.setText(p.bio);
        bio.setHint("Tulis bio singkatmu…");
        bio.setHintTextColor(Ui.MUTED);
        bio.setTextColor(Color.WHITE);
        bio.setTextSize(14);
        bio.setSingleLine(true);
        bio.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});
        bio.setBackground(Ui.round(0xCC1E1836, 14, 1, 0x665F4B91));
        bio.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        box.addView(bio, new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(box, 8);
        box.addView(Rows.button(act, "Simpan bio", new Runnable() {
            @Override public void run() {
                Map<String, Object> m = new HashMap<>();
                m.put("bio", bio.getText().toString().trim());
                Session.db.collection("users").document(p.uid).update(m).addOnCompleteListener(t ->
                        Ui.toast(act, t.isSuccessful() ? "Bio tersimpan." : "Gagal menyimpan bio."));
            }
        }));
        if (Session.isStaff()) {
            box.addView(Rows.softButton(act, "Buka Admin Panel", new Runnable() {
                @Override public void run() { act.startActivity(new android.content.Intent(act, AdminActivity.class)); }
            }));
        }
        box.addView(Rows.softButton(act, "Keluar", new Runnable() {
            @Override public void run() { Session.auth.signOut(); Ui.toast(act, "Kamu sudah keluar."); }
        }));
    }

    private View stat(String label, long v) {
        LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(6), Ui.dp(10), Ui.dp(6), Ui.dp(10));
        b.setBackground(Ui.round(0x66302447, 14, 1, 0x554F3C70));
        b.addView(Ui.text(act, Ui.compact(v), 18, Color.WHITE, true));
        b.addView(Ui.text(act, label, 11, 0xFFE3D5FF, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(Ui.dp(3), 0, Ui.dp(3), 0);
        b.setLayoutParams(lp);
        return b;
    }

    @Override void onShow() {
        Session.listen(onSession);
        render();
    }

    @Override void onHide() { Session.unlisten(onSession); }
}
