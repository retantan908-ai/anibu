package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.widget.EditText;

/** Asks for the address of the NexaStream server (the Pterodactyl one), e.g. 123.45.67.89:25565. */
final class ServerDialog {
    private ServerDialog() {}

    static void show(final Activity a, final Runnable done) {
        final EditText in = new EditText(a);
        in.setSingleLine(true);
        in.setHint("contoh: 123.45.67.89:25565");
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        in.setText(Net.base);
        in.setSelection(in.getText().length());
        new AlertDialog.Builder(a).setTitle("Alamat server NexaStream")
                .setMessage("Isi IP:port server Pterodactyl-mu. Semua akun, chat, dan clan disimpan di server itu.")
                .setView(in)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan & tes", (d, w) -> {
                    Net.setBase(in.getText().toString());
                    Net.get("/health", (res, err) -> {
                        Ui.toast(a, err == null ? "Terhubung ke server NexaStream." : err);
                        if (err == null && done != null) done.run();
                    });
                }).show();
    }
}
