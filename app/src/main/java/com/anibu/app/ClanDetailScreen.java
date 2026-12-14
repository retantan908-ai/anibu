package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** One clan: level, donate with Anicoin, members, clan chat, and owner tools. */
final class ClanDetailScreen extends Screen {
    private final String tag;
    private LinearLayout box;
    private long renamePrice = 300;
    private int myRank;
    private boolean canBlacklist;

    ClanDetailScreen(MainActivity a, String tag) { super(a); this.tag = tag; }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(20));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Detail Clan", true));
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(box);
        box.addView(Rows.note(act, "Memuat clan…"));
        load();
        return sv;
    }

    @Override void onShow() { if (box != null && box.getChildCount() > 0) load(); }

    private void load() {
        Net.get("/clans/" + tag, (res, err) -> {
            if (box == null) return;
            if (err != null || res == null || res.optJSONObject("clan") == null) {
                box.removeAllViews();
                box.addView(Rows.note(act, "Clan gagal dimuat: " + err));
                return;
            }
            renamePrice = res.optLong("renamePrice", 300);
            render(res.optJSONObject("clan"), res.optJSONArray("members"));
        });
    }

    private void render(final JSONObject c, JSONArray members) {
        box.removeAllViews();
        final boolean mine = Session.me != null && tag.equalsIgnoreCase(Session.me.clanTag);
        final boolean owner = mine && c.optString("ownerUid").equals(Session.uid());
        myRank = 0;
        canBlacklist = false;
        org.json.JSONArray mp = c.optJSONArray("myPerms");
        for (int i = 0; mp != null && i < mp.length(); i++) if ("blacklist".equals(mp.optString(i))) canBlacklist = true;
        for (int i = 0; members != null && i < members.length(); i++) {
            JSONObject mm = members.optJSONObject(i);
            if (mm != null && mm.optString("id").equals(Session.uid())) myRank = mm.optInt("croleRank");
        }
        long points = c.optLong("points"), lvl = c.optLong("level", 1);

        LinearLayout hero = new LinearLayout(act);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(16), Ui.dp(18), Ui.dp(16), Ui.dp(16));
        hero.setBackground(Ui.grad(new int[]{0xE6262626, 0xE6151515, 0xE6282828},
                GradientDrawable.Orientation.TL_BR, 22, 1, Ui.STROKE));
        hero.addView(new AvatarView(act, 84).bind(c.optString("name"), c.optString("photo"), ""),
                new LinearLayout.LayoutParams(Ui.dp(84), Ui.dp(84)));
        TextView nm = Ui.text(act, c.optString("name"), 21, Color.WHITE, true);
        nm.setPadding(0, Ui.dp(10), 0, 0);
        hero.addView(nm);
        TextView tg = Ui.text(act, "[" + c.optString("tag") + "]  •  Lv. " + lvl, 13.5f, Ui.GOLD, true);
        hero.addView(tg);
        String desc = c.optString("desc");
        if (!desc.isEmpty()) {
            TextView d = Ui.text(act, desc, 12.5f, 0xFFCECECE, false);
            d.setGravity(Gravity.CENTER);
            d.setPadding(0, Ui.dp(6), 0, 0);
            hero.addView(d);
        }
        long into = points % 1000;
        LinearLayout row = new LinearLayout(act);
        row.setPadding(0, Ui.dp(12), 0, Ui.dp(4));
        row.addView(Ui.text(act, Ui.compact(points) + " poin", 12, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.text(act, into + " / 1000 menuju Lv. " + (lvl + 1), 11.5f, 0xFFDEDEDE, false));
        hero.addView(row, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout track = new LinearLayout(act);
        track.setBackground(Ui.round(0x33FFFFFF, 5, 0, 0));
        float pct = Math.max(0.03f, into / 1000f);
        View fill = new View(act);
        fill.setBackground(Ui.grad(new int[]{0xFF636363, 0xFFA2A2A2, 0xFFD4D4D4},
                GradientDrawable.Orientation.LEFT_RIGHT, 5, 0, 0));
        track.addView(fill, new LinearLayout.LayoutParams(0, -1, pct));
        track.addView(new View(act), new LinearLayout.LayoutParams(0, -1, 1f - pct));
        hero.addView(track, new LinearLayout.LayoutParams(-1, Ui.dp(9)));
        box.addView(hero);
        Rows.gap(box, 12);
        if (!c.optString("announce").isEmpty()) {
            TextView an = Ui.text(act, "📢  " + c.optString("announce"), 13, Color.WHITE, false);
            an.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
            an.setBackground(Ui.glass(14, false));
            box.addView(an);
            Rows.gap(box, 12);
        }

        if (Session.loggedIn() && Session.me != null) {
            if (mine) {
                TextView coin = Ui.text(act, "Anicoin kamu: " + Ui.compact(Session.me.anicoin) + "   •   Donasi menambah poin clan",
                        12, Ui.MUTED, false);
                coin.setPadding(Ui.dp(2), 0, 0, Ui.dp(6));
                box.addView(coin);
                LinearLayout pills = new LinearLayout(act);
                int[] amts = {10, 50, 100};
                for (final int a : amts) pills.addView(pill("+" + a, new Runnable() {
                    @Override public void run() { donate(a); }
                }), pillLp());
                pills.addView(pill("Lainnya", new Runnable() {
                    @Override public void run() { donateCustom(); }
                }), pillLp());
                box.addView(pills, new LinearLayout.LayoutParams(-1, -2));
                Rows.gap(box, 10);
                box.addView(Rows.button(act, "Chat clan", new Runnable() {
                    @Override public void run() { act.push(new ClanChatScreen(act)); }
                }));
                if (myRank >= 3) box.addView(Rows.softButton(act, "Ubah deskripsi clan", new Runnable() {
                    @Override public void run() { editDesc(c.optString("desc")); }
                }));
                if (owner) box.addView(Rows.softButton(act, "Ubah nama / tag clan (" + renamePrice + " Anicoin per ubahan)", new Runnable() {
                    @Override public void run() { rename(c.optString("name"), c.optString("tag")); }
                }));
                if ((mp != null && mp.length() > 0) || owner) box.addView(Rows.button(act, "Pengaturan clan", new Runnable() {
                    @Override public void run() { act.push(new ClanSettingsScreen(act, tag)); }
                }));
                box.addView(Rows.softButton(act, "Keluar dari clan", new Runnable() {
                    @Override public void run() { leave(); }
                }));
            } else if (Session.me.clanTag.isEmpty()) {
                if (c.optBoolean("pending")) box.addView(Rows.note(act, "Permintaan gabung terkirim. Menunggu persetujuan."));
                else if ("closed".equals(c.optString("joinMode"))) box.addView(Rows.note(act, "Clan ini sedang ditutup."));
                else box.addView(Rows.button(act, "closed".equals(c.optString("joinMode")) ? "Ditutup" : ("approval".equals(c.optString("joinMode")) ? "Minta bergabung" : "Gabung clan ini"), new Runnable() {
                    @Override public void run() { join(); }
                }));
            }
        }

        TextView h = Ui.text(act, "Anggota (" + (members == null ? 0 : members.length()) + ")", 15, Color.WHITE, true);
        h.setPadding(Ui.dp(2), Ui.dp(10), 0, Ui.dp(8));
        box.addView(h);
        if (members != null) for (int i = 0; i < members.length(); i++) {
            box.addView(memberRow(members.optJSONObject(i), mine ? myRank : (Session.isAdmin() ? 4 : 0)));
        }
    }

    private LinearLayout.LayoutParams pillLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.rightMargin = Ui.dp(6);
        return lp;
    }

    private View pill(String label, final Runnable r) {
        TextView t = Ui.text(act, label, 13, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(11), 0, Ui.dp(11));
        t.setBackground(Ui.round(0xFF565656, 14, 1, 0xFFAFAFAF));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private static String roleLabel(String r) {
        switch (r) {
            case "president": return "Presiden";
            case "vice": return "Vice President";
            case "commander": return "Commander";
            case "executive": return "Executive";
            default: return "";
        }
    }

    private View memberRow(final JSONObject m, final int viewerRank) {
        LinearLayout r = new LinearLayout(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(10), Ui.dp(9), Ui.dp(12), Ui.dp(9));
        r.setBackground(Ui.glass(16, false));
        r.addView(new AvatarView(act, 40).bind(m.optString("username"), m.optString("photo"), m.optString("border"), m.optString("bf")),
                new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(10), 0, 0, 0);
        final String role = m.optString("crole");
        tx.addView(Ui.text(act, m.optString("username"), 14, Color.WHITE, true));
        tx.addView(Ui.text(act, "Lv. " + m.optLong("level", 1) + "  •  donasi " + Ui.compact(m.optLong("donated")), 11.5f, Ui.MUTED, false));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (!role.isEmpty()) {
            TextView chip = Ui.text(act, roleLabel(role), 10.5f, role.equals("president") ? 0xFFD4D4D4 : 0xFFCCCCCC, true);
            chip.setPadding(Ui.dp(9), Ui.dp(3), Ui.dp(9), Ui.dp(3));
            chip.setBackground(Ui.round(0x66383838, 10, 1, 0x886F6F6F));
            r.addView(chip);
        }
        final String uid = m.optString("id");
        final int theirRank = m.optInt("croleRank");
        final long num = m.optLong("numId");
        r.setOnClickListener(v -> memberMenu(m, uid, num, theirRank, viewerRank));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(7);
        r.setLayoutParams(lp);
        return r;
    }

    private void memberMenu(final JSONObject m, final String uid, final long num, int theirRank, int myR) {
        final java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        final java.util.ArrayList<Runnable> acts = new java.util.ArrayList<>();
        labels.add("Lihat profil"); acts.add(() -> act.push(new UserProfileScreen(act, num)));
        boolean self = uid.equals(Session.uid());
        if (!self && Session.loggedIn()) { labels.add("Kirim pesan"); acts.add(() -> act.push(new DmScreen(act, num))); }
        if (!self && myR >= 3 && theirRank < myR) {
            String[][] roles = {{"vice", "Jadikan Vice President"}, {"commander", "Jadikan Commander"}, {"executive", "Jadikan Executive"}, {"", "Jadikan anggota biasa"}};
            int[] need = {3, 2, 1, 0};
            for (int i = 0; i < roles.length; i++) {
                if (need[i] >= myR) continue;
                final String rk = roles[i][0];
                labels.add(roles[i][1]); acts.add(() -> setRole(uid, rk));
            }
        }
        if (!self && theirRank < 4 && ((myR >= 2 && theirRank < myR) || Session.isAdmin())) {
            labels.add("Keluarkan dari clan"); acts.add(() -> kick(m, uid));
        }
        if (!self && canBlacklist && theirRank < 4 && theirRank < myR) {
            labels.add("Blokir dari clan"); acts.add(() -> {
                try { Net.post("/clans/blacklist", new JSONObject().put("uid", uid).put("add", true), (res, err) -> { Ui.toast(act, err == null ? "Masuk daftar hitam." : "Gagal: " + err); load(); }); } catch (Exception ignored) { }
            });
        }
        new AlertDialog.Builder(act).setTitle(m.optString("username")).setItems(labels.toArray(new String[0]), (d, i) -> acts.get(i).run()).show();
    }

    private void setRole(String uid, String role) {
        try {
            Net.post("/clans/role", new JSONObject().put("uid", uid).put("role", role), (res, err) -> {
                Ui.toast(act, err == null ? "Jabatan diubah." : "Gagal: " + err);
                load();
            });
        } catch (Exception ignored) { }
    }

    private void kick(final JSONObject m, final String uid) {
        new AlertDialog.Builder(act).setTitle("Keluarkan anggota?").setMessage(m.optString("username"))
                .setNegativeButton("Batal", null)
                .setPositiveButton("Keluarkan", (d, w) -> {
                    try {
                        Net.post("/clans/kick", new JSONObject().put("uid", uid), (res, err) -> {
                            Ui.toast(act, err == null ? "Anggota dikeluarkan." : "Gagal: " + err);
                            load();
                        });
                    } catch (Exception ignored) { }
                }).show();
    }

    private void rename(String curName, String curTag) {
        LinearLayout box2 = new LinearLayout(act);
        box2.setOrientation(LinearLayout.VERTICAL);
        box2.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        final EditText nm = new EditText(act), tg = new EditText(act);
        nm.setText(curName); nm.setHint("Nama clan");
        tg.setText(curTag); tg.setHint("Tag (2-6 huruf/angka)");
        box2.addView(nm); box2.addView(tg);
        new AlertDialog.Builder(act).setTitle("Ubah nama / tag").setMessage("Biaya " + renamePrice + " Anicoin untuk tiap bagian yang diubah.").setView(box2)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> {
                    try {
                        JSONObject b = new JSONObject();
                        b.put("name", nm.getText().toString().trim()).put("tag", tg.getText().toString().trim().toUpperCase());
                        Net.post("/clans/rename", b, (res, err) -> {
                            if (err != null) { Ui.toast(act, "Gagal: " + err); return; }
                            if (res.optJSONObject("user") != null) Session.apply(res.optJSONObject("user"), true);
                            Ui.toast(act, "Clan diperbarui.");
                            act.pop();
                        });
                    } catch (Exception ignored) { }
                }).show();
    }

    private void donate(final int n) {
        try {
            Net.post("/clans/donate", new JSONObject().put("amount", n), (res, err) -> {
                if (err != null) { Ui.toast(act, "Gagal donasi: " + err); return; }
                if (res.optJSONObject("user") != null) Session.apply(res.optJSONObject("user"), true);
                Ui.toast(act, "Terima kasih! " + n + " Anicoin disumbangkan.");
                load();
            });
        } catch (Exception e) { Ui.toast(act, "Gagal donasi."); }
    }

    private void donateCustom() {
        final EditText in = new EditText(act);
        in.setInputType(InputType.TYPE_CLASS_NUMBER);
        in.setHint("Jumlah Anicoin");
        new AlertDialog.Builder(act).setTitle("Donasi ke clan").setView(in)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Donasi", (d, w) -> {
                    try { int n = Integer.parseInt(in.getText().toString().trim()); if (n > 0) donate(n); }
                    catch (Exception e) { Ui.toast(act, "Jumlah tidak valid."); }
                }).show();
    }

    private void editDesc(String cur) {
        final EditText in = new EditText(act);
        in.setText(cur);
        in.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});
        new AlertDialog.Builder(act).setTitle("Deskripsi clan").setView(in)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> {
                    try {
                        Net.post("/clans/edit", new JSONObject().put("desc", in.getText().toString().trim()), (res, err) -> {
                            if (err != null) Ui.toast(act, "Gagal: " + err);
                            load();
                        });
                    } catch (Exception ignored) { }
                }).show();
    }

    private void join() {
        try {
            Net.post("/clans/join", new JSONObject().put("tag", tag), (res, err) -> {
                if (err != null) { Ui.toast(act, "Gagal: " + err); return; }
                Session.apply(res.optJSONObject("user"), true);
                Ui.toast(act, res.optBoolean("pending") ? "Permintaan gabung terkirim, tunggu persetujuan." : "Kamu bergabung ke clan [" + tag + "].");
                load();
            });
        } catch (Exception ignored) { }
    }

    private void leave() {
        new AlertDialog.Builder(act).setTitle("Keluar dari clan?")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Keluar", (d, w) -> Net.post("/clans/leave", null, (res, err) -> {
                    if (err != null) { Ui.toast(act, "Gagal: " + err); return; }
                    Session.apply(res.optJSONObject("user"), true);
                    Ui.toast(act, "Kamu keluar dari clan.");
                    act.pop();
                })).show();
    }
}
