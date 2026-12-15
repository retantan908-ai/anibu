package com.anibu.app;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONObject;

/** The three-line menu of the profile: shortcuts, personalisation, privacy, sponsor and legal. */
final class ProfileMenuScreen extends Screen {
    ProfileMenuScreen(MainActivity a) { super(a); }

    static boolean notifOn(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE).getBoolean("notifOn", true); }
    static boolean notifSystem(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE).getBoolean("notifSys", true); }
    static int bubbleColor(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE).getInt("bubbleColor", 0xE0404040); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Menu", true));
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(box);

        section(box, "KONTEN & AKTIVITAS");
        group(box,
            row("🔖", "Tersimpan", "Anime yang kamu simpan", () -> act.push(new SavedScreen(act))),
            row("🪙", "Poin Collection", (Session.me == null ? 0 : Session.me.points) + " poin", () -> Ui.toast(act, "Poin Collection: " + (Session.me == null ? 0 : Session.me.points))),
            row("📈", "Peringkat", "EXP, donatur, dan waktu nonton", () -> act.push(new LeaderboardScreen(act))),
            row("🎯", "Misi", "Harian & mingguan", () -> act.push(new MissionsScreen(act))));

        section(box, "PERSONALISASI");
        group(box,
            row("🔔", "Pengaturan Notifikasi", "Banner dan notifikasi HP", this::notifDialog),
            row("💬", "Custom Chat Bubble", "Warna bubble chat kamu", this::bubbleDialog));

        section(box, "AKUN & KEAMANAN");
        group(box,
            row("👤", "Pengaturan Akun", "Profil, foto, bio", () -> act.push(new EditProfileScreen(act))),
            row("🔒", "Privasi", "Sembunyikan komentar, tontonan, clan, pangkat", () -> act.push(new PrivacyScreen(act))));

        section(box, "SPONSOR");
        group(box, row("💜", "Donatur", "Dukung Anibu & lihat para donatur", () -> act.push(new DonorsScreen(act))));

        section(box, "LAINNYA");
        group(box,
            row("ℹ", "Credit App", "Kontributor & pihak terkait", () -> info("Credit App", "Anibu dibuat oleh tim Anibu.\nKatalog anime berasal dari API pihak ketiga.\nTerima kasih untuk semua donatur dan anggota komunitas!")),
            row("⚖", "Policy · DMCA · Disclaimer", "Kebijakan & informasi legal", () -> info("Policy · DMCA · Disclaimer", "Anibu tidak menyimpan atau meng-host video apa pun; semua konten berasal dari sumber pihak ketiga. Jika kamu pemilik hak cipta dan ingin konten dihapus, hubungi admin lewat menu Kirim saran. Dengan memakai aplikasi ini kamu setuju mematuhi aturan komunitas.")),
            row("⎋", "Keluar", "Keluar dari akun", () -> new AlertDialog.Builder(act).setTitle("Keluar dari akun?").setNegativeButton("Batal", null)
                    .setPositiveButton("Keluar", (d, w) -> { Session.logout(); Ui.toast(act, "Kamu sudah keluar."); act.onBackPressed(); }).show()));
        return sv;
    }

    private void section(LinearLayout box, String t) {
        TextView h = Ui.text(act, t, 12, Ui.MUTED, true);
        h.setLetterSpacing(0.12f);
        h.setPadding(Ui.dp(2), Ui.dp(16), 0, Ui.dp(8));
        box.addView(h);
    }

    private void group(LinearLayout box, View... rows) {
        LinearLayout g = new LinearLayout(act);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(Ui.glass(8, false));
        for (View r : rows) g.addView(r);
        box.addView(g);
    }

    private View row(String icon, String title, String sub, final Runnable click) {
        LinearLayout r = new LinearLayout(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        TextView ic = Ui.text(act, icon, 20, Color.WHITE, true);
        ic.setGravity(Gravity.CENTER);
        r.addView(ic, new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, 0, 0);
        tx.addView(Ui.text(act, title, 15, Color.WHITE, true));
        tx.addView(Ui.text(act, sub, 12, Ui.MUTED, false));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(Ui.text(act, "›", 22, Ui.MUTED, true));
        r.setOnClickListener(v -> click.run());
        return r;
    }

    private void info(String t, String m) { new AlertDialog.Builder(act).setTitle(t).setMessage(m).setPositiveButton("OK", null).show(); }

    private void notifDialog() {
        final android.content.SharedPreferences sp = act.getSharedPreferences("anibu", Context.MODE_PRIVATE);
        final boolean[] on = {notifOn(act), notifSystem(act)};
        new AlertDialog.Builder(act).setTitle("Pengaturan Notifikasi")
                .setMultiChoiceItems(new String[]{"Banner di dalam aplikasi", "Notifikasi HP (di luar aplikasi)"}, on, (d, i, c) -> on[i] = c)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> { sp.edit().putBoolean("notifOn", on[0]).putBoolean("notifSys", on[1]).apply(); Ui.toast(act, "Tersimpan."); }).show();
    }

    private void bubbleDialog() {
        final String[] names = {"Abu-abu (bawaan)", "Putih", "Biru", "Hijau", "Merah", "Ungu", "Emas"};
        final int[] cols = {0xE0404040, 0xE0E8E8E8, 0xE02B5FB8, 0xE02A8A4A, 0xE0B03030, 0xE07A3FC0, 0xE0B8901E};
        new AlertDialog.Builder(act).setTitle("Warna bubble chat kamu").setItems(names, (d, i) -> {
            act.getSharedPreferences("anibu", Context.MODE_PRIVATE).edit().putInt("bubbleColor", cols[i]).apply();
            Ui.toast(act, "Warna disimpan. Buka ulang chat untuk melihatnya.");
        }).show();
    }
}

/** Switches to hide parts of your profile from other people. */
final class PrivacyScreen extends Screen {
    PrivacyScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Privasi", true));
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(20));
        col.addView(box);
        box.addView(Rows.note(act, "Yang dimatikan tidak bisa dilihat orang lain di profilmu. Admin tetap bisa melihat."));
        final String[] keys = {"comments", "watched", "saved", "clan", "rank"};
        final String[] labels = {"Sembunyikan komentar", "Sembunyikan anime yang ditonton", "Sembunyikan anime yang disimpan", "Sembunyikan clan", "Sembunyikan pangkat"};
        Net.get("/me", (res, err) -> {
            JSONObject me = res == null ? null : res.optJSONObject("user");
            JSONObject hide = me == null ? new JSONObject() : me.optJSONObject("hide");
            if (hide == null) hide = new JSONObject();
            for (int i = 0; i < keys.length; i++) {
                final String k = keys[i];
                Switch sw = new Switch(act);
                sw.setText(labels[i]);
                sw.setTextColor(Color.WHITE);
                sw.setTextSize(15);
                sw.setTypeface(Typeface.DEFAULT_BOLD);
                sw.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
                sw.setBackground(Ui.glass(6, false));
                sw.setChecked(hide.optBoolean(k));
                sw.setOnCheckedChangeListener((b, on) -> {
                    try { Net.put("/me", new JSONObject().put("hide", new JSONObject().put(k, on)), (r2, e2) -> { if (e2 != null) Ui.toast(act, e2); }); } catch (Exception ignored) { }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = Ui.dp(10);
                box.addView(sw, lp);
            }
        });
        return sv;
    }
}
