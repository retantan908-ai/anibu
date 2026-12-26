package com.anibu.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONObject;

/** Profile menu, account privacy settings and NexaStream legal center. */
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

        section(box, "MODE & KATEGORI");
        group(box,
            row("🍥", "Mode Anime", "Kembali ke katalog anime", () -> act.showTab("explore")),
            row("🎬", "Mode Film", "Buka katalog film", () -> act.push(new FilmScreen(act))),
            row("🐉", "Donghua", "Katalog & pencarian animasi Tiongkok", () -> act.push(new DiscoveryScreen(act, "donghua"))),
            row("📚", "Komik", "Baca manga, manhwa & manhua di sini", () -> act.push(new MangaListScreen(act))));

        section(box, "KONTEN & AKTIVITAS");
        group(box,
            row("🔖", "Tersimpan", "Anime yang kamu simpan", () -> act.push(new SavedScreen(act))),
            row("📚", "Pustaka Saya", "Status tonton, favorit, riwayat & filter", () -> act.push(new LibraryScreen(act))),
            row("📊", "Statistik & Wrapped", "Total tontonan, rekomendasi, karakter favorit", () -> act.push(new StatsScreen(act))),
            row("🗓", "Jadwal Rilis", "Anime yang sedang tayang", () -> act.push(new ScheduleScreen(act))),
            row("☁", "Backup & Performa", "Sinkron antar device, bersihkan cache", () -> act.push(new SyncScreen(act))),
            row("🪙", "Poin Collection", (Session.me == null ? 0 : Session.me.points) + " poin", () -> Ui.toast(act, "Poin Collection: " + (Session.me == null ? 0 : Session.me.points))),
            row("📈", "Peringkat", "EXP, donatur, dan waktu nonton", () -> act.push(new LeaderboardScreen(act))),
            row("🎯", "Misi", "Harian & mingguan", () -> act.push(new MissionsScreen(act))));

        section(box, "PERSONALISASI");
        group(box,
            row("🔔", "Pengaturan Notifikasi", "Banner dan notifikasi HP", this::notifDialog),
            row("🎞", "Pengaturan Video", "Loncat ketuk 2x, intro/outro, resolusi, ganti server", () -> VideoPrefs.dialog(act)),
            row("🖼", "Background Chat", "Gambar latar chat dari galerimu", () -> ChatBg.dialog(act)),
            row("💬", "Custom Chat Bubble", "Warna bubble chat kamu", this::bubbleDialog),
            row("🖌", "Warna Tema", "Sekarang: " + Theme.LOOKS[Theme.look].name, () -> {
                String[] names = new String[Theme.LOOKS.length];
                for (int i = 0; i < names.length; i++) names[i] = Theme.LOOKS[i].name + (i == Theme.look ? "  ✓" : "");
                new android.app.AlertDialog.Builder(act).setTitle("Pilih warna tema").setItems(names, (d, w) -> Theme.setLook(act, w)).show();
            }),
            row("💞", "Afinitas", "Pacar, sahabat, partner nobar & teman jejak", () -> act.push(new AffinityScreen(act))),
            row("❄", "Efek Salju", Effects.snow(act) ? "Aktif · ketuk untuk mematikan" : "Mati · ketuk untuk menyalakan", () -> { Effects.set(act, "snow", !Effects.snow(act)); act.applyFx(); Ui.toast(act, Effects.snow(act) ? "Salju menyala ❄" : "Salju dimatikan"); }),
            row("✨", "Efek Sentuhan", Effects.sparks(act) ? "Aktif · percikan cahaya saat disentuh" : "Mati · ketuk untuk menyalakan", () -> { Effects.set(act, "sparks", !Effects.sparks(act)); act.applyFx(); Ui.toast(act, Effects.sparks(act) ? "Efek sentuhan menyala" : "Efek sentuhan dimatikan"); }),
            row("🌌", "Langit Animasi", Effects.sky(act) ? "Aktif · aurora & bintang berkedip" : "Mati · hemat baterai", () -> { Effects.set(act, "sky", !Effects.sky(act)); act.applyFx(); Ui.toast(act, Effects.sky(act) ? "Langit animasi menyala" : "Langit animasi dimatikan"); }),
            row("🎨", "Tema Biru (Premium)", Theme.blue ? "Aktif · ketuk untuk kembali ke tema ungu" : "Ganti tema ungu jadi tema biru", () -> {
                if (!Theme.allowed()) { Ui.toast(act, "Tema Biru khusus member Premium."); return; }
                Theme.set(act, !Theme.blue);
            }));

        section(box, "AKUN & KEAMANAN");
        group(box,
            row("👤", "Pengaturan Akun", "Profil, foto, bio", () -> act.push(new EditProfileScreen(act))),
            row("🔒", "Privasi Akun", "Sembunyikan aktivitas dari profil", () -> act.push(new PrivacyScreen(act))));

        section(box, "SPONSOR");
        group(box, row("💜", "Donatur", "Dukung NexaStream & lihat para donatur", () -> act.push(new DonorsScreen(act))));

        section(box, "LAINNYA");
        group(box,
            row("ℹ", "Credit App", "Developer, teknologi & kontributor", () -> act.push(new LegalScreen(act, LegalScreen.CREDIT))),
            row("⚖", "Policy · DMCA · Disclaimer", "Kebijakan & informasi legal NexaStream", () -> act.push(new LegalScreen(act, LegalScreen.LEGAL))),
            row("⎋", "Keluar", "Keluar dari akun", () -> new AlertDialog.Builder(act).setTitle("Keluar dari akun?")
                    .setNegativeButton("Batal", null)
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

    private void comingSoon(String category) {
        new AlertDialog.Builder(act)
                .setTitle(category)
                .setMessage("Kategori ini sudah disiapkan di menu, tetapi sumber API dan pemutarnya belum dihubungkan.")
                .setPositiveButton("Mengerti", null)
                .show();
    }

    private void notifDialog() {
        final android.content.SharedPreferences sp = act.getSharedPreferences("anibu", Context.MODE_PRIVATE);
        final boolean[] on = {notifOn(act), notifSystem(act), NotifyService.enabled(act)};
        new AlertDialog.Builder(act).setTitle("Pengaturan Notifikasi")
                .setMultiChoiceItems(new String[]{"Banner di dalam aplikasi", "Notifikasi HP (di luar aplikasi)", "Notifikasi instan (layanan latar belakang)"}, on, (d, i, c) -> on[i] = c)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> {
                    sp.edit().putBoolean("notifOn", on[0]).putBoolean("notifSys", on[1]).putBoolean("notifInstant", on[2]).apply();
                    if (on[2]) { NotifyService.start(act.getApplicationContext()); } else NotifyService.stop(act.getApplicationContext());
                    Ui.toast(act, "Tersimpan.");
                }).show();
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

/** Black-and-white manga-styled legal and credits reader. */
final class LegalScreen extends Screen {
    static final int LEGAL = 0;
    static final int CREDIT = 1;
    private final int mode;

    LegalScreen(MainActivity a, int mode) { super(a); this.mode = mode; }

    @Override View create() {
        ScrollView scroll = new ScrollView(act);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(34));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        page.addView(Rows.topBar(act, mode == CREDIT ? "Credit App" : "Legal Center", true));

        LinearLayout hero = panel();
        hero.setPadding(Ui.dp(18), Ui.dp(18), Ui.dp(18), Ui.dp(18));
        hero.setBackground(Ui.round(Color.WHITE, 4, 2, Color.BLACK));
        TextView mark = Ui.text(act, mode == CREDIT ? "NEXASTREAM / CREDITS" : "NEXASTREAM / LEGAL FILES", 12, Color.BLACK, true);
        mark.setLetterSpacing(0.15f);
        hero.addView(mark);
        TextView title = Ui.text(act, mode == CREDIT ? "THE PEOPLE\nBEHIND NEXASTREAM." : "READ BEFORE\nYOU EXPLORE.", 28, Color.BLACK, true);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        title.setPadding(0, Ui.dp(12), 0, Ui.dp(8));
        hero.addView(title);
        TextView sub = Ui.text(act, mode == CREDIT ? "A project made with curiosity, effort and a love for anime." : "Disclaimer, copyright notice, privacy and terms of use.", 13, 0xFF333333, false);
        hero.addView(sub);
        TextView stamp = Ui.text(act, "━━━━━━━━━━━━━━━━━━━━\nISSUE NO. 2026  •  NEXASTREAM EDITION", 10, Color.BLACK, true);
        stamp.setPadding(0, Ui.dp(14), 0, 0);
        hero.addView(stamp);
        page.addView(hero);

        if (mode == CREDIT) {
            addSection(page, "01", "PROJECT DEVELOPER",
                    "Founder & Lead Developer: Repan.\n\nNexaStream is developed through a continuous process of planning, interface design, programming, testing, debugging and improvement. Every feature is built with the goal of making the application easier and more comfortable to use.");
            addSection(page, "02", "TECHNOLOGY & TOOLS",
                    "The project may use Android development tools, Java, Kotlin, REST API, Firebase, Node.js, cloud hosting, open-source libraries and other technologies. Credit belongs to the respective creators and maintainers of each tool and library actually used by the project.");
            addSection(page, "03", "CONTENT & RIGHTS HOLDERS",
                    "Anime titles, characters, artwork, posters, music, trademarks and other third-party materials belong to their respective owners. NexaStream does not claim ownership of materials created by studios, authors, artists, publishers or distributors.");
            addSection(page, "04", "COMMUNITY",
                    "Special thanks to everyone who tests the application, reports bugs, shares feedback, supports development and helps the NexaStream community grow. Your feedback helps us identify issues and improve the experience.");
            addSection(page, "05", "A FINAL NOTE",
                    "Built with passion. Developed with dedication. Made for anime lovers. Thank you for being part of the journey.");
        } else {
            addSection(page, "01", "DISCLAIMER",
                    "NexaStream provides application features and anime-related discovery information. Catalog details such as titles, descriptions, posters, genres, episode information and availability may be supplied by third-party services. We work to keep information useful, but do not guarantee that every item is complete, accurate or continuously available.\n\nThird-party websites, APIs, embeds and media services operate independently. Their availability, content, privacy practices and terms may change without notice. NexaStream does not control those services.\n\nNothing in this notice is intended to exclude responsibility where exclusion is not permitted by applicable law. Please use the application responsibly and contact us when you identify a concern.");
            addSection(page, "02", "DMCA & COPYRIGHT",
                    "NexaStream respects copyright and intellectual property rights. Anime, artwork, characters, logos, music and other protected works remain the property of their respective rights holders.\n\nIf you are a rights holder or an authorized representative and believe that material accessible through NexaStream infringes your rights, email us with the subject COPYRIGHT / DMCA REQUEST. Include your name and authority, contact details, identification of the protected work, the exact URL or in-app location of the reported material, an explanation of the claim, and a statement that the information is accurate and submitted in good faith.\n\nWe will review sufficiently detailed notices and, where appropriate and within our control, restrict or remove the relevant reference or access. If material is hosted by an external provider, removal from NexaStream may not remove it from that provider. We may request clarification for incomplete notices. Knowingly false or misleading claims may have legal consequences.");
            addSection(page, "03", "PRIVACY POLICY",
                    "Depending on the features you use, NexaStream may process account details such as display name and email address, profile preferences, saved items, viewing-related activity, chat or community information, and technical or diagnostic data. The exact data depends on the features enabled and the services connected to the application.\n\nData may be used to authenticate accounts, operate application features, save preferences, maintain community functions, troubleshoot errors, protect the service and respond to support requests. Data may be processed by infrastructure providers such as authentication, database, hosting and API services when required to operate the application.\n\nWe do not sell personal information. We may disclose information when required by law or when reasonably necessary to protect users, the service or the rights of others. Third-party providers have their own privacy policies and practices.\n\nUsers may contact us to ask about personal information, request correction or deletion where applicable, or raise a privacy concern. We use reasonable safeguards, but no electronic system can be guaranteed completely secure. Retention depends on the feature, operational needs and legal requirements.");
            addSection(page, "04", "TERMS OF SERVICE",
                    "Use NexaStream lawfully and respectfully. Do not attempt to disrupt the application, bypass access controls, exploit vulnerabilities, access another person's account without permission, abuse community features, or use the service in a way that harms other users or infrastructure.\n\nWe may modify, suspend or discontinue features for maintenance, security, technical or operational reasons. Access may be restricted when there is a reasonable basis to believe that these terms or applicable law have been violated. These terms do not remove rights that users have under applicable law.");
            addSection(page, "05", "THIRD-PARTY SERVICES",
                    "The application may interact with external APIs, websites, media providers, hosting platforms and other services. Those services are not controlled by NexaStream. Their content, uptime, security and policies are their own responsibility. A link or integration does not mean that NexaStream endorses every statement or item available through that service.");
            addSection(page, "06", "CONTACT & REQUESTS",
                    "For general support, privacy questions, copyright complaints or other legal notices, contact the developer using the email below. Please describe the issue clearly and include relevant links or screenshots where appropriate. We may need additional information to verify a request.");
        }

        LinearLayout contact = panel();
        contact.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(16));
        contact.setBackground(Ui.round(0xFF101010, 4, 1.5f, Color.WHITE));
        TextView kicker = Ui.text(act, "CONTACT / DEVELOPER", 11, 0xFFBDBDBD, true);
        kicker.setLetterSpacing(0.12f);
        contact.addView(kicker);
        TextView name = Ui.text(act, "REPAN", 22, Color.WHITE, true);
        name.setPadding(0, Ui.dp(6), 0, Ui.dp(2));
        contact.addView(name);
        contact.addView(Ui.text(act, "retantan908@gmail.com", 14, 0xFFE0E0E0, false));
        TextView email = Ui.text(act, "✉  SEND EMAIL", 12, Color.BLACK, true);
        email.setGravity(Gravity.CENTER);
        email.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        email.setBackground(Ui.round(Color.WHITE, 3, 1, Color.WHITE));
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = Ui.dp(14);
        contact.addView(email, ep);
        email.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:retantan908@gmail.com"));
            intent.putExtra(Intent.EXTRA_SUBJECT, mode == CREDIT ? "NexaStream feedback" : "NexaStream support / legal request");
            try { act.startActivity(intent); } catch (Exception e) { Ui.toast(act, "Tidak ada aplikasi email yang tersedia."); }
        });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = Ui.dp(14);
        page.addView(contact, cp);

        TextView footer = Ui.text(act, "NEXASTREAM  •  DEVELOPED BY REPAN\n© 2026 NEXASTREAM. ALL RIGHTS RESERVED.\nLAST UPDATED: 15 DECEMBER 2026", 10, Ui.MUTED, true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(20), 0, 0);
        page.addView(footer);
        return scroll;
    }

    private LinearLayout panel() {
        LinearLayout p = new LinearLayout(act);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackground(Ui.round(0xFF111111, 4, 1, 0xFF777777));
        return p;
    }

    private void addSection(LinearLayout parent, String number, String heading, String body) {
        LinearLayout card = panel();
        card.setPadding(Ui.dp(15), Ui.dp(15), Ui.dp(15), Ui.dp(16));
        TextView no = Ui.text(act, "MANGA FILE  /  " + number, 10, 0xFFBDBDBD, true);
        no.setLetterSpacing(0.12f);
        card.addView(no);
        TextView title = Ui.text(act, heading, 17, Color.WHITE, true);
        title.setPadding(0, Ui.dp(7), 0, Ui.dp(9));
        card.addView(title);
        TextView text = Ui.text(act, body, 13, 0xFFE0E0E0, false);
        text.setLineSpacing(Ui.dp(3), 1.04f);
        text.setTextIsSelectable(true);
        card.addView(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(12);
        parent.addView(card, lp);
    }
}

/** Account visibility preferences. */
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
