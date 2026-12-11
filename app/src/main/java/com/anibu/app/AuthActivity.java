package com.anibu.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class AuthActivity extends Activity {
    private final int BG = 0xFF090711;
    private final int PURPLE = 0xFF9B65F5;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private LinearLayout fields;
    private EditText username, email, password;
    private TextView modeTitle, modeHint, switchMode, submit;
    private boolean registerMode = false;
    private boolean busy = false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        buildUi();
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(18), dp(24), dp(24));
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF100B1D, 0xFF21113A, BG}));
        setContentView(page);

        TextView back = label("‹   Kembali", 14, 0xFFD8C8F4, true);
        page.addView(back);
        back.setOnClickListener(v -> finish());

        TextView brand = label("✦  ANIBU", 15, 0xFFD5B7FF, true);
        brand.setLetterSpacing(.12f);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(70));
        bp.topMargin = dp(22);
        page.addView(brand, bp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(22), dp(20), dp(20));
        panel.setBackground(round(0xE91C172B, 24, 0x886D55A4));
        page.addView(panel, new LinearLayout.LayoutParams(-1, -2));

        modeTitle = label("Selamat datang kembali", 24, Color.WHITE, true);
        panel.addView(modeTitle);
        modeHint = label("Masuk untuk melanjutkan perjalanan anime-mu.", 13, 0xFFBDB1D0, false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(7);
        panel.addView(modeHint, hp);

        fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = dp(24);
        panel.addView(fields, fp);
        rebuildFields();

        submit = label("MASUK", 14, Color.WHITE, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(round(PURPLE, 16, 0xFFD7BCFF));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(52));
        sp.topMargin = dp(20);
        panel.addView(submit, sp);
        submit.setOnClickListener(v -> submitAuth());

        switchMode = label("Belum punya akun?  Daftar", 13, 0xFFD2B8FF, true);
        switchMode.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams swp = new LinearLayout.LayoutParams(-1, dp(48));
        panel.addView(switchMode, swp);
        switchMode.setOnClickListener(v -> {
            registerMode = !registerMode;
            updateMode();
            rebuildFields();
        });

        TextView note = label("Akun dilindungi Firebase Authentication. Jangan bagikan kata sandimu.",
                11, 0xFF9E93B1, false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(18);
        page.addView(note, np);
    }

    private void rebuildFields() {
        fields.removeAllViews();
        if (registerMode) {
            username = input("Nama pengguna", InputType.TYPE_CLASS_TEXT);
            addField(username);
        } else username = null;
        email = input("Email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        addField(email);
        password = input("Kata sandi", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        addField(password);
    }

    private void addField(EditText field) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
        p.bottomMargin = dp(11);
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
        e.setPadding(dp(15), 0, dp(15), 0);
        e.setBackground(round(0xFF120E1E, 14, 0x665F4A91));
        return e;
    }

    private void updateMode() {
        modeTitle.setText(registerMode ? "Buat akun Anibu" : "Selamat datang kembali");
        modeHint.setText(registerMode ? "Daftar untuk membuat profil dan bergabung." :
                "Masuk menggunakan email dan kata sandi.");
        submit.setText(registerMode ? "BUAT AKUN" : "MASUK");
        switchMode.setText(registerMode ? "Sudah punya akun?  Masuk" : "Belum punya akun?  Daftar");
    }

    private void submitAuth() {
        if (busy) return;
        String mail = email.getText().toString().trim();
        String pass = password.getText().toString();
        String name = username == null ? "" : username.getText().toString().trim();
        if (mail.isEmpty() || pass.isEmpty() || (registerMode && name.isEmpty())) {
            toast("Lengkapi semua kolom terlebih dahulu.");
            return;
        }
        if (registerMode && name.length() < 3) {
            toast("Nama pengguna minimal 3 karakter.");
            return;
        }
        if (pass.length() < 6) {
            toast("Kata sandi minimal 6 karakter.");
            return;
        }
        setBusy(true);
        if (registerMode) {
            auth.createUserWithEmailAndPassword(mail, pass).addOnCompleteListener(task -> {
                if (!task.isSuccessful() || auth.getCurrentUser() == null) {
                    setBusy(false);
                    toast(authError(task.getException()));
                    return;
                }
                String uid = auth.getCurrentUser().getUid();
                Map<String, Object> profile = new HashMap<>();
                profile.put("uid", uid);
                profile.put("username", name);
                profile.put("email", mail);
                profile.put("createdAt", System.currentTimeMillis());
                profile.put("exp", 0);
                profile.put("anicoin", 0);
                db.collection("users").document(uid).set(profile, SetOptions.merge())
                        .addOnCompleteListener(save -> {
                            setBusy(false);
                            if (save.isSuccessful()) {
                                toast("Akun berhasil dibuat.");
                                finish();
                            } else toast("Akun dibuat, tetapi profil belum tersimpan. Periksa aturan Firestore.");
                        });
            });
        } else {
            auth.signInWithEmailAndPassword(mail, pass).addOnCompleteListener(task -> {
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
        if (m.contains("no user record") || m.contains("user-not-found") || m.contains("invalid login credentials"))
            return "Email atau kata sandi salah.";
        if (m.contains("network")) return "Koneksi internet bermasalah.";
        return "Gagal: " + e.getMessage();
    }

    private void setBusy(boolean value) {
        busy = value;
        submit.setEnabled(!value);
        submit.setAlpha(value ? .55f : 1f);
        submit.setText(value ? "MEMPROSES…" : (registerMode ? "BUAT AKUN" : "MASUK"));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
}
