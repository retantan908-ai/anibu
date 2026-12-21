package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.util.Base64;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.ArrayAdapter;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** "Upload file" flow for market items: pick a file, name it, set a price, send it to the server. */
final class Upload {
    private static final int REQ = 7421;
    private static Runnable none;
    private static Picked cb;

    interface Picked { void on(String base64); }

    private Upload() {}

    static final String[] TYPES = {"border", "badge", "nameFx", "sticker"};
    static final String[] TYPE_LABEL = {"Border avatar", "Badge", "Efek nama", "Stiker"};

    interface UriCb { void on(Uri u); }
    private static UriCb uriCb;

    /** Pick one image from the gallery and hand back its Uri (no base64, used for chat photos). */
    static void pickImage(Activity a, UriCb c) {
        uriCb = c;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        a.startActivityForResult(Intent.createChooser(i, "Pilih foto"), 7423);
    }

    static boolean onResult(Activity a, int req, int res, Intent d) {
        if (req == 7423) {
            UriCb c = uriCb;
            uriCb = null;
            if (res == Activity.RESULT_OK && d != null && d.getData() != null && c != null) c.on(d.getData());
            return true;
        }
        if (req != REQ) return false;
        Picked c = cb;
        cb = null;
        if (res == Activity.RESULT_OK && d != null && d.getData() != null && c != null) {
            try { c.on(read(a, d.getData())); } catch (Exception e) { Ui.toast(a, e.getMessage() == null ? "File gagal dibaca." : e.getMessage()); }
        }
        return true;
    }

    private static String read(Activity a, Uri uri) throws Exception {
        try (InputStream in = a.getContentResolver().openInputStream(uri)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 2621440) throw new Exception("File terlalu besar (maks 2,5 MB). Kecilkan dulu.");
            }
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        }
    }

    /** Whole flow for one item type. [done] runs after the server accepted the item. */
    static void form(final Activity a, final String type, final Runnable done) {
        if (type.equals("nameFx")) { details(a, type, null, done); return; }
        cb = new Picked() {
            @Override public void on(String b64) { details(a, type, b64, done); }
        };
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { a.startActivityForResult(Intent.createChooser(i, "Pilih file gambar (PNG/GIF/WebP)"), REQ); }
        catch (Exception e) { Ui.toast(a, "Tidak ada aplikasi untuk memilih file."); }
    }

    private static void details(final Activity a, final String type, final String b64, final Runnable done) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        final EditText name = new EditText(a);
        name.setHint("Nama barang");
        name.setSingleLine(true);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(30)});
        box.addView(name);
        final EditText price = new EditText(a);
        price.setHint("Harga (Anicoin, 0 = gratis)");
        price.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(price);
        final Spinner fx = new Spinner(a);
        if (type.equals("nameFx")) {
            fx.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, Fx.LABELS));
            box.addView(fx);
        }
        new AlertDialog.Builder(a).setTitle("Upload " + label(type)).setView(box)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Kirim", (d, w) -> {
                    try {
                        JSONObject b = new JSONObject().put("type", type).put("name", name.getText().toString().trim())
                                .put("price", price.getText().toString().trim().isEmpty() ? 0 : Long.parseLong(price.getText().toString().trim()));
                        if (b64 != null) b.put("data", b64);
                        if (type.equals("nameFx")) b.put("fx", Fx.KEYS[fx.getSelectedItemPosition()]);
                        Net.post("/market/items", b, (res, err) -> {
                            if (err != null) Ui.toast(a, "Gagal: " + err);
                            else { Ui.toast(a, "Barang masuk Market."); if (done != null) done.run(); }
                        });
                    } catch (Exception e) { Ui.toast(a, "Isi nama dan harga dengan benar."); }
                }).show();
    }

    static String label(String type) {
        for (int i = 0; i < TYPES.length; i++) if (TYPES[i].equals(type)) return TYPE_LABEL[i];
        return type;
    }

    /** Which roles may upload a type (mirrors the server). */
    static boolean allowed(String type) {
        return type.equals("badge") || type.equals("sticker") ? Session.isStaff() : Session.isAdmin();
    }
}
