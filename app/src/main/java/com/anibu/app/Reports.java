package com.anibu.app;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputFilter;
import android.widget.EditText;

import java.util.HashMap;
import java.util.Map;

/** "Laporkan" dialog: writes into reports/ for staff to review in the admin panel. */
final class Reports {
    private Reports() {}

    static void report(final Context c, final String type, final String target) {
        if (!Session.loggedIn() || Session.me == null) { Ui.toast(c, "Masuk dulu untuk melapor."); return; }
        final EditText in = new EditText(c);
        in.setHint("Alasan laporan");
        in.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
        new AlertDialog.Builder(c).setTitle("Laporkan").setMessage(target.length() > 120 ? target.substring(0, 120) + "…" : target)
                .setView(in).setNegativeButton("Batal", null)
                .setPositiveButton("Kirim", (d, w) -> {
                    String reason = in.getText().toString().trim();
                    if (reason.isEmpty()) { Ui.toast(c, "Isi alasannya dulu."); return; }
                    try {
                        Net.post("/reports", new org.json.JSONObject().put("type", type)
                                .put("target", target.length() > 300 ? target.substring(0, 300) : target).put("reason", reason),
                                (res, err) -> Ui.toast(c, err == null ? "Laporan terkirim." : "Gagal: " + err));
                    } catch (Exception e) { Ui.toast(c, "Gagal mengirim laporan."); }
                }).show();
    }
}
