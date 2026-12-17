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
import android.content.Intent;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;

/** Sign in with a Google account (the server verifies the token). Email login stays only for old accounts. */
public class AuthActivity extends Activity {
    private LinearLayout fields;
    private EditText username, email, password;
    private TextView modeTitle, modeHint, switchMode, submit;
    private TextView googleBtn, emailToggle, forgotView;
    private boolean registerMode = false;
    private boolean busy = false;
    private String keepEmail = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Theme.init(this);
        Ui.edgeToEdge(this);
        Session.start(this);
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

        TextView back = Ui.text(this, "‹   Kembali", 14, 0xFFD2D2D2, true);
        back.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        page.addView(back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        LinearLayout brandBox = new LinearLayout(this);
        brandBox.setGravity(Gravity.CENTER);
        brandBox.setOrientation(LinearLayout.VERTICAL);
        brandBox.addView(new CrownMarkView(this), new LinearLayout.LayoutParams(Ui.dp(52), Ui.dp(43)));
        TextView brand = Ui.text(this, "NEXASTREAM", 28, Color.WHITE, true);
        brand.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.ITALIC));
        Ui.gradientText(brand, 130, 0xFFFFFFFF, 0xFFA5A5A5);
        brandBox.addView(brand);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(10);
        bp.bottomMargin = Ui.dp(18);
        page.addView(brandBox, bp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(Ui.dp(20), Ui.dp(22), Ui.dp(20), Ui.dp(14));
        panel.setBackground(Ui.round(0xE91B1B1B, 24, 1, 0x88656565));
        page.addView(panel, new LinearLayout.LayoutParams(-1, -2));

        modeTitle = Ui.text(this, "Selamat datang", 24, Color.WHITE, true);
        panel.addView(modeTitle);
        modeHint = Ui.text(this, "Masuk atau daftar dengan akun Google kamu.", 13, 0xFFB8B8B8, false);
        modeHint.setPadding(0, Ui.dp(7), 0, 0);
        panel.addView(modeHint);

        googleBtn = Ui.text(this, "Lanjutkan dengan Google", 15, 0xFF202124, true);
        googleBtn.setGravity(Gravity.CENTER);
        googleBtn.setBackground(Ui.round(0xFFFFFFFF, 16, 1, 0xFFDADCE0));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, Ui.dp(52));
        gp.topMargin = Ui.dp(22);
        panel.addView(googleBtn, gp);
        googleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startGoogle(); }
        });
        emailToggle = Ui.text(this, "Masuk dengan email (khusus akun lama)", 12.5f, 0xFFB2B2B2, false);
        emailToggle.setGravity(Gravity.CENTER);
        panel.addView(emailToggle, new LinearLayout.LayoutParams(-1, Ui.dp(44)));
        emailToggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean show = fields.getVisibility() != View.VISIBLE;
                fields.setVisibility(show ? View.VISIBLE : View.GONE);
                submit.setVisibility(show ? View.VISIBLE : View.GONE);
                forgotView.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        });

        fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = Ui.dp(22);
        panel.addView(fields, fp);
        rebuildFields();

        submit = Ui.text(this, "MASUK", 14, Color.WHITE, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.grad(new int[]{0xFF727272, 0xFF4A4A4A}, GradientDrawable.Orientation.LEFT_RIGHT, 16, 1, 0xFFCCCCCC));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, Ui.dp(52));
        sp.topMargin = Ui.dp(14);
        panel.addView(submit, sp);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { submitAuth(); }
        });

        TextView forgot = Ui.text(this, "Lupa kata sandi?", 12.5f, 0xFFB2B2B2, false);
        forgotView = forgot;
        fields.setVisibility(View.GONE);
        submit.setVisibility(View.GONE);
        forgot.setVisibility(View.GONE);
        forgot.setGravity(Gravity.CENTER);
        panel.addView(forgot, new LinearLayout.LayoutParams(-1, Ui.dp(40)));
        forgot.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resetPassword(); }
        });

        switchMode = Ui.text(this, "", 1, 0, false);

        TextView note = Ui.text(this, "Akunmu disimpan di server NexaStream. Jangan bagikan kata sandimu.",
                11, 0xFF9A9A9A, false);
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
        e.setHintTextColor(0xFF9A9A9A);
        e.setHint(hint);
        e.setInputType(type);
        e.setPadding(Ui.dp(15), 0, Ui.dp(15), 0);
        e.setBackground(Ui.round(0xFF111111, 14, 1, 0x66585858));
        return e;
    }

    private void updateMode() {
        modeTitle.setText(registerMode ? "Buat akun NexaStream" : "Selamat datang kembali");
        modeHint.setText(registerMode ? "Daftar untuk membuat profil dan bergabung." : "Masuk menggunakan email dan kata sandi.");
        submit.setText(registerMode ? "BUAT AKUN" : "MASUK");
        switchMode.setText(registerMode ? "Sudah punya akun?  Masuk" : "Belum punya akun?  Daftar");
    }

    private void resetPassword() {
        toast("Lupa kata sandi? Minta Super Admin mereset akunmu lewat Admin Panel.");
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
        if (!Net.hasBase()) { ServerDialog.show(this, null); return; }
        setBusy(true);
        Net.Cb done = (res, err) -> {
            setBusy(false);
            if (err != null) { toast(err); return; }
            toast(registerMode ? "Akun dibuat." : "Berhasil masuk.");
            finish();
        };
        if (registerMode) Session.register(mail, pass, name, done);
        else Session.login(mail, pass, done);
    }

    private static final int REQ_GOOGLE = 9001;

    private void startGoogle() {
        if (busy) return;
        if (!Net.hasBase()) { ServerDialog.show(this, null); return; }
        setBusy(true);
        Net.get("/config", (res, err) -> {
            setBusy(false);
            String cid = res == null ? "" : res.optString("googleClientId");
            if (err != null) { toast("Server tidak terjangkau: " + err); return; }
            if (cid.isEmpty()) { toast("Login Google belum diaktifkan di server (isi GOOGLE_CLIENT_ID)."); return; }
            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(cid).requestEmail().build();
            final GoogleSignInClient client = GoogleSignIn.getClient(this, gso);
            client.signOut().addOnCompleteListener(t -> startActivityForResult(client.getSignInIntent(), REQ_GOOGLE));
        });
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_GOOGLE) return;
        try {
            GoogleSignInAccount acct = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            String token = acct.getIdToken();
            if (token == null) { toast("Google tidak memberi token. Cek Web Client ID."); return; }
            setBusy(true);
            Session.loginGoogle(token, (r, e) -> {
                setBusy(false);
                if (e != null) { toast(e); return; }
                toast("Berhasil masuk.");
                finish();
            });
        } catch (ApiException e) {
            toast(e.getStatusCode() == 12501 ? "Login dibatalkan." : e.getStatusCode() == 10
                    ? "Google menolak aplikasi (kode 10): SHA-1 atau Client ID belum cocok." : "Login Google gagal (kode " + e.getStatusCode() + ").");
        }
    }

    private void setBusy(boolean value) {
        busy = value;
        if (googleBtn != null) googleBtn.setAlpha(value ? .55f : 1f);
        submit.setEnabled(!value);
        submit.setAlpha(value ? .55f : 1f);
        submit.setText(value ? "MEMPROSES…" : (registerMode ? "BUAT AKUN" : "MASUK"));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
