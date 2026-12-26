package com.anibu.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Videos that an admin attached (by link) to a film or drama: viewers get play buttons, admins get an "add video" button. */
final class ExtraEps {
    private ExtraEps() {}

    static void attach(final MainActivity act, final LinearLayout body, final String slug, final String title, final String poster) {
        final String path = android.net.Uri.encode(slug);
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        body.addView(box);
        Net.get("/anime/extra/" + path, (r, e) -> {
            if (r == null) return;
            JSONArray a = r.optJSONArray("eps");
            if (a == null || a.length() == 0) return;
            final ArrayList<String> slugs = new ArrayList<>(), titles = new ArrayList<>();
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) { slugs.add(o.optString("eps_slug")); titles.add(o.optString("eps_title")); } }
            Rows.gap(box, 10);
            box.addView(Ui.text(act, "Tonton (" + slugs.size() + ")", 16, android.graphics.Color.WHITE, true));
            Rows.gap(box, 6);
            for (int i = 0; i < slugs.size(); i++) {
                final int idx = i;
                box.addView(Rows.button(act, "▶  " + titles.get(i), () -> {
                    Intent in = new Intent(act, PlayerActivity.class);
                    in.putExtra("slugs", slugs.toArray(new String[0]));
                    in.putExtra("titles", titles.toArray(new String[0]));
                    in.putExtra("index", idx);
                    in.putExtra("animeSlug", slug);
                    in.putExtra("animeTitle", title);
                    in.putExtra("animePoster", poster);
                    act.startActivity(in);
                }));
            }
        });
        if (Session.isStaff() && ("admin".equals(Session.role) || "superadmin".equals(Session.role)))
            body.addView(Rows.softButton(act, "Tambah video (admin)", () -> dialog(act, path, title, poster)));
    }

    private static void dialog(final MainActivity act, final String path, final String title, final String poster) {
        Net.get("/admin/extra/" + path, (r, e) -> {
            if (e != null || r == null) { Ui.toast(act, e == null ? "Gagal memuat." : e); return; }
            final JSONArray a = r.optJSONArray("eps");
            String[] names = new String[a == null ? 0 : a.length()];
            for (int i = 0; i < names.length; i++) names[i] = a.optJSONObject(i).optString("title");
            new AlertDialog.Builder(act).setTitle("Video (" + names.length + ")")
                    .setItems(names, (d, i) -> {
                        final JSONObject x = a.optJSONObject(i);
                        new AlertDialog.Builder(act).setTitle(x.optString("title")).setItems(new String[]{"Hapus video ini"}, (d2, k) ->
                                Net.delete("/admin/extra/" + path + "/" + x.optLong("id"), (rr, ee) -> Ui.toast(act, ee == null ? "Dihapus. Buka ulang halaman." : ee))).show();
                    })
                    .setNegativeButton("Tutup", null)
                    .setPositiveButton("+ Tambah (link video)", (d, w) -> add(act, path, title, poster)).show();
        });
    }

    private static void add(final MainActivity act, final String path, final String title, final String poster) {
        final EditText t = new EditText(act); t.setHint("Judul (mis. Film lengkap / Episode 1)");
        final EditText u = new EditText(act); u.setHint("Link video (https://…mp4 / m3u8)");
        u.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        final CheckBox nf = new CheckBox(act); nf.setText("Kirim notifikasi ke semua pengguna");
        LinearLayout w = new LinearLayout(act); w.setOrientation(LinearLayout.VERTICAL); w.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        w.addView(t); w.addView(u); w.addView(nf);
        new AlertDialog.Builder(act).setTitle("Tambah video").setView(w).setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, x) -> {
                    try {
                        Net.post("/admin/extra/" + path, new JSONObject().put("title", t.getText().toString().trim()).put("url", u.getText().toString().trim())
                                .put("notify", nf.isChecked()).put("animeTitle", title).put("poster", poster),
                                (r, e) -> Ui.toast(act, e == null ? "Video ditambahkan. Buka ulang halaman." : e));
                    } catch (Exception ignored) { /* nothing to do */ }
                }).show();
    }
}
