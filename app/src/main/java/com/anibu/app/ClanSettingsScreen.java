package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Clan settings: photo, background, info, colour, tag style, join mode, blacklist, chat lock, announcement, capacity, permissions. */
final class ClanSettingsScreen extends Screen {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFC107, 0xFFFF7043, 0xFFEF5350, 0xFFEC407A, 0xFFAB47BC, 0xFF5C6BC0, 0xFF29B6F6, 0xFF26A69A, 0xFF9CCC65, 0xFFBDBDBD, 0xFF8D6E63};
    private static final String[] PERM_KEYS = {"edit", "kick", "requests", "announce", "chat", "blacklist"};
    private static final String[] PERM_LABEL = {"Ubah tampilan & pengaturan clan", "Keluarkan anggota", "Terima / tolak permintaan gabung", "Ubah pengumuman", "Menulis saat chat dikunci", "Kelola daftar hitam"};
    private static final String[] ROLE_KEYS = {"vice", "commander", "executive"};
    private static final String[] ROLE_LABEL = {"Vice President", "Commander", "Executive"};

    private final String tag;
    private LinearLayout box;
    private JSONObject res, clan;
    private boolean owner;
    private java.util.HashSet<String> perms = new java.util.HashSet<>();

    ClanSettingsScreen(MainActivity a, String tag) { super(a); this.tag = tag; }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Pengaturan Clan", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(30));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    @Override void onShow() { load(); }

    private void load() {
        Net.get("/clans/" + tag, (r, err) -> {
            if (err != null) { box.removeAllViews(); box.addView(Rows.note(act, "Gagal memuat: " + err)); return; }
            res = r; clan = r.optJSONObject("clan");
            perms.clear();
            JSONArray mp = clan.optJSONArray("myPerms");
            for (int i = 0; mp != null && i < mp.length(); i++) perms.add(mp.optString(i));
            owner = clan.optBoolean("isOwner") || (!clan.optString("ownerUid").isEmpty() && clan.optString("ownerUid").equals(Session.uid()));
            render();
        });
    }

    private boolean can(String p) { return owner || perms.contains(p); }

    private void section(String t) {
        TextView h = Ui.text(act, t, 12.5f, Ui.MUTED, true);
        h.setPadding(Ui.dp(4), Ui.dp(14), 0, Ui.dp(6));
        box.addView(h);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.glass(16, false));
        box.addView(c, new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    private View row(LinearLayout parent, String title, String sub, View trailing, final Runnable click) {
        LinearLayout r = new LinearLayout(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.text(act, title, 15, Color.WHITE, true));
        if (sub != null && !sub.isEmpty()) {
            TextView s = Ui.text(act, sub, 12, Ui.MUTED, false);
            s.setPadding(0, Ui.dp(2), 0, 0);
            s.setMaxLines(2);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(s);
        }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (trailing != null) r.addView(trailing);
        else if (click != null) r.addView(Ui.text(act, "›", 20, Ui.MUTED, true));
        if (click != null) r.setOnClickListener(v -> click.run());
        parent.addView(r, new LinearLayout.LayoutParams(-1, -2));
        View line = new View(act);
        line.setBackgroundColor(0x22FFFFFF);
        parent.addView(line, new LinearLayout.LayoutParams(-1, 1));
        return r;
    }

    private void render() {
        box.removeAllViews();
        if (!clan.has("myPerms")) box.addView(Rows.note(act, "Server belum versi terbaru: upload Anibu-Server.zip terbaru lalu restart, baru pengaturan clan bisa diubah."));
        boolean edit = can("edit");
        int members = res.optJSONArray("members") == null ? 0 : res.optJSONArray("members").length();
        int cap = clan.optInt("capacity", 30);

        section("Clan");
        LinearLayout a = card();
        row(a, "Foto clan", edit ? "Ganti foto profil clan" : "Butuh izin", null, edit ? () -> pickAndSend("photo") : null);
        row(a, "Latar", edit ? "Gambar latar halaman clan" : "Butuh izin", null, edit ? () -> pickAndSend("bg") : null);
        row(a, "Info", clan.optString("name") + "  #" + clan.optString("tag") + (clan.optString("desc").isEmpty() ? "" : "\n" + clan.optString("desc")), null, edit ? this::editDesc : null);

        section("Pengaturan Clan");
        LinearLayout b = card();
        String hex = clan.optString("color", "");
        int cc = 0xFFFFFFFF;
        try { if (hex.startsWith("#")) cc = Color.parseColor(hex); } catch (Exception ignored) { }
        View dot = new View(act);
        dot.setBackground(Ui.circle(cc, 1, 0xFFFFFFFF));
        dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));
        row(b, "Warna Clan", "Bingkai foto, tag, dan aksen clan", dot, edit ? this::pickColor : null);
        ClanTagView prev = new ClanTagView(act, clan.optString("tag"), hex, clan.optInt("tagStyle"), 11);
        row(b, "Gaya Tag", ClanTagView.STYLE_NAMES[Math.max(0, Math.min(5, clan.optInt("tagStyle")))], prev, edit ? this::pickStyle : null);
        String jm = clan.optString("joinMode", "open");
        row(b, "Mode bergabung", "approval".equals(jm) ? "Perlu persetujuan" : "closed".equals(jm) ? "Tertutup" : "Terbuka", null, edit ? this::pickJoin : null);
        JSONArray reqs = res.optJSONArray("requests");
        if (can("requests")) row(b, "Permintaan gabung", (reqs == null ? 0 : reqs.length()) + " menunggu", null, this::showRequests);
        JSONArray bl = res.optJSONArray("blacklist");
        if (can("blacklist")) row(b, "Daftar hitam", (bl == null ? 0 : bl.length()) + " orang", null, this::showBlacklist);
        Switch sw = new Switch(act);
        sw.setChecked(clan.optBoolean("locked"));
        sw.setEnabled(edit);
        sw.setOnClickListener(v -> post(new JSONObject(), "locked", sw.isChecked()));
        row(b, "Kunci chat clan", "Saat dikunci, hanya jabatan dengan izin yang bisa menulis", sw, null);
        row(b, "Pengumuman", clan.optString("announce").isEmpty() ? "Belum ada" : clan.optString("announce"), null, can("announce") ? this::editAnnounce : null);
        String capSub = members + " dari " + cap + " anggota";
        row(b, "Kapasitas", capSub, null, owner ? this::buySlots : null);
        row(b, "Izin", owner ? "Atur apa yang boleh dilakukan tiap jabatan" : "Hanya Presiden", null, owner ? this::editPerms : null);

        if (owner) {
            section("Zona berbahaya");
            LinearLayout d = card();
            row(d, "Pindahkan jabatan Presiden", "Serahkan clan ke anggota lain", null, this::transfer);
            row(d, "Bubarkan clan", "Menghapus clan dan chat-nya selamanya", null, this::disband);
        }
    }

    // ---- actions
    private void post(JSONObject b, String key, Object val) {
        try {
            b.put("tag", tag).put(key, val);
            Net.post("/clans/settings", b, (r, err) -> {
                if (err != null) Ui.toast(act, "Gagal: " + err);
                load();
            });
        } catch (Exception ignored) { }
    }

    private void pickAndSend(final String key) {
        act.pickImage(uri -> {
            try { post(new JSONObject(), key, Profiles.encodePhoto(act, uri)); }
            catch (Exception e) { Ui.toast(act, e.getMessage() == null ? "Gambar gagal dibaca." : e.getMessage()); }
        });
    }

    private void editDesc() {
        final EditText in = new EditText(act);
        in.setText(clan.optString("desc"));
        in.setHint("Deskripsi clan (maks 120)");
        new AlertDialog.Builder(act).setTitle("Info clan").setMessage("Nama & tag diubah lewat halaman clan (pakai koin).").setView(in)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> post(new JSONObject(), "desc", in.getText().toString().trim())).show();
    }

    private void pickColor() {
        LinearLayout grid = new LinearLayout(act);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(4));
        final AlertDialog[] dlg = new AlertDialog[1];
        for (int r = 0; r < 3; r++) {
            LinearLayout line = new LinearLayout(act);
            for (int k = 0; k < 4; k++) {
                final int col = COLORS[r * 4 + k];
                View v = new View(act);
                v.setBackground(Ui.circle(col, 2, 0xFF000000));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(48), Ui.dp(48));
                lp.setMargins(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
                v.setLayoutParams(lp);
                v.setOnClickListener(x -> { dlg[0].dismiss(); post(new JSONObject(), "color", String.format("#%06X", col & 0xFFFFFF)); });
                line.addView(v);
            }
            grid.addView(line);
        }
        dlg[0] = new AlertDialog.Builder(act).setTitle("Warna clan").setView(grid).setNegativeButton("Batal", null).show();
    }

    private void pickStyle() {
        LinearLayout grid = new LinearLayout(act);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(4));
        final AlertDialog[] dlg = new AlertDialog[1];
        for (int r = 0; r < 3; r++) {
            LinearLayout line = new LinearLayout(act);
            for (int k = 0; k < 2; k++) {
                final int st = r * 2 + k;
                LinearLayout cell = new LinearLayout(act);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(Ui.dp(8), Ui.dp(12), Ui.dp(8), Ui.dp(10));
                cell.setBackground(Ui.round(0xFF111111, 12, st == clan.optInt("tagStyle") ? 2.5f : 1, st == clan.optInt("tagStyle") ? 0xFFFFFFFF : 0x66FFFFFF));
                cell.addView(new ClanTagView(act, clan.optString("tag"), clan.optString("color"), st, 14));
                TextView nm = Ui.text(act, ClanTagView.STYLE_NAMES[st], 12, Color.WHITE, false);
                nm.setPadding(0, Ui.dp(8), 0, 0);
                cell.addView(nm);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(Ui.dp(5), Ui.dp(5), Ui.dp(5), Ui.dp(5));
                cell.setOnClickListener(x -> { dlg[0].dismiss(); post(new JSONObject(), "tagStyle", st); });
                line.addView(cell, lp);
            }
            grid.addView(line);
        }
        dlg[0] = new AlertDialog.Builder(act).setTitle("Gaya Tag").setView(grid).setNegativeButton("Batal", null).show();
    }

    private void pickJoin() {
        final String[] keys = {"open", "approval", "closed"};
        String[] names = {"Terbuka (siapa saja bisa masuk)", "Perlu persetujuan", "Tertutup (tidak menerima anggota)"};
        int cur = java.util.Arrays.asList(keys).indexOf(clan.optString("joinMode", "open"));
        new AlertDialog.Builder(act).setTitle("Mode bergabung").setSingleChoiceItems(names, Math.max(0, cur), (d, i) -> { d.dismiss(); post(new JSONObject(), "joinMode", keys[i]); })
                .setNegativeButton("Batal", null).show();
    }

    private void editAnnounce() {
        final EditText in = new EditText(act);
        in.setText(clan.optString("announce"));
        in.setHint("Pengumuman untuk anggota (maks 240)");
        new AlertDialog.Builder(act).setTitle("Pengumuman").setView(in).setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, w) -> post(new JSONObject(), "announce", in.getText().toString().trim())).show();
    }

    private void showRequests() {
        final JSONArray reqs = res.optJSONArray("requests");
        if (reqs == null || reqs.length() == 0) { Ui.toast(act, "Tidak ada permintaan."); return; }
        String[] names = new String[reqs.length()];
        for (int i = 0; i < names.length; i++) names[i] = reqs.optJSONObject(i).optString("username") + "  (ID " + reqs.optJSONObject(i).optLong("numId") + ")";
        new AlertDialog.Builder(act).setTitle("Permintaan gabung").setItems(names, (d, i) -> {
            final String uid = reqs.optJSONObject(i).optString("id");
            new AlertDialog.Builder(act).setTitle(names[i]).setNegativeButton("Tolak", (x, y) -> answer(uid, false))
                    .setPositiveButton("Terima", (x, y) -> answer(uid, true)).setNeutralButton("Batal", null).show();
        }).setNegativeButton("Tutup", null).show();
    }

    private void answer(String uid, boolean accept) {
        try {
            Net.post("/clans/requests", new JSONObject().put("uid", uid).put("accept", accept), (r, err) -> {
                Ui.toast(act, err == null ? (accept ? "Diterima." : "Ditolak.") : "Gagal: " + err);
                load();
            });
        } catch (Exception ignored) { }
    }

    private void showBlacklist() {
        final JSONArray bl = res.optJSONArray("blacklist");
        if (bl == null || bl.length() == 0) { Ui.toast(act, "Daftar hitam kosong. Blokir lewat menu anggota."); return; }
        String[] names = new String[bl.length()];
        for (int i = 0; i < names.length; i++) names[i] = bl.optJSONObject(i).optString("username") + "  (ID " + bl.optJSONObject(i).optLong("numId") + ")";
        new AlertDialog.Builder(act).setTitle("Daftar hitam (ketuk untuk buka blokir)").setItems(names, (d, i) -> {
            try {
                Net.post("/clans/blacklist", new JSONObject().put("uid", bl.optJSONObject(i).optString("id")).put("add", false), (r, err) -> {
                    Ui.toast(act, err == null ? "Blokir dibuka." : "Gagal: " + err);
                    load();
                });
            } catch (Exception ignored) { }
        }).setNegativeButton("Tutup", null).show();
    }

    private void buySlots() {
        long price = res.optLong("slotPrice", 100);
        new AlertDialog.Builder(act).setTitle("Tambah kapasitas").setMessage("+10 slot anggota seharga " + price + " Anicoin.")
                .setNegativeButton("Batal", null).setPositiveButton("Beli", (d, w) -> Net.post("/clans/capacity", new JSONObject(), (r, err) -> {
                    if (err == null) Session.apply(r.optJSONObject("user"), true);
                    Ui.toast(act, err == null ? "Kapasitas bertambah." : "Gagal: " + err);
                    load();
                })).show();
    }

    private void editPerms() {
        new AlertDialog.Builder(act).setTitle("Izin jabatan").setItems(ROLE_LABEL, (d, ri) -> {
            JSONObject all = clan.optJSONObject("perms");
            JSONArray cur = all == null ? null : all.optJSONArray(ROLE_KEYS[ri]);
            final boolean[] on = new boolean[PERM_KEYS.length];
            for (int i = 0; cur != null && i < cur.length(); i++) for (int k = 0; k < PERM_KEYS.length; k++) if (PERM_KEYS[k].equals(cur.optString(i))) on[k] = true;
            new AlertDialog.Builder(act).setTitle(ROLE_LABEL[ri]).setMultiChoiceItems(PERM_LABEL, on, (dd, k, checked) -> on[k] = checked)
                    .setNegativeButton("Batal", null).setPositiveButton("Simpan", (dd, w) -> {
                        try {
                            JSONArray arr = new JSONArray();
                            for (int k = 0; k < on.length; k++) if (on[k]) arr.put(PERM_KEYS[k]);
                            Net.post("/clans/perms", new JSONObject().put("perms", new JSONObject().put(ROLE_KEYS[ri], arr)), (r, err) -> {
                                Ui.toast(act, err == null ? "Izin disimpan." : "Gagal: " + err);
                                load();
                            });
                        } catch (Exception ignored) { }
                    }).show();
        }).setNegativeButton("Tutup", null).show();
    }

    private void transfer() {
        final JSONArray ms = res.optJSONArray("members");
        final ArrayList<JSONObject> list = new ArrayList<>();
        for (int i = 0; ms != null && i < ms.length(); i++) if (!ms.optJSONObject(i).optString("id").equals(Session.uid())) list.add(ms.optJSONObject(i));
        if (list.isEmpty()) { Ui.toast(act, "Belum ada anggota lain."); return; }
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).optString("username");
        new AlertDialog.Builder(act).setTitle("Pindahkan Presiden ke…").setItems(names, (d, i) ->
                new AlertDialog.Builder(act).setTitle("Yakin?").setMessage(names[i] + " jadi Presiden, kamu jadi Vice President.")
                        .setNegativeButton("Batal", null).setPositiveButton("Pindahkan", (x, y) -> {
                            try {
                                Net.post("/clans/transfer", new JSONObject().put("uid", list.get(i).optString("id")), (r, err) -> {
                                    Ui.toast(act, err == null ? "Presiden dipindahkan." : "Gagal: " + err);
                                    load();
                                });
                            } catch (Exception ignored) { }
                        }).show()).setNegativeButton("Tutup", null).show();
    }

    private void disband() {
        new AlertDialog.Builder(act).setTitle("Bubarkan clan?").setMessage("Clan [" + tag + "] dan chat-nya dihapus permanen.")
                .setNegativeButton("Batal", null).setPositiveButton("Bubarkan", (d, w) -> Net.delete("/clans/" + tag, (r, err) -> {
                    if (err != null) { Ui.toast(act, "Gagal: " + err); return; }
                    Ui.toast(act, "Clan dibubarkan.");
                    act.pop(); act.pop();
                })).show();
    }
}
