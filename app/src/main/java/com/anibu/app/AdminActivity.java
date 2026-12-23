package com.anibu.app;

import android.app.Activity;
import android.content.Intent;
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

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Staff panel. Roles: moderator (chat moderation), admin (+ users, clans, announcements),
 * superadmin (+ staff roles and device approval). Access needs a staff role and an approved device.
 */
public class AdminActivity extends Activity {
    private LinearLayout body, tabRow, content;
    private String role = "";

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        PressFx.dispatch(this, ev);
        return super.dispatchTouchEvent(ev);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.edgeToEdge(this);
        Session.start(this);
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
        back.setBackground(Ui.circle(0xB01F1F1F, 1, 0x66595959));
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

    /** Callback that toasts the server's message on failure and runs [after] on success. */
    private Net.Cb ok(final String msg, final Runnable after) {
        return (res, err) -> {
            if (err != null) { toast("Gagal: " + err); return; }
            if (msg != null) toast(msg);
            if (after != null) after.run();
        };
    }

    private JSONObject j(Object... kv) {
        JSONObject o = new JSONObject();
        try { for (int i = 0; i + 1 < kv.length; i += 2) o.put((String) kv[i], kv[i + 1]); } catch (Exception ignored) { /* keys are literals */ }
        return o;
    }

    // ------------------------------------------------------------------ gate

    private void gate() {
        body.removeAllViews();
        if (!Net.hasBase()) {
            info("Alamat server belum diisi.");
            body.addView(Rows.button(this, "Isi alamat server", new Runnable() {
                @Override public void run() { ServerDialog.show(AdminActivity.this, new Runnable() { @Override public void run() { gate(); } }); }
            }));
            return;
        }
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
        Session.refresh(new Runnable() {
            @Override public void run() {
                body.removeAllViews();
                role = Session.role;
                if (role.isEmpty()) { info("Akun ini bukan staf NexaStream."); return; }
                checkDevice();
            }
        });
    }

    private void checkDevice() {
        Net.deviceId(this);
        JSONObject b = j("deviceId", Net.deviceId(this), "model", Build.MANUFACTURER + " " + Build.MODEL, "platform", "android");
        Net.post("/admin/device", b, (res, err) -> {
            if (err != null) { info("Gagal memeriksa perangkat: " + err); return; }
            if (res.optBoolean("approved")) panel(); else pending();
        });
    }

    private void pending() {
        body.removeAllViews();
        info("Perangkat ini menunggu persetujuan Super Admin.\n\nKode perangkat:\n" + Net.deviceId(this));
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
                + "  •  ID " + (Session.me == null ? 0 : Session.me.numId) + "  •  " + roleLabel(), 12.5f, 0xFFCCCCCC, false);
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
        addTab("Terbaru");
        addTab("Market");
        if (isAdmin()) { addTab("Saran"); addTab("Pengguna"); addTab("Clan"); addTab("Pengumuman"); addTab("Hadiah"); addTab("Donatur"); addTab("Anime"); addTab("Tambah Anime"); addTab("Log"); }
        addTab("Pengaturan");
        if (isSuper()) addTab("Update");
        if (isSuper()) addTab("Staf & Perangkat");
        open("Dashboard");
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 7711) {
            FilePick p = pick;
            pick = null;
            if (res == RESULT_OK && data != null && data.getData() != null && p != null) p.on(data.getData());
            return;
        }
        Upload.onResult(this, req, res, data);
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
            c.setBackground(on ? Ui.round(0xFF565656, 18, 1, 0xFFAFAFAF) : Ui.round(0xCC282828, 18, 1, 0x66555555));
        }
        content.removeAllViews();
        if (name.equals("Dashboard")) tabDashboard();
        else if (name.equals("Chat")) tabChat();
        else if (name.equals("Laporan")) tabInbox("reports");
        else if (name.equals("Saran")) tabInbox("suggestions");
        else if (name.equals("Pengguna")) tabUsers();
        else if (name.equals("Clan")) tabClans();
        else if (name.equals("Pengumuman")) tabNews();
        else if (name.equals("Terbaru")) tabRecent();
        else if (name.equals("Market")) tabMarket();
        else if (name.equals("Update")) tabUpdate();
        else if (name.equals("Hadiah")) tabGift();
        else if (name.equals("Donatur")) tabDonors();
        else if (name.equals("Anime")) tabHidden();
        else if (name.equals("Tambah Anime")) tabCustom();
        else if (name.equals("Log")) tabAudit();
        else if (name.equals("Pengaturan")) tabSettings();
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
        e.setBackground(Ui.round(0xCC1D1D1D, 14, 1, 0x66595959));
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
        c.setBackground(Ui.round(0xCC1D1D1D, 16, 1, 0x553B3B3B));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        c.setLayoutParams(lp);
        return c;
    }
    private TextView mini(String label, final Runnable r) {
        TextView t = Ui.text(this, label, 12, Color.WHITE, true);
        t.setPadding(Ui.dp(12), Ui.dp(7), Ui.dp(12), Ui.dp(7));
        t.setBackground(Ui.round(0xFF404040, 14, 1, 0xFF7D7D7D));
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
        Net.get("/admin/counts", (res, err) -> {
            if (err != null) { content.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONObject c = res.optJSONObject("counts");
            java.util.Iterator<String> it = c.keys();
            LinearLayout row = null;
            int n = 0;
            while (it.hasNext()) {
                String k = it.next();
                if (n % 2 == 0) { row = new LinearLayout(this); content.addView(row); }
                LinearLayout card = card();
                card.setGravity(Gravity.CENTER);
                card.addView(Ui.text(this, Ui.compact(c.optLong(k)), 24, Color.WHITE, true));
                card.addView(Ui.text(this, k, 11.5f, 0xFFCCCCCC, false));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(n % 2 == 0 ? 0 : Ui.dp(4), 0, n % 2 == 0 ? Ui.dp(4) : 0, Ui.dp(8));
                row.addView(card, lp);
                n++;
            }
        });
    }

    private void tabRecent() {
        Net.get("/admin/recent", (res, err) -> {
            if (err != null) { content.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("users");
            for (int i = 0; i < a.length(); i++) {
                JSONObject u = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, "#" + u.optLong("numId") + "  " + u.optString("username"), 14, Color.WHITE, true));
                long seen = u.optLong("lastSeen");
                c.addView(Ui.text(this, u.optString("email") + "  •  terakhir online " + (seen == 0 ? "-" : Ui.ago(seen)),
                        11.5f, Ui.MUTED, false));
                content.addView(c);
            }
        });
    }

    private void tabGift() {
        content.addView(Rows.note(this, "Kirim Anicoin / EXP ke satu pengguna (isi ID angka) atau ketik \"all\" untuk semua pengguna (khusus Super Admin)."));
        final EditText target = field("ID pengguna atau all", InputType.TYPE_CLASS_TEXT);
        final EditText coin = field("Anicoin", InputType.TYPE_CLASS_NUMBER);
        final EditText exp = field("EXP", InputType.TYPE_CLASS_NUMBER);
        content.addView(target);
        content.addView(coin);
        content.addView(exp);
        content.addView(Rows.button(this, "Kirim hadiah", new Runnable() {
            @Override public void run() {
                long a = Math.max(0, num(coin)), e = Math.max(0, num(exp));
                String t = target.getText().toString().trim();
                if (t.isEmpty() || (a == 0 && e == 0)) { toast("Isi target dan jumlah."); return; }
                Net.post("/admin/gift", j("target", t, "anicoin", a, "exp", e), ok("Hadiah terkirim.", null));
            }
        }));
    }

    // ---------------------------------------------------- custom anime (admin adds titles + episodes)
    interface FilePick { void on(android.net.Uri u); }
    interface StrCb { void on(String s); }
    private FilePick pick;

    private void pickFile(String mime, FilePick p) {
        pick = p;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType(mime);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(i, "Pilih file"), 7711);
    }

    private void uploadThen(android.net.Uri u, String kind, final StrCb done) {
        Ui.toast(this, "Mengunggah… jangan tutup layar ini.");
        Net.uploadFile(this, u, kind, (sent, total) -> Ui.toast(this, "Terunggah " + (sent / 1048576) + " MB" + (total > 0 ? " / " + (total / 1048576) + " MB" : "")),
                (res, err) -> { if (err != null) Ui.toast(this, err); else done.on(res.optString("url")); });
    }

    private void tabCustom() {
        content.addView(Rows.note(this, "Tambah anime sendiri beserta episodenya (link video atau unggah file). Pengguna akan menerima notifikasi yang bisa diketuk untuk membuka anime-nya."));
        content.addView(Rows.button(this, "+ Anime baru", () -> animeForm(null, null)));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        loadCustom(list);
    }

    private void loadCustom(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/anime/custom", (res, err) -> {
            if (err != null) { list.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) { list.addView(Rows.note(this, "Belum ada anime buatan admin.")); return; }
            for (int i = 0; i < a.length(); i++) {
                final JSONObject o = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, o.optString("title"), 14, Color.WHITE, true));
                c.addView(Ui.text(this, o.optString("type") + " · " + o.optString("status") + " · " + o.optInt("eps") + " episode", 11.5f, Ui.MUTED, false));
                LinearLayout row = new LinearLayout(this);
                row.addView(mini("Episode", () -> epManager(o.optString("slug"), o.optString("title"), list)));
                row.addView(mini("Ubah", () -> animeForm(o, list)));
                row.addView(mini("Hapus", () -> new android.app.AlertDialog.Builder(this).setTitle("Hapus " + o.optString("title") + "?")
                        .setMessage("Semua episode dan file yang diunggah ikut terhapus.").setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", (d, w) -> Net.delete("/admin/anime/" + o.optString("slug"), ok("Dihapus.", () -> loadCustom(list)))).show()));
                c.addView(row);
                list.addView(c);
            }
        });
    }

    private void animeForm(final JSONObject cur, final LinearLayout list) {
        final LinearLayout w = new LinearLayout(this);
        w.setOrientation(LinearLayout.VERTICAL);
        w.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        final EditText title = field("Judul", InputType.TYPE_CLASS_TEXT);
        final EditText poster = field("Link poster (atau unggah)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        final EditText syn = field("Sinopsis", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        final EditText genres = field("Genre (pisahkan koma)", InputType.TYPE_CLASS_TEXT);
        final EditText type = field("Tipe (TV / Movie / OVA)", InputType.TYPE_CLASS_TEXT);
        final EditText status = field("Status (Ongoing / Completed)", InputType.TYPE_CLASS_TEXT);
        final android.widget.CheckBox notify = new android.widget.CheckBox(this);
        notify.setText("Kirim notifikasi anime baru ke semua pengguna");
        notify.setTextColor(Color.WHITE);
        if (cur != null) {
            title.setText(cur.optString("title")); poster.setText(cur.optString("poster")); syn.setText(cur.optString("synopsis"));
            JSONArray g = cur.optJSONArray("genres");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; g != null && i < g.length(); i++) sb.append(i > 0 ? ", " : "").append(g.optString(i));
            genres.setText(sb); type.setText(cur.optString("type")); status.setText(cur.optString("status"));
        } else { type.setText("TV"); status.setText("Ongoing"); }
        for (View v : new View[]{title, poster}) w.addView(v);
        w.addView(mini("Unggah poster dari galeri", () -> pickFile("image/*", u -> uploadThen(u, "poster", url -> poster.setText(Net.absMedia(url))))));
        for (View v : new View[]{syn, genres, type, status}) w.addView(v);
        if (cur == null) w.addView(notify);
        ScrollView sv = new ScrollView(this);
        sv.addView(w);
        new android.app.AlertDialog.Builder(this).setTitle(cur == null ? "Anime baru" : "Ubah anime").setView(sv).setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, x) -> {
                    JSONObject b = j("title", title.getText().toString().trim(), "poster", poster.getText().toString().trim(), "synopsis", syn.getText().toString(),
                            "genres", genres.getText().toString(), "type", type.getText().toString().trim(), "status", status.getText().toString().trim());
                    try { if (cur == null) b.put("notify", notify.isChecked()); } catch (Exception ignored) { }
                    final Runnable after = () -> { if (list != null) loadCustom(list); else open("Tambah Anime"); };
                    if (cur == null) Net.post("/admin/anime", b, ok("Anime dibuat. Tambahkan episodenya lewat tombol Episode.", after));
                    else Net.put("/admin/anime/" + cur.optString("slug"), b, ok("Disimpan.", after));
                }).show();
    }

    private void epManager(final String slug, final String name, final LinearLayout list) {
        Net.get("/admin/anime/" + slug, (res, err) -> {
            if (err != null) { Ui.toast(this, err); return; }
            final JSONArray eps = res.optJSONArray("eps");
            final String[] names = new String[eps.length()];
            for (int i = 0; i < names.length; i++) names[i] = eps.optJSONObject(i).optString("title") + (eps.optJSONObject(i).optString("url").startsWith("/media/") ? "  [file]" : "  [link]");
            new android.app.AlertDialog.Builder(this).setTitle(name + " (" + names.length + " ep)").setItems(names, (d, i) -> {
                final JSONObject e = eps.optJSONObject(i);
                new android.app.AlertDialog.Builder(this).setTitle(e.optString("title")).setItems(new String[]{"Hapus episode ini"}, (d2, k) ->
                        Net.delete("/admin/anime/" + slug + "/eps/" + e.optLong("id"), ok("Episode dihapus.", () -> loadCustom(list)))).show();
            }).setNegativeButton("Tutup", null)
                    .setNeutralButton("+ Link video", (d, w) -> addEp(slug, null, list))
                    .setPositiveButton("+ Unggah file", (d, w) -> pickFile("video/*", u -> uploadThen(u, "video", url -> addEp(slug, url, list)))).show();
        });
    }

    private void addEp(final String slug, final String fileUrl, final LinearLayout list) {
        final EditText t = field("Judul episode (mis. Episode 1)", InputType.TYPE_CLASS_TEXT);
        final EditText u = field("Link video (https://…mp4 / m3u8)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        final android.widget.CheckBox notify = new android.widget.CheckBox(this);
        notify.setText("Kirim notifikasi episode baru");
        notify.setTextColor(Color.WHITE);
        notify.setChecked(true);
        LinearLayout w = new LinearLayout(this);
        w.setOrientation(LinearLayout.VERTICAL);
        w.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        w.addView(t);
        if (fileUrl == null) w.addView(u);
        w.addView(notify);
        new android.app.AlertDialog.Builder(this).setTitle(fileUrl == null ? "Tambah episode (link)" : "Simpan episode (file terunggah)").setView(w).setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, x) -> Net.post("/admin/anime/" + slug + "/eps",
                        j("title", t.getText().toString().trim(), "url", fileUrl != null ? fileUrl : u.getText().toString().trim(), "notify", notify.isChecked()),
                        ok("Episode ditambahkan.", () -> { if (list != null) loadCustom(list); }))).show();
    }


    private void tabHidden() {
        content.addView(Rows.note(this, "Anime yang disembunyikan tidak tampil di aplikasi. Untuk menyembunyikan, buka anime itu di aplikasi lalu tekan \"Hapus anime ini dari aplikasi\"."));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        loadHidden(list);
    }

    private void loadHidden(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/admin/hidden", (res, err) -> {
            if (err != null) { list.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) { list.addView(Rows.note(this, "Tidak ada anime tersembunyi.")); return; }
            for (int i = 0; i < a.length(); i++) {
                final JSONObject h = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, h.optString("title").isEmpty() ? h.optString("id") : h.optString("title"), 14, Color.WHITE, true));
                c.addView(Ui.text(this, "oleh " + h.optString("by"), 11.5f, Ui.MUTED, false));
                c.addView(mini("Tampilkan lagi", new Runnable() {
                    @Override public void run() {
                        Net.delete("/admin/hidden/" + android.net.Uri.encode(h.optString("id")), ok("Ditampilkan lagi.", new Runnable() { @Override public void run() { loadHidden(list); } }));
                    }
                }));
                list.addView(c);
            }
        });
    }

    private void tabDonors() {
        content.addView(Rows.note(this, "Cari ID pengguna, lalu ubah total donasinya di Top Donatur."));
        final EditText id = field("ID pengguna (angka)", InputType.TYPE_CLASS_NUMBER);
        final LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        content.addView(id);
        content.addView(Rows.button(this, "Cari", new Runnable() {
            @Override public void run() {
                final String n = id.getText().toString().trim();
                if (n.isEmpty()) { toast("Isi ID dulu."); return; }
                result.removeAllViews();
                Net.get("/admin/donors/" + n, (res, err) -> {
                    if (err != null) { toast(err); return; }
                    JSONObject u = res.optJSONObject("user");
                    LinearLayout c = card();
                    c.addView(Ui.text(AdminActivity.this, "#" + u.optLong("numId") + "  " + u.optString("username"), 14, Color.WHITE, true));
                    c.addView(Ui.text(AdminActivity.this, "Total donasi sekarang: Rp " + res.optLong("total"), 12, Ui.MUTED, false));
                    final EditText total = field("Total baru (Rp)", InputType.TYPE_CLASS_NUMBER);
                    total.setText(String.valueOf(res.optLong("total")));
                    c.addView(total);
                    c.addView(mini("Simpan total", new Runnable() {
                        @Override public void run() {
                            long v = num(total);
                            if (v < 0) { toast("Nominal tidak valid."); return; }
                            Net.put("/admin/donors/" + n, j("total", v), ok("Total donasi diubah.", null));
                        }
                    }));
                    result.addView(c);
                });
            }
        }));
        content.addView(result);
        content.addView(Ui.text(AdminActivity.this, "Donasi QRIS menunggu", 14, Color.WHITE, true));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        loadQris(list);
    }

    private void loadQris(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/admin/qris", (res, err) -> {
            if (err != null) { list.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            int shown = 0;
            for (int i = 0; i < a.length(); i++) {
                final JSONObject d = a.optJSONObject(i);
                if (!"pending".equals(d.optString("status"))) continue;
                shown++;
                LinearLayout c = card();
                c.addView(Ui.text(this, "#" + d.optLong("numId") + "  " + d.optString("name") + "  -  Rp " + d.optLong("amount"), 14, Color.WHITE, true));
                c.addView(Ui.text(this, Ui.ago(d.optLong("time")), 11.5f, Ui.MUTED, false));
                LinearLayout row = new LinearLayout(this);
                row.addView(mini("ACC", new Runnable() {
                    @Override public void run() { Net.put("/admin/qris/" + d.optLong("id"), j("status", "approved"), ok("Di-ACC.", new Runnable() { @Override public void run() { loadQris(list); } })); }
                }));
                row.addView(mini("Tolak", new Runnable() {
                    @Override public void run() { Net.put("/admin/qris/" + d.optLong("id"), j("status", "rejected"), ok("Ditolak.", new Runnable() { @Override public void run() { loadQris(list); } })); }
                }));
                c.addView(row);
                list.addView(c);
            }
            if (shown == 0) list.addView(Rows.note(this, "Tidak ada donasi QRIS yang menunggu."));
        });
    }

    private void tabMarket() {
        content.addView(Rows.note(this, "Upload file gambar (PNG/GIF/WebP/JPG, maks 2,5 MB) lalu isi nama dan harga. Border dan efek nama hanya Admin ke atas; badge dan stiker boleh moderator."));
        for (int i = 0; i < Upload.TYPES.length; i++) {
            final String t = Upload.TYPES[i];
            if (!Upload.allowed(t)) continue;
            content.addView(Rows.button(this, "Upload " + Upload.TYPE_LABEL[i], new Runnable() {
                @Override public void run() { Upload.form(AdminActivity.this, t, new Runnable() {
                    @Override public void run() { content.removeAllViews(); tabMarket(); } }); }
            }));
        }
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        Net.get("/market", (res, err) -> {
            if (err != null) { list.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            for (int i = 0; i < a.length(); i++) {
                final JSONObject it = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, "[" + Upload.label(it.optString("type")) + "] " + it.optString("name"), 14, Color.WHITE, true));
                c.addView(Ui.text(this, it.optLong("price") + " Anicoin  •  terjual " + it.optLong("sold") + "  •  oleh " + it.optString("by"), 11.5f, Ui.MUTED, false));
                LinearLayout row = new LinearLayout(this);
                if (Upload.allowed(it.optString("type"))) {
                    row.addView(mini("Hapus", new Runnable() {
                        @Override public void run() { Net.delete("/market/items/" + it.optLong("id"), ok("Dihapus.", new Runnable() {
                            @Override public void run() { content.removeAllViews(); tabMarket(); } })); }
                    }));
                }
                if (isAdmin()) {
                    final EditText pr = field("Harga baru", InputType.TYPE_CLASS_NUMBER);
                    row.addView(mini("Ubah harga", new Runnable() {
                        @Override public void run() {
                            long v = num(pr);
                            if (v < 0) { toast("Isi harga di kolom di bawah."); return; }
                            Net.put("/market/items/" + it.optLong("id"), j("price", v), ok("Harga diubah.", new Runnable() {
                                @Override public void run() { content.removeAllViews(); tabMarket(); } }));
                        }
                    }));
                    c.addView(row);
                    c.addView(pr);
                } else c.addView(row);
                list.addView(c);
            }
        });
    }

    private void tabUpdate() {
        content.addView(Rows.note(this, "Pengguna akan melihat pemberitahuan ini saat membuka aplikasi, lengkap dengan tombol menuju link."));
        final EditText ver = field("Versi (mis. 0.9.0)", InputType.TYPE_CLASS_TEXT);
        final EditText title = field("Judul", InputType.TYPE_CLASS_TEXT);
        final EditText text = field("Isi pemberitahuan", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        final EditText link = field("Link update (https://...)", InputType.TYPE_CLASS_TEXT);
        content.addView(ver);
        content.addView(title);
        content.addView(text);
        content.addView(link);
        content.addView(Rows.button(this, "Umumkan update", new Runnable() {
            @Override public void run() {
                Net.put("/admin/update", j("version", ver.getText().toString().trim(), "title", title.getText().toString().trim(),
                        "text", text.getText().toString().trim(), "link", link.getText().toString().trim()), ok("Update diumumkan.", null));
            }
        }));
        content.addView(Rows.softButton(this, "Hapus pemberitahuan", new Runnable() {
            @Override public void run() { Net.put("/admin/update", j("clear", true), ok("Dihapus.", null)); }
        }));
    }

    private void tabAudit() {
        Net.get("/admin/audit", (res, err) -> {
            if (err != null) { content.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a.length() == 0) content.addView(Rows.note(this, "Belum ada aktivitas."));
            for (int i = 0; i < a.length(); i++) {
                JSONObject x = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, x.optString("action"), 12.5f, Color.WHITE, true));
                c.addView(Ui.text(this, x.optString("by") + "  •  " + Ui.ago(x.optLong("time")), 11, Ui.MUTED, false));
                content.addView(c);
            }
        });
    }

    private void tabSettings() {
        Net.get("/admin/settings", (res, err) -> {
            if (err != null) { content.addView(Rows.note(this, "Gagal: " + err)); return; }
            final JSONObject st = res.optJSONObject("settings");
            final boolean sup = isSuper();
            if (!sup) content.addView(Rows.note(this, "Hanya Super Admin yang bisa mengubah pengaturan."));
            String[][] toggles = {{"registerOpen", "Pendaftaran akun baru"}, {"chatOpen", "Global Chat"}, {"commentsOpen", "Komentar episode"}, {"gaOpen", "Giveaway di chat"}, {"voiceOpen", "Voice room"}, {"nobarOpen", "Nobar"}, {"ytOpen", "Bot musik: YouTube"}, {"spotifyOpen", "Bot musik: Spotify"}};
            for (final String[] t : toggles) {
                final boolean on = st.optBoolean(t[0], true);
                LinearLayout c = card();
                c.addView(Ui.text(this, t[1] + ": " + (on ? "BUKA" : "TUTUP"), 14, Color.WHITE, true));
                if (sup) c.addView(mini(on ? "Tutup" : "Buka", new Runnable() {
                    @Override public void run() {
                        Net.put("/admin/settings", j(t[0], !on), ok("Tersimpan.", new Runnable() {
                            @Override public void run() { content.removeAllViews(); tabSettings(); }
                        }));
                    }
                }));
                content.addView(c);
            }
            String[][] nums = {{"minCoins", "Anicoin per menit nonton"}, {"minExp", "EXP per menit nonton"}, {"dayCoinCap", "Batas Anicoin nonton per hari"},
                    {"dayExpCap", "Batas EXP nonton per hari"}, {"dailyCoins", "Anicoin absen harian"}, {"clanPrice", "Harga membuat clan (Anicoin)"}, {"clanRenamePrice", "Harga ganti nama / tag clan (Anicoin)"}, {"backupHours", "Backup otomatis tiap berapa jam"},
                    {"premiumPrice", "Donasi minimal untuk Premium 30 hari (Rp)"},
                    {"gaTax", "Giveaway: pajak admin (%)"}, {"gaPremiumDayPrice", "Giveaway: harga 1 hari premium (Anicoin)"}, {"gaMaxWinners", "Giveaway: maksimal pemenang"}, {"gaExpPerPremiumDay", "Giveaway: EXP pembuat per 1 hari premium"}, {"gaCoinsPerExp", "Giveaway: koin yang dibagikan per 1 EXP pembuat"}, {"gaExpDailyCap", "Giveaway: batas EXP pembuat per hari"}, {"gaMinutes", "Giveaway: durasi (menit)"}, {"voiceMax", "Voice/Nobar: maksimal orang per room"}};
            for (final String[] t : nums) {
                LinearLayout c = card();
                c.addView(Ui.text(this, t[1], 13, Color.WHITE, true));
                final EditText e = field(t[1], InputType.TYPE_CLASS_NUMBER);
                e.setText(String.valueOf(st.optLong(t[0])));
                c.addView(e);
                if (sup) c.addView(mini("Simpan", new Runnable() {
                    @Override public void run() {
                        long v = num(e);
                        if (v < 0) { toast("Isi angka."); return; }
                        Net.put("/admin/settings", j(t[0], v), ok("Tersimpan.", null));
                    }
                }));
                content.addView(c);
            }
            if (sup) {
                LinearLayout c = card();
                c.addView(Ui.text(this, "Token webhook Trakteer", 13, Color.WHITE, true));
                c.addView(Ui.text(this, "Samakan dengan token di Trakteer > Integrasi > Webhook. URL webhook: alamat-server/webhook/trakteer", 11, Ui.MUTED, false));
                final EditText tk = field("Token", InputType.TYPE_CLASS_TEXT);
                tk.setText(st.optString("trakteerToken"));
                c.addView(tk);
                c.addView(mini("Simpan token", new Runnable() {
                    @Override public void run() { Net.put("/admin/settings", j("trakteerToken", tk.getText().toString().trim()), ok("Tersimpan.", null)); }
                }));
                content.addView(c);
                LinearLayout tn = card();
                tn.addView(Ui.text(this, "Server TURN untuk Voice Room (opsional)", 13, Color.WHITE, true));
                tn.addView(Ui.text(this, "Isi kalau suara tidak nyambung di sebagian jaringan. Contoh alamat: turn:host:3478 (pisahkan dengan koma untuk beberapa).", 11, Ui.MUTED, false));
                final EditText tu = field("Alamat TURN", InputType.TYPE_CLASS_TEXT), tus = field("Username", InputType.TYPE_CLASS_TEXT), tp = field("Password", InputType.TYPE_CLASS_TEXT);
                tu.setText(st.optString("turnUrl")); tus.setText(st.optString("turnUser")); tp.setText(st.optString("turnPass"));
                tn.addView(tu); tn.addView(tus); tn.addView(tp);
                tn.addView(mini("Simpan TURN", new Runnable() {
                    @Override public void run() {
                        JSONObject o = new JSONObject();
                        try { o.put("turnUrl", tu.getText().toString().trim()).put("turnUser", tus.getText().toString().trim()).put("turnPass", tp.getText().toString().trim()); } catch (Exception ignored) { }
                        Net.put("/admin/settings", o, ok("Tersimpan.", null));
                    }
                }));
                content.addView(tn);
                LinearLayout spc = card();
                spc.addView(Ui.text(this, "Spotify (pencarian lagu untuk bot musik)", 13, Color.WHITE, true));
                spc.addView(Ui.text(this, "Client ID dan Secret dari developer.spotify.com. Aktifkan juga saklar \"Bot musik: Spotify\" di atas. Secret tidak ditampilkan lagi setelah disimpan.", 11, Ui.MUTED, false));
                final EditText spi = field("Client ID", InputType.TYPE_CLASS_TEXT), sps = field("Client Secret (kosongkan jika tidak diubah)", InputType.TYPE_CLASS_TEXT);
                spi.setText(st.optString("spotifyId"));
                spc.addView(spi); spc.addView(sps);
                spc.addView(mini("Simpan Spotify", new Runnable() {
                    @Override public void run() {
                        JSONObject o = new JSONObject();
                        try { o.put("spotifyId", spi.getText().toString().trim()); if (!sps.getText().toString().trim().isEmpty()) o.put("spotifySecret", sps.getText().toString().trim()); } catch (Exception ignored) { }
                        Net.put("/admin/settings", o, ok("Tersimpan.", null));
                    }
                }));
                content.addView(spc);
                LinearLayout fc = card();
                fc.addView(Ui.text(this, "Push FCM (notifikasi saat aplikasi mati)", 13, Color.WHITE, true));
                fc.addView(Ui.text(this, "1) Isi seluruh isi google-services.json (Firebase > Project settings > app Android com.anibu.app).\n2) Isi seluruh isi kunci akun layanan (Project settings > Service accounts > Generate new private key). Kunci ini tidak ditampilkan lagi setelah disimpan.\n3) Simpan, buka aplikasi versi baru di HP, lalu tekan Tes push dan tutup aplikasinya.", 11, Ui.MUTED, false));
                final EditText fcg = field("Isi google-services.json", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE), fcs = field("Isi kunci akun layanan (kosongkan jika tidak diubah)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                fcg.setMaxLines(4); fcs.setMaxLines(4);
                fc.addView(fcg); fc.addView(fcs);
                fc.addView(mini("Simpan FCM", new Runnable() {
                    @Override public void run() {
                        JSONObject o = new JSONObject();
                        try { if (!fcg.getText().toString().trim().isEmpty()) o.put("fcmGoogleServices", fcg.getText().toString().trim()); if (!fcs.getText().toString().trim().isEmpty()) o.put("fcmServiceAccount", fcs.getText().toString().trim()); } catch (Exception ignored) { }
                        Net.put("/admin/settings", o, ok("Tersimpan.", null));
                    }
                }));
                fc.addView(mini("Tes push ke HP ini", new Runnable() {
                    @Override public void run() {
                        Net.post("/admin/fcm/test", new JSONObject(), (r, e) -> Ui.toast(AdminActivity.this, e != null ? e : "Hasil: " + r.optJSONArray("results") + " — tutup aplikasi, notifikasi akan muncul."));
                    }
                }));
                content.addView(fc);
                if (sup) {
                    final LinearLayout bt = card();
                    bt.addView(Ui.text(this, "Bot AI (tsundere permanen)", 13, Color.WHITE, true));
                    bt.addView(Ui.text(this, "Chat global: awali pesan dengan ! atau balas pesan bot. DM bot: khusus yang punya role. API key tidak ditampilkan lagi setelah disimpan. Kepribadian tsundere terkunci di server.", 11, Ui.MUTED, false));
                    final TextView bst = Ui.text(this, "Memuat…", 12, Ui.MUTED, false);
                    bt.addView(bst);
                    final EditText bk = field("API key (kosongkan jika tidak diubah)", InputType.TYPE_CLASS_TEXT), bn = field("Nama bot", InputType.TYPE_CLASS_TEXT),
                            bb = field("Base URL (mis. https://host/v1)", InputType.TYPE_CLASS_TEXT), bm = field("Model", InputType.TYPE_CLASS_TEXT),
                            bc = field("Jeda per pengguna (detik)", InputType.TYPE_CLASS_NUMBER), bd = field("Batas pesan per pengguna per hari (0 = tanpa batas)", InputType.TYPE_CLASS_NUMBER),
                            bi = field("Maks panjang pesan masuk (karakter)", InputType.TYPE_CLASS_NUMBER), bo = field("Maks panjang jawaban (karakter)", InputType.TYPE_CLASS_NUMBER),
                            bcl = field("Tag clan bot (kosongkan = tanpa clan)", InputType.TYPE_CLASS_TEXT);
                    bt.addView(bk); bt.addView(bn); bt.addView(bb); bt.addView(bm); bt.addView(bc); bt.addView(bd); bt.addView(bi); bt.addView(bo); bt.addView(bcl);
                    final TextView blog = Ui.text(this, "", 11, Ui.MUTED, false);
                    final boolean[] on = {false, true, true};
                    final Runnable[] load = new Runnable[1];
                    load[0] = new Runnable() {
                        @Override public void run() {
                            Net.get("/admin/bot", (r, e) -> {
                                if (e != null || r == null) { bst.setText("Gagal memuat: " + e); return; }
                                JSONObject o = r.optJSONObject("bot"); if (o == null) return;
                                on[0] = o.optBoolean("on"); on[1] = o.optBoolean("chat"); on[2] = o.optBoolean("dm");
                                bst.setText("Status: " + (on[0] ? "AKTIF" : "MATI") + " | chat global: " + (on[1] ? "ya" : "tidak") + " | DM: " + (on[2] ? "ya" : "tidak") + " | API key: " + (o.optBoolean("hasKey") ? "terisi" : "kosong") + " | foto: " + (o.optBoolean("hasPhoto") ? "ada" : "belum"));
                                bn.setText(o.optString("name")); bb.setText(o.optString("base")); bm.setText(o.optString("model"));
                                bc.setText(String.valueOf(o.optInt("cooldown"))); bd.setText(String.valueOf(o.optInt("daily")));
                                bi.setText(String.valueOf(o.optInt("maxIn"))); bcl.setText(o.optString("clan")); bo.setText(String.valueOf(o.optInt("maxOut")));
                                org.json.JSONArray lg = r.optJSONArray("log"); StringBuilder sb = new StringBuilder("Log error terakhir:");
                                if (lg == null || lg.length() == 0) sb.append(" (kosong)");
                                else for (int i = 0; i < lg.length(); i++) { JSONObject x = lg.optJSONObject(i); if (x != null) sb.append("\n• ").append(x.optString("msg")); }
                                blog.setText(sb.toString());
                            });
                        }
                    };
                    bt.addView(mini("Hidup / matikan bot", new Runnable() { @Override public void run() { Net.put("/admin/bot", j("botOn", !on[0]), ok("Tersimpan.", load[0])); } }));
                    bt.addView(mini("Aktif/nonaktif di chat global", new Runnable() { @Override public void run() { Net.put("/admin/bot", j("botChat", !on[1]), ok("Tersimpan.", load[0])); } }));
                    bt.addView(mini("Aktif/nonaktif di DM", new Runnable() { @Override public void run() { Net.put("/admin/bot", j("botDm", !on[2]), ok("Tersimpan.", load[0])); } }));
                    bt.addView(mini("Simpan pengaturan bot", new Runnable() {
                        @Override public void run() {
                            JSONObject o = j("botName", bn.getText().toString().trim(), "botBase", bb.getText().toString().trim(), "botModel", bm.getText().toString().trim(),
                                    "botCooldown", bc.getText().toString().trim(), "botDaily", bd.getText().toString().trim(), "botMaxIn", bi.getText().toString().trim(), "botMaxOut", bo.getText().toString().trim(), "botClan", bcl.getText().toString().trim());
                            try { if (!bk.getText().toString().trim().isEmpty()) o.put("botKey", bk.getText().toString().trim()); } catch (Exception ignored) { }
                            Net.put("/admin/bot", o, ok("Tersimpan.", load[0]));
                        }
                    }));
                    bt.addView(mini("Ganti foto bot", new Runnable() {
                        @Override public void run() {
                            Upload.pickImage(AdminActivity.this, uri -> {
                                try { String b64 = Profiles.encodePhoto(AdminActivity.this, uri); Net.put("/admin/bot", j("botPhoto", b64), ok("Foto bot diganti.", load[0])); }
                                catch (Exception ex) { Ui.toast(AdminActivity.this, ex.getMessage() == null ? "Foto gagal dibaca." : ex.getMessage()); }
                            });
                        }
                    }));
                    bt.addView(mini("Hapus foto bot", new Runnable() { @Override public void run() { Net.put("/admin/bot", j("botPhoto", ""), ok("Foto dihapus.", load[0])); } }));
                    bt.addView(mini("Tes bot", new Runnable() {
                        @Override public void run() {
                            Net.post("/admin/bot/test", new JSONObject(), (r, e) -> { Ui.toast(AdminActivity.this, e != null ? e : "Bot: " + r.optString("reply")); load[0].run(); });
                        }
                    }));
                    bt.addView(mini("Hapus log", new Runnable() { @Override public void run() { Net.put("/admin/bot", j("clearLog", true), ok("Log dihapus.", load[0])); } }));
                    bt.addView(blog);
                    content.addView(bt);
                    load[0].run();
                }
                LinearLayout wm = card();
                wm.addView(Ui.text(this, "Film (Watchmode)", 13, Color.WHITE, true));
                wm.addView(Ui.text(this, "API key dari watchmode.com. Tidak ditampilkan lagi setelah disimpan. Wilayah: kode negara dipisah koma, mis. ID,US. Kuota gratis terbatas, hasil di-cache 30 hari.", 11, Ui.MUTED, false));
                final EditText wmk = field("API key (kosongkan jika tidak diubah)", InputType.TYPE_CLASS_TEXT), wmr = field("Wilayah (mis. ID,US)", InputType.TYPE_CLASS_TEXT);
                wmr.setText(st.optString("watchmodeRegions", "US"));
                wm.addView(wmk); wm.addView(wmr);
                wm.addView(mini("Simpan Film", new Runnable() {
                    @Override public void run() {
                        JSONObject o = new JSONObject();
                        try { o.put("watchmodeRegions", wmr.getText().toString().trim()); if (!wmk.getText().toString().trim().isEmpty()) o.put("watchmodeKey", wmk.getText().toString().trim()); } catch (Exception ignored) { }
                        Net.put("/admin/settings", o, ok("Tersimpan.", null));
                    }
                }));
                content.addView(wm);
                LinearLayout tg = card();
                tg.addView(Ui.text(this, "Backup otomatis ke Telegram", 13, Color.WHITE, true));
                tg.addView(Ui.text(this, "Isi token bot (dari @BotFather), ID Telegram kamu (angka) dan username. Jangan lupa tekan Start di bot kamu dulu.", 11, Ui.MUTED, false));
                final EditText tgTok = field("Token bot (kosongkan jika tidak diubah)", InputType.TYPE_CLASS_TEXT);
                final EditText tgId = field("ID Telegram owner", InputType.TYPE_CLASS_TEXT);
                final EditText tgUsr = field("Username Telegram owner", InputType.TYPE_CLASS_TEXT);
                tgId.setText(st.optString("tgChatId"));
                tgUsr.setText(st.optString("tgUser"));
                tg.addView(tgTok);
                tg.addView(tgId);
                tg.addView(tgUsr);
                LinearLayout tgRow = new LinearLayout(this);
                tgRow.addView(mini("Simpan", new Runnable() {
                    @Override public void run() {
                        JSONObject o = j("tgChatId", tgId.getText().toString().trim(), "tgUser", tgUsr.getText().toString().trim());
                        try { if (!tgTok.getText().toString().trim().isEmpty()) o.put("tgToken", tgTok.getText().toString().trim()); } catch (Exception ignored) { }
                        Net.put("/admin/settings", o, ok("Tersimpan.", null));
                    }
                }));
                tgRow.addView(mini("Backup sekarang", new Runnable() {
                    @Override public void run() {
                        Net.post("/admin/backup", null, (r2, e2) -> toast(e2 != null ? e2 : r2.optString("msg")));
                    }
                }));
                tg.addView(tgRow);
                content.addView(tg);
                Net.centralGet("/public/server-config", (cfg, cfgErr) -> {
                    if (cfgErr != null) {
                        content.addView(Rows.note(this, "Konfigurasi server pusat tidak dapat dimuat: " + cfgErr));
                        return;
                    }
                    LinearLayout serverCard = card();
                    serverCard.addView(Ui.text(this, "Alamat server aktif untuk semua anggota", 13, Color.WHITE, true));
                    serverCard.addView(Ui.text(this, "Anggota baru akan otomatis memakai alamat ini. Kamu bisa menggantinya kapan saja; anggota tidak perlu mengisi alamat server.", 11, Ui.MUTED, false));
                    final EditText serverAddress = field("https://domain:port atau http://domain:port", InputType.TYPE_CLASS_TEXT);
                    serverAddress.setText(cfg.optString("activeServer"));
                    serverCard.addView(serverAddress);
                    serverCard.addView(mini("Simpan untuk semua anggota", new Runnable() {
                        @Override public void run() {
                            String value = serverAddress.getText().toString().trim();
                            if (value.isEmpty()) { toast("Alamat server tidak boleh kosong."); return; }
                            Net.centralPut("/admin/server-config", j("activeServer", value), (saved, saveErr) -> {
                                if (saveErr != null) { toast("Gagal menyimpan: " + saveErr); return; }
                                Net.applyCentralServer(saved.optString("activeServer", value));
                                toast("Alamat server pusat berhasil diperbarui.");
                            });
                        }
                    }));
                    content.addView(serverCard, 0);
                });
            }
        });
    }

    // ------------------------------------------------------------------- chat

    private void tabChat() {
        content.addView(Rows.note(this, "40 pesan terbaru. Hapus pesan yang melanggar, atau blokir pengirimnya dari tab Pengguna."));
        if (isAdmin()) content.addView(Rows.softButton(this, "Bersihkan seluruh Global Chat", new Runnable() {
            @Override public void run() {
                new android.app.AlertDialog.Builder(AdminActivity.this).setTitle("Hapus semua pesan?")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus semua", (d, w) -> Net.post("/admin/chat/clear", null, ok("Chat dibersihkan.", new Runnable() {
                            @Override public void run() { content.removeAllViews(); tabChat(); } }))).show();
            }
        }));
        Net.get("/chat", (res, err) -> {
            if (err != null) { content.addView(Rows.note(this, "Gagal: " + err)); return; }
            JSONArray a = res.optJSONArray("messages");
            for (int i = a.length() - 1; i >= 0 && i >= a.length() - 40; i--) {
                final JSONObject m = a.optJSONObject(i);
                final LinearLayout c = card();
                c.addView(Ui.text(this, m.optString("name"), 13, 0xFFA5A5A5, true));
                c.addView(Ui.text(this, m.optString("text"), 13.5f, Color.WHITE, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() { Net.delete("/chat/" + m.optString("id"), ok("Dihapus.", new Runnable() {
                        @Override public void run() { content.removeAllViews(); tabChat(); } })); }
                }));
                r.addView(mini("Blokir pengirim", new Runnable() {
                    @Override public void run() { Net.put("/admin/users/" + m.optString("uid"), j("banned", true), ok("Diblokir.", null)); }
                }));
                c.addView(r);
                content.addView(c);
            }
        });
    }

    // ---------------------------------------------- reports + suggestions

    private void tabInbox(final String coll) {
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        loadInbox(coll, list);
    }

    private void loadInbox(final String coll, final LinearLayout list) {
        list.removeAllViews();
        Net.get("/admin/" + coll, (res, err) -> {
            list.removeAllViews();
            if (err != null) { list.addView(Rows.note(this, "Gagal memuat: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a.length() == 0) { list.addView(Rows.note(this, "Belum ada masuk.")); return; }
            for (int i = 0; i < a.length(); i++) {
                final JSONObject d = a.optJSONObject(i);
                final boolean done = "done".equals(d.optString("status"));
                boolean rep = coll.equals("reports");
                LinearLayout c = card();
                c.addView(Ui.text(this, (rep ? "[" + d.optString("type") + "] " : "") + d.optString("name")
                        + (done ? "  (selesai)" : ""), 13.5f, Color.WHITE, true));
                if (rep) {
                    c.addView(Ui.text(this, "Yang dilaporkan: " + d.optString("target"), 12.5f, 0xFFCECECE, false));
                    c.addView(Ui.text(this, "Alasan: " + d.optString("reason"), 12.5f, 0xFFCECECE, false));
                } else {
                    c.addView(Ui.text(this, d.optString("text"), 12.5f, 0xFFCECECE, false));
                }
                LinearLayout r = new LinearLayout(this);
                r.addView(mini(done ? "Buka lagi" : "Tandai selesai", new Runnable() {
                    @Override public void run() {
                        Net.put("/admin/" + coll + "/" + d.optString("id"), j("status", done ? "open" : "done"),
                                ok(null, new Runnable() { @Override public void run() { loadInbox(coll, list); } }));
                    }
                }));
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        Net.delete("/admin/" + coll + "/" + d.optString("id"),
                                ok(null, new Runnable() { @Override public void run() { loadInbox(coll, list); } }));
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }

    // ------------------------------------------------------------------ users

    private void tabUsers() {
        final EditText q = field("ID, username atau email", InputType.TYPE_CLASS_TEXT);
        content.addView(q);
        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(Rows.button(this, "Cari pengguna", new Runnable() {
            @Override public void run() {
                String s = q.getText().toString().trim();
                if (s.isEmpty()) return;
                Net.get("/admin/users?q=" + android.net.Uri.encode(s), (res, err) -> {
                    results.removeAllViews();
                    if (err != null) { results.addView(Rows.note(AdminActivity.this, "Gagal: " + err)); return; }
                    JSONArray a = res.optJSONArray("users");
                    if (a.length() == 0) { results.addView(Rows.note(AdminActivity.this, "Tidak ditemukan.")); return; }
                    for (int i = 0; i < a.length(); i++) results.addView(userCard(a.optJSONObject(i)));
                });
            }
        }));
        content.addView(results);
    }

    private View userCard(final JSONObject u) {
        final String id = u.optString("id");
        LinearLayout c = card();
        c.addView(Ui.text(this, u.optString("username") + "  •  " + u.optString("email"), 14, Color.WHITE, true));
        c.addView(Ui.text(this, "ID: " + u.optLong("numId") + "   •   peran: " + (u.optString("role").isEmpty() ? "-" : u.optString("role")),
                11.5f, Ui.MUTED, false));
        final boolean verified = u.optBoolean("verified"), banned = u.optBoolean("banned");
        c.addView(Ui.text(this, "Centang: " + (verified ? "ya" : "tidak") + "  •  Diblokir: " + (banned ? "ya" : "tidak"),
                12, 0xFFCCCCCC, false));
        LinearLayout row = new LinearLayout(this);
        row.addView(mini(banned ? "Buka blokir" : "Blokir", new Runnable() {
            @Override public void run() { Net.put("/admin/users/" + id, j("banned", !banned), ok("Tersimpan. Cari lagi untuk memuat ulang.", null)); }
        }));
        if (isAdmin()) {
            row.addView(mini(verified ? "Cabut centang" : "Beri centang", new Runnable() {
                @Override public void run() { Net.put("/admin/users/" + id, j("verified", !verified), ok("Tersimpan.", null)); }
            }));
        }
        row.addView(mini(u.optBoolean("muted") ? "Buka mute" : "Mute 1 jam", new Runnable() {
            @Override public void run() { Net.put("/admin/users/" + id, j("muteMinutes", u.optBoolean("muted") ? 0 : 60), ok("Tersimpan.", null)); }
        }));
        c.addView(row);
        if (isAdmin()) {
            LinearLayout br = new LinearLayout(this);
            br.addView(mini("Blokir HP", new Runnable() {
                @Override public void run() {
                    new android.app.AlertDialog.Builder(AdminActivity.this).setTitle("Blokir perangkat?")
                            .setMessage("HP yang dipakai " + u.optString("username") + " tidak bisa dipakai masuk lagi (berdasarkan ID perangkat, bukan merek).")
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Blokir", (dlg, w) -> Net.post("/admin/users/" + id + "/ban", j("mode", "device"), ok("Perangkat diblokir.", null))).show();
                }
            }));
            br.addView(mini("Akun 1 HP", new Runnable() {
                @Override public void run() {
                    Net.get("/admin/users/" + id + "/linked", (res, err) -> {
                        if (err != null || res == null) { Ui.toast(AdminActivity.this, err == null ? "Gagal memuat." : err); return; }
                        StringBuilder sb = new StringBuilder();
                        if (!res.optBoolean("tracked")) sb.append("ID perangkat akun ini belum tercatat (dia belum membuka versi app terbaru).");
                        else {
                            JSONArray us = res.optJSONArray("users");
                            if (us == null || us.length() == 0) sb.append("Tidak ada akun lain di HP yang sama.");
                            for (int k = 0; us != null && k < us.length(); k++) {
                                JSONObject x = us.optJSONObject(k);
                                sb.append("• ").append(x.optString("username")).append(" (ID ").append(x.optLong("numId")).append(")")
                                  .append(x.optString("role").isEmpty() ? "" : " [" + x.optString("role") + "]")
                                  .append(x.optBoolean("banned") ? " [diblokir]" : "").append("\n  ").append(x.optString("email")).append("\n");
                            }
                            if (res.optBoolean("banned")) sb.append("\nHP ini sedang diblokir.");
                        }
                        new android.app.AlertDialog.Builder(AdminActivity.this).setTitle("Akun di HP yang sama")
                                .setMessage(sb.toString()).setPositiveButton("Tutup", null).show();
                    });
                }
            }));
            br.addView(mini("Buka blokir HP", new Runnable() {
                @Override public void run() { Net.post("/admin/users/" + id + "/ban", j("mode", "unban"), ok("Blokir dibuka.", null)); }
            }));
            br.addView(mini("Hapus akun", new Runnable() {
                @Override public void run() {
                    new android.app.AlertDialog.Builder(AdminActivity.this).setTitle("Hapus akun permanen?")
                            .setMessage(u.optString("username") + " (ID " + u.optLong("numId") + ") akan dihapus dan tidak bisa dikembalikan.")
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Hapus", (dlg, w) -> Net.delete("/admin/users/" + id, ok("Akun dihapus.", null))).show();
                }
            }));
            c.addView(br);
        }
        if (isAdmin()) {
            JSONArray ob = u.optJSONArray("ownedBorders");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; ob != null && i < ob.length(); i++) { if (i > 0) sb.append(", "); sb.append(ob.optString(i)); }
            final EditText borders = field("Border eksklusif (nama file, pisah koma)", InputType.TYPE_CLASS_TEXT);
            borders.setText(sb.toString());
            final EditText clan = field("Tag clan (kosongkan untuk melepas)", InputType.TYPE_CLASS_TEXT);
            clan.setText(u.optString("clanTag"));
            final EditText exp = field("EXP", InputType.TYPE_CLASS_NUMBER), coin = field("Anicoin", InputType.TYPE_CLASS_NUMBER),
                    pts = field("Collection Point", InputType.TYPE_CLASS_NUMBER);
            exp.setText(String.valueOf(u.optLong("exp")));
            coin.setText(String.valueOf(u.optLong("anicoin")));
            pts.setText(String.valueOf(u.optLong("points")));
            c.addView(borders);
            c.addView(clan);
            c.addView(exp);
            c.addView(coin);
            c.addView(pts);
            c.addView(mini("Simpan perubahan", new Runnable() {
                @Override public void run() {
                    JSONArray list = new JSONArray();
                    for (String x : borders.getText().toString().split(",")) if (!x.trim().isEmpty()) list.put(x.trim());
                    JSONObject b = j("ownedBorders", list, "clanTag", clan.getText().toString().trim().toUpperCase());
                    long e = num(exp), a = num(coin), p = num(pts);
                    if (e < 0 || a < 0 || p < 0) { toast("Isi angka yang valid."); return; }
                    try { b.put("exp", e).put("anicoin", a).put("points", p); } catch (Exception ignored) { /* literal keys */ }
                    Net.put("/admin/users/" + id, b, ok("Tersimpan.", null));
                }
            }));
        }
        if (isAdmin()) {
            LinearLayout pr = new LinearLayout(this);
            pr.addView(mini("Premium +30 hari", new Runnable() {
                @Override public void run() { Net.put("/admin/users/" + id, j("premiumDays", 30), ok("Premium ditambah.", null)); }
            }));
            pr.addView(mini("Cabut Premium", new Runnable() {
                @Override public void run() { Net.put("/admin/users/" + id, j("premiumDays", 0), ok("Premium dicabut.", null)); }
            }));
            pr.addView(mini("Tambah waktu (custom)", new Runnable() {
                @Override public void run() {
                    final android.widget.EditText et = new android.widget.EditText(AdminActivity.this);
                    et.setHint("Jumlah, mis. 3");
                    et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                    final android.app.AlertDialog.Builder bd = new android.app.AlertDialog.Builder(AdminActivity.this).setTitle("Tambah Premium (pilih satuan)").setView(et)
                            .setNegativeButton("Menit", null).setNeutralButton("Jam", null).setPositiveButton("Hari", null);
                    final android.app.AlertDialog dlg = bd.create();
                    dlg.show();
                    final int[] mult = {1, 60, 1440};
                    final int[] btn = {android.app.AlertDialog.BUTTON_NEGATIVE, android.app.AlertDialog.BUTTON_NEUTRAL, android.app.AlertDialog.BUTTON_POSITIVE};
                    for (int q = 0; q < 3; q++) {
                        final int m = mult[q];
                        dlg.getButton(btn[q]).setOnClickListener(v -> {
                            double n;
                            try { n = Double.parseDouble(et.getText().toString().trim()); } catch (Exception e) { n = -1; }
                            if (!(n > 0)) { Ui.toast(AdminActivity.this, "Isi angka lebih dari 0."); return; }
                            dlg.dismiss();
                            Net.put("/admin/users/" + id, j("premiumAddMinutes", (long) Math.round(n * m)), ok("Premium ditambah.", null));
                        });
                    }
                }
            }));
            pr.addView(mini("Atur sisa waktu", new Runnable() {
                @Override public void run() {
                    final android.widget.EditText et = new android.widget.EditText(AdminActivity.this);
                    et.setHint("Sisa waktu (hari, boleh 0.5 = 12 jam)");
                    et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                    new android.app.AlertDialog.Builder(AdminActivity.this).setTitle("Atur sisa Premium").setView(et)
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Simpan", (dd, w) -> {
                                double days;
                                try { days = Double.parseDouble(et.getText().toString().trim()); } catch (Exception e) { days = -1; }
                                if (days < 0) { Ui.toast(AdminActivity.this, "Angka tidak valid."); return; }
                                Net.put("/admin/users/" + id, j("premiumSetMinutes", (long) Math.round(days * 1440)), ok("Sisa premium diatur.", null));
                            }).show();
                }
            }));
            c.addView(pr);
        }
        if (isSuper()) {
            final EditText nid = field("ID angka baru", InputType.TYPE_CLASS_NUMBER);
            nid.setText(String.valueOf(u.optLong("numId")));
            c.addView(nid);
            c.addView(mini("Ubah ID", new Runnable() {
                @Override public void run() {
                    long v = num(nid);
                    if (v < 1) { toast("Isi ID angka."); return; }
                    Net.put("/admin/users/" + id, j("numId", v), ok("ID diubah. Cari lagi untuk memuat ulang.", null));
                }
            }));
            final EditText pw = field("Kata sandi baru (reset)", InputType.TYPE_CLASS_TEXT);
            c.addView(pw);
            c.addView(mini("Reset kata sandi", new Runnable() {
                @Override public void run() { Net.put("/admin/users/" + id, j("password", pw.getText().toString()), ok("Kata sandi diubah.", null)); }
            }));
        }
        return c;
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
                Net.put("/admin/clans", j("tag", tg, "name", n, "level", lv, "points", pt),
                        ok("Clan tersimpan.", new Runnable() { @Override public void run() { loadClans(list); } }));
            }
        }));
        content.addView(list);
        loadClans(list);
    }

    private void loadClans(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/clans", (res, err) -> {
            if (err != null) return;
            JSONArray a = res.optJSONArray("clans");
            for (int i = 0; i < a.length(); i++) {
                final JSONObject d = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, d.optString("name") + "  [" + d.optString("tag") + "]", 14, Color.WHITE, true));
                c.addView(Ui.text(this, "Lv. " + d.optLong("level") + "  •  " + d.optLong("points") + " poin  •  "
                        + d.optLong("members") + " anggota", 12, Ui.MUTED, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        Net.delete("/clans/" + d.optString("tag"), ok(null, new Runnable() { @Override public void run() { loadClans(list); } }));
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
                if (t1.isEmpty() || b.isEmpty()) { toast("Isi judul dan isi pengumuman."); return; }
                Net.post("/announcements", j("title", t1, "body", b), ok("Pengumuman terkirim.", new Runnable() {
                    @Override public void run() { title.setText(""); text.setText(""); loadNews(list); }
                }));
            }
        }));
        content.addView(list);
        loadNews(list);
    }

    private void loadNews(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/announcements", (res, err) -> {
            if (err != null) return;
            JSONArray a = res.optJSONArray("items");
            for (int i = 0; i < a.length(); i++) {
                final JSONObject d = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, d.optString("title"), 14, Color.WHITE, true));
                c.addView(Ui.text(this, d.optString("body"), 12.5f, 0xFFCECECE, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        Net.delete("/announcements/" + d.optString("id"), ok(null, new Runnable() { @Override public void run() { loadNews(list); } }));
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }

    // ------------------------------------------------------------------ staff

    private void tabStaff() {
        content.addView(Ui.text(this, "Jadikan staf", 15, Color.WHITE, true));
        final EditText who = field("ID atau email pengguna", InputType.TYPE_CLASS_TEXT);
        content.addView(who);
        final String[] sel = {"moderator"};
        final String[] roles = {"moderator", "admin", "superadmin"};
        LinearLayout chips = new LinearLayout(this);
        final TextView[] cs = new TextView[roles.length];
        for (int i = 0; i < roles.length; i++) {
            final int ix = i;
            cs[i] = Rows.chip(this, roles[i], i == 0);
            cs[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sel[0] = roles[ix];
                    for (int k = 0; k < cs.length; k++) cs[k].setBackground(k == ix
                            ? Ui.round(0xFF565656, 18, 1, 0xFFAFAFAF) : Ui.round(0xCC282828, 18, 1, 0x66555555));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = Ui.dp(8);
            chips.addView(cs[i], lp);
        }
        content.addView(chips);
        final LinearLayout roleList = new LinearLayout(this), devList = new LinearLayout(this);
        roleList.setOrientation(LinearLayout.VERTICAL);
        devList.setOrientation(LinearLayout.VERTICAL);
        content.addView(Rows.button(this, "Jadikan staf", new Runnable() {
            @Override public void run() {
                final String s = who.getText().toString().trim();
                if (s.isEmpty()) return;
                Net.get("/admin/users?q=" + android.net.Uri.encode(s), (res, err) -> {
                    if (err != null) { toast("Gagal: " + err); return; }
                    JSONArray a = res.optJSONArray("users");
                    if (a.length() == 0) { toast("Pengguna tidak ditemukan."); return; }
                    JSONObject u = a.optJSONObject(0);
                    for (int i = 0; i < a.length(); i++) {
                        JSONObject x = a.optJSONObject(i);
                        if (String.valueOf(x.optLong("numId")).equals(s) || x.optString("email").equalsIgnoreCase(s)) u = x;
                    }
                    Net.put("/admin/users/" + u.optString("id"), j("role", sel[0]), ok("Peran tersimpan.", new Runnable() {
                        @Override public void run() { loadRoles(roleList); }
                    }));
                });
            }
        }));
        content.addView(Ui.text(this, "Staf saat ini", 15, Color.WHITE, true));
        content.addView(roleList);
        content.addView(Ui.text(this, "Perangkat staf", 15, Color.WHITE, true));
        content.addView(devList);
        loadRoles(roleList);
        loadDevices(devList);
    }

    private void loadRoles(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/admin/staff", (res, err) -> {
            if (err != null) return;
            JSONArray a = res.optJSONArray("users");
            for (int i = 0; i < a.length(); i++) {
                final JSONObject u = a.optJSONObject(i);
                LinearLayout c = card();
                c.addView(Ui.text(this, u.optString("username") + "  •  ID " + u.optLong("numId") + "  •  " + u.optString("role"), 13.5f, Color.WHITE, true));
                if (u.optLong("numId") != 1) {
                    LinearLayout r = new LinearLayout(this);
                    r.addView(mini("Cabut peran", new Runnable() {
                        @Override public void run() {
                            Net.put("/admin/users/" + u.optString("id"), j("role", ""), ok(null, new Runnable() { @Override public void run() { loadRoles(list); } }));
                        }
                    }));
                    c.addView(r);
                }
                list.addView(c);
            }
        });
    }

    private void loadDevices(final LinearLayout list) {
        list.removeAllViews();
        Net.get("/admin/devices", (res, err) -> {
            if (err != null) return;
            JSONArray a = res.optJSONArray("devices");
            for (int i = 0; i < a.length(); i++) {
                final JSONObject d = a.optJSONObject(i);
                final boolean approved = d.optBoolean("approved");
                LinearLayout c = card();
                c.addView(Ui.text(this, d.optString("name") + " • " + d.optString("platform") + (approved ? "  (disetujui)" : "  (menunggu)"), 13.5f, Color.WHITE, true));
                c.addView(Ui.text(this, d.optString("model"), 11, Ui.MUTED, false));
                LinearLayout r = new LinearLayout(this);
                r.addView(mini(approved ? "Cabut" : "Setujui", new Runnable() {
                    @Override public void run() {
                        Net.put("/admin/devices/" + d.optString("id"), j("approved", !approved), ok(null, new Runnable() { @Override public void run() { loadDevices(list); } }));
                    }
                }));
                r.addView(mini("Hapus", new Runnable() {
                    @Override public void run() {
                        Net.delete("/admin/devices/" + d.optString("id"), ok(null, new Runnable() { @Override public void run() { loadDevices(list); } }));
                    }
                }));
                c.addView(r);
                list.addView(c);
            }
        });
    }
}
