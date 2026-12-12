package com.anibu.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

/** Email + password sign in / sign up (Firebase Auth) with a Firestore profile document. */
public class AuthActivity extends Activity {
    private LinearLayout fields;
    private EditText username, email, password;
    private TextView modeTitle, modeHint, switchMode, submit;
    private boolean registerMode = false;
    private boolean busy = false;
    private String keepEmail = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.edgeToEdge(this);
        Session.start();
        if (!Session.available) {
            Toast.makeText(this, "Firebase belum terhubung (cek google-services.json).", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        buildUi();
    }

    private void buildUi() {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Ui.BG);
        frame.addView(new Backdrop(this), new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        frame.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(Ui.dp(24), Ui.dp(14), Ui.dp(24), Ui.dp(24));
        sv.addView(page, new FrameLayout.LayoutParams(-1, -2));
        setContentView(frame);
        Ui.applyInsets(page, Ui.dp(24), Ui.dp(14), Ui.dp(24), Ui.dp(24), null);

        TextView back = Ui.text(this, "‹   Kembali", 14, 0xFFD8C8F4, true);
        back.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        page.addView(back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        LinearLayout brandBox = new LinearLayout(this);
        brandBox.setGravity(Gravity.CENTER);
        brandBox.setOrientation(LinearLayout.VERTICAL);
        brandBox.addView(new CrownMarkView(this), new LinearLayout.LayoutParams(Ui.dp(52), Ui.dp(43)));
        TextView brand = Ui.text(this, "ANIBU", 34, Color.WHITE, true);
        brand.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.ITALIC));
        Ui.gradientText(brand, 130, 0xFFFFFFFF, 0xFFB38CFF);
        brandBox.addView(brand);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(10);
        bp.bottomMargin = Ui.dp(18);
        page.addView(brandBox, bp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(Ui.dp(20), Ui.dp(22), Ui.dp(20), Ui.dp(14));
        panel.setBackground(Ui.round(0xE91C172B, 24, 1, 0x886D55A4));
        page.addView(panel, new LinearLayout.LayoutParams(-1, -2));

        modeTitle = Ui.text(this, "Selamat datang kembali", 24, Color.WHITE, true);
        panel.addView(modeTitle);
        modeHint = Ui.text(this, "Masuk menggunakan email dan kata sandi.", 13, 0xFFBDB1D0, false);
        modeHint.setPadding(0, Ui.dp(7), 0, 0);
        panel.addView(modeHint);

        fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = Ui.dp(22);
        panel.addView(fields, fp);
        rebuildFields();

        submit = Ui.text(this, "MASUK", 14, Color.WHITE, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.grad(new int[]{0xFF8A4DF0, 0xFF5B2BC0}, GradientDrawable.Orientation.LEFT_RIGHT, 16, 1, 0xFFD7BCFF));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, Ui.dp(52));
        sp.topMargin = Ui.dp(14);
        panel.addView(submit, sp);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { submitAuth(); }
        });

        TextView forgot = Ui.text(this, "Lupa kata sandi?", 12.5f, 0xFFB9A4E8, false);
        forgot.setGravity(Gravity.CENTER);
        panel.addView(forgot, new LinearLayout.LayoutParams(-1, Ui.dp(40)));
        forgot.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resetPassword(); }
        });

        switchMode = Ui.text(this, "Belum punya akun?  Daftar", 13, 0xFFD2B8FF, true);
        switchMode.setGravity(Gravity.CENTER);
        panel.addView(switchMode, new LinearLayout.LayoutParams(-1, Ui.dp(44)));
        switchMode.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                keepEmail = email.getText().toString();
                registerMode = !registerMode;
                updateMode();
                rebuildFields();
            }
        });

        TextView note = Ui.text(this, "Akun dilindungi Firebase Authentication. Jangan bagikan kata sandimu.",
                11, 0xFF9E93B1, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, Ui.dp(16), 0, 0);
        page.addView(note);
    }

    private void rebuildFields() {
        fields.removeAllViews();
        if (registerMode) {
            username = input("Nama pengguna", InputType.TYPE_CLASS_TEXT);
            addField(username);
        } else username = null;
        email = input("Email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setText(keepEmail);
        addField(email);
        password = input("Kata sandi", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        addField(password);
    }

    private void addField(EditText field) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Ui.dp(52));
        p.bottomMargin = Ui.dp(11);
        fields.addView(field, p);
    }

    private EditText input(String hint, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(14);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF9E93B1);
        e.setHint(hint);
        e.setInputType(type);
        e.setPadding(Ui.dp(15), 0, Ui.dp(15), 0);
        e.setBackground(Ui.round(0xFF120E1E, 14, 1, 0x665F4A91));
        return e;
    }

    private void updateMode() {
        modeTitle.setText(registerMode ? "Buat akun Anibu" : "Selamat datang kembali");
        modeHint.setText(registerMode ? "Daftar untuk membuat profil dan bergabung." : "Masuk menggunakan email dan kata sandi.");
        submit.setText(registerMode ? "BUAT AKUN" : "MASUK");
        switchMode.setText(registerMode ? "Sudah punya akun?  Masuk" : "Belum punya akun?  Daftar");
    }

    private void resetPassword() {
        String mail = email.getText().toString().trim();
        if (mail.isEmpty()) { toast("Isi emailmu dulu, lalu ketuk Lupa kata sandi."); return; }
        Session.auth.sendPasswordResetEmail(mail).addOnCompleteListener(t ->
                toast(t.isSuccessful() ? "Tautan reset kata sandi dikirim ke emailmu." : authError(t.getException())));
    }

    private void submitAuth() {
        if (busy) return;
        final String mail = email.getText().toString().trim();
        final String pass = password.getText().toString();
        final String name = username == null ? "" : username.getText().toString().trim();
        if (mail.isEmpty() || pass.isEmpty() || (registerMode && name.isEmpty())) {
            toast("Lengkapi semua kolom terlebih dahulu.");
            return;
        }
        if (registerMode && (name.length() < 3 || name.length() > 20)) {
            toast("Nama pengguna 3–20 karakter.");
            return;
        }
        if (pass.length() < 6) {
            toast("Kata sandi minimal 6 karakter.");
            return;
        }
        setBusy(true);
        if (registerMode) {
            Session.auth.createUserWithEmailAndPassword(mail, pass).addOnCompleteListener(task -> {
                FirebaseUser u = Session.auth.getCurrentUser();
                if (!task.isSuccessful() || u == null) {
                    setBusy(false);
                    toast(authError(task.getException()));
                    return;
                }
                Map<String, Object> profile = new HashMap<>();
                profile.put("uid", u.getUid());
                profile.put("username", name);
                profile.put("email", mail);
                profile.put("createdAt", System.currentTimeMillis());
                profile.put("exp", 0);
                profile.put("anicoin", 0);
                profile.put("points", 0);
                profile.put("bio", "");
                profile.put("clanTag", "");
                profile.put("verified", false);
                profile.put("banned", false);
                u.sendEmailVerification();
                Session.db.collection("users").document(u.getUid()).set(profile, SetOptions.merge())
                        .addOnCompleteListener(save -> {
                            setBusy(false);
                            toast(save.isSuccessful()
                                    ? "Akun dibuat. Cek emailmu untuk verifikasi."
                                    : "Akun dibuat, tetapi profil belum tersimpan. Periksa aturan Firestore.");
                            finish();
                        });
            });
        } else {
            Session.auth.signInWithEmailAndPassword(mail, pass).addOnCompleteListener(task -> {
                setBusy(false);
                if (task.isSuccessful()) {
                    toast("Berhasil masuk.");
                    finish();
                } else toast(authError(task.getException()));
            });
        }
    }

    private String authError(Exception e) {
        if (e == null) return "Autentikasi gagal. Coba lagi.";
        String m = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        if (m.contains("already in use")) return "Email sudah terdaftar.";
        if (m.contains("badly formatted")) return "Format email tidak valid.";
        if (m.contains("no user record") || m.contains("user-not-found") || m.contains("invalid login credentials")
                || m.contains("credential is incorrect") || m.contains("password is invalid") || m.contains("supplied auth credential"))
            return "Email atau kata sandi salah.";
        if (m.contains("network")) return "Koneksi internet bermasalah.";
        if (m.contains("too many")) return "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi.";
        return "Gagal: " + e.getMessage();
    }

    private void setBusy(boolean value) {
        busy = value;
        submit.setEnabled(!value);
        submit.setAlpha(value ? .55f : 1f);
        submit.setText(value ? "MEMPROSES…" : (registerMode ? "BUAT AKUN" : "MASUK"));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
