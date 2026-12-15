package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** The "+" menu in Global Chat: create a giveaway, and the comic banner where everyone grabs it. */
final class Giveaway {
    private Giveaway() {}
    private static final Handler H = new Handler(Looper.getMainLooper());

    static void plusMenu(final MainActivity act) {
        if (!Session.loggedIn()) { Ui.toast(act, "Masuk dulu."); return; }
        final String[] items = {"🎁 Giveaway (koin / premium)"};
        new AlertDialog.Builder(act).setTitle("Buat apa?").setItems(items, (d, i) -> create(act)).show();
    }

    private static void create(final MainActivity act) {
        LinearLayout f = new LinearLayout(act);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        final boolean[] premium = {false};
        final TextView kind = Ui.text(act, "Hadiah: KOIN  (ketuk untuk ganti ke Premium)", 13, 0xFF222222, true);
        kind.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        f.addView(kind);
        final EditText amount = new EditText(act), winners = new EditText(act);
        amount.setHint("Koin per orang");
        winners.setHint("Jumlah pemenang");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER);
        winners.setInputType(InputType.TYPE_CLASS_NUMBER);
        f.addView(amount);
        f.addView(winners);
        TextView note = Ui.text(act, "Pajak admin dipotong dari kamu (pembuat). Yang tercepat menekan AMBIL yang dapat. Sisa hadiah dikembalikan jika waktu habis.", 11.5f, 0xFF555555, false);
        note.setPadding(0, Ui.dp(8), 0, 0);
        f.addView(note);
        kind.setOnClickListener(v -> {
            premium[0] = !premium[0];
            kind.setText(premium[0] ? "Hadiah: PREMIUM  (ketuk untuk ganti ke Koin)" : "Hadiah: KOIN  (ketuk untuk ganti ke Premium)");
            amount.setHint(premium[0] ? "Hari premium per orang" : "Koin per orang");
        });
        new AlertDialog.Builder(act).setTitle("🎁 Buat Giveaway").setView(f).setNegativeButton("Batal", null)
                .setPositiveButton("Buat", (d, w) -> {
                    try {
                        JSONObject b = new JSONObject().put("kind", premium[0] ? "premium" : "coin")
                                .put("amount", Long.parseLong(amount.getText().toString().trim()))
                                .put("winners", Long.parseLong(winners.getText().toString().trim()));
                        Net.post("/giveaways", b, (res, err) -> {
                            if (err != null) Ui.toast(act, err); else { Ui.toast(act, "Giveaway dibuat!"); ChatRepo.fetch(); }
                        });
                    } catch (Exception e) { Ui.toast(act, "Isi angka dengan benar."); }
                }).show();
    }

    /** Fills [box] with active giveaways and refreshes every few seconds while it stays attached. */
    static void attach(final MainActivity act, final LinearLayout box) {
        final Runnable[] loop = new Runnable[1];
        loop[0] = new Runnable() {
            @Override public void run() {
                if (!box.isAttachedToWindow()) return;
                refresh(act, box);
                H.postDelayed(this, 5000);
            }
        };
        box.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { H.removeCallbacks(loop[0]); H.post(loop[0]); }
            @Override public void onViewDetachedFromWindow(View v) { H.removeCallbacks(loop[0]); }
        });
    }

    private static void refresh(final MainActivity act, final LinearLayout box) {
        if (!Session.loggedIn()) return;
        Net.get("/giveaways", (res, err) -> {
            if (res == null) return;
            box.removeAllViews();
            JSONArray a = res.optJSONArray("items");
            for (int i = 0; a != null && i < a.length(); i++) {
                final JSONObject g = a.optJSONObject(i);
                boolean over = g.optBoolean("done");
                if (over && g.optJSONArray("claimed").length() == 0) continue;
                LinearLayout card = new LinearLayout(act);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
                card.setBackground(Ui.glass(6, false));
                String prize = "coin".equals(g.optString("kind")) ? g.optLong("amount") + " KOIN" : g.optLong("amount") + " HARI PREMIUM";
                TextView t = Ui.text(act, "🎁 GIVEAWAY dari " + g.optString("byName") + "  ·  " + prize, 13.5f, Color.WHITE, true);
                t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                card.addView(t);
                JSONArray cl = g.optJSONArray("claimed");
                StringBuilder who = new StringBuilder();
                for (int k = 0; cl != null && k < cl.length(); k++) who.append(k > 0 ? ", " : "").append(cl.optString(k));
                String sub = over ? "SELESAI · Pemenang: " + (who.length() == 0 ? "-" : who) : "Sisa " + g.optInt("left") + " dari " + g.optInt("winners") + (who.length() == 0 ? "" : " · Sudah ambil: " + who);
                card.addView(Ui.text(act, sub, 11.5f, 0xFFCCCCCC, false));
                if (!over && !g.optBoolean("mine") && !g.optBoolean("got")) {
                    TextView take = Ui.text(act, "AMBIL!", 15, Color.BLACK, true);
                    take.setGravity(Gravity.CENTER);
                    take.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                    take.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
                    take.setBackground(Ui.round(Color.WHITE, 6, 2.5f, Color.BLACK));
                    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
                    tp.topMargin = Ui.dp(8);
                    card.addView(take, tp);
                    take.setOnClickListener(v -> {
                        take.setEnabled(false);
                        Net.post("/giveaways/" + g.optString("id") + "/claim", new JSONObject(), (r2, e2) -> {
                            Ui.toast(act, e2 != null ? e2 : "🎉 Kamu dapat hadiahnya!");
                            refresh(act, box);
                        });
                    });
                } else if (g.optBoolean("got")) card.addView(Ui.text(act, "✅ Kamu sudah mengambil", 12, 0xFF9AF0A0, true));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(Ui.dp(12), Ui.dp(4), Ui.dp(12), Ui.dp(4));
                box.addView(card, lp);
            }
        });
    }
}
