package com.anibu.app;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Comic-style giveaway creator and claim cards for Global Chat. */
final class Giveaway {
    private Giveaway() {}
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static int ink() { return Theme.blue ? Color.WHITE : Color.BLACK; }
    private static int paper() { return Theme.blue ? 0xFF0E2248 : Color.WHITE; }
    private static int muted() { return Theme.blue ? 0xFF9DB4D8 : 0xFF5F5F5F; }

    private static LinearLayout panel(Context c) {
        LinearLayout p = new LinearLayout(c);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(14));
        p.setBackground(Ui.round(paper(), 10, 3, ink()));
        return p;
    }

    private static TextView comicButton(Context c, String label, boolean filled) {
        TextView t = Ui.text(c, label, 13.5f, Theme.blue ? Color.WHITE : (filled ? paper() : ink()), true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(12), Ui.dp(11), Ui.dp(12), Ui.dp(11));
        t.setBackground(Ui.round(filled ? ink() : paper(), 8, 2.5f, ink()));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    private static void show(Dialog d, Context c) {
        d.setCancelable(true);
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = c.getResources().getDisplayMetrics().widthPixels - Ui.dp(36);
            w.setLayout(Math.max(Ui.dp(280), width), WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    static void plusMenu(final MainActivity act) {
        if (!Session.loggedIn()) { Ui.toast(act, "Masuk dulu."); return; }
        final Dialog d = new Dialog(act);
        LinearLayout p = panel(act);
        TextView title = Ui.text(act, "PILIH AKSI", 19, ink(), true);
        title.setPadding(0, 0, 0, Ui.dp(5));
        p.addView(title);
        TextView subtitle = Ui.text(act, "PANEL GLOBAL CHAT", 10.5f, muted(), true);
        p.addView(subtitle);
        TextView option = comicButton(act, "🎁  GIVEAWAY KOIN / PREMIUM", true);
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, -2);
        op.topMargin = Ui.dp(16);
        p.addView(option, op);
        TextView rooms = comicButton(act, "🎙  VOICE ROOM & NOBAR", true);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = Ui.dp(8);
        p.addView(rooms, rp);
        rooms.setOnClickListener(v -> { d.dismiss(); act.push(new RoomsScreen(act)); });
        TextView cancel = comicButton(act, "BATAL", false);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = Ui.dp(8);
        p.addView(cancel, cp);
        d.setContentView(p);
        option.setOnClickListener(v -> { d.dismiss(); create(act); });
        cancel.setOnClickListener(v -> d.dismiss());
        show(d, act);
    }

    private static void styleToggle(TextView v, boolean selected) {
        v.setTextColor(selected ? paper() : ink());
        v.setBackground(Ui.round(selected ? ink() : paper(), 8, 2.5f, ink()));
    }

    private static EditText field(Context c, String hint) {
        EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(ink());
        e.setHintTextColor(0xFF777777);
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
        e.setBackground(Ui.round(paper(), 8, 2, ink()));
        return e;
    }

    private static void create(final MainActivity act) {
        final Dialog d = new Dialog(act);
        LinearLayout p = panel(act);

        TextView title = Ui.text(act, "🎁  BUAT GIVEAWAY!", 20, paper(), true);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(Ui.dp(12), Ui.dp(13), Ui.dp(12), Ui.dp(13));
        title.setBackground(Ui.round(ink(), 8, 2.5f, ink()));
        p.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView subtitle = Ui.text(act, "PILIH HADIAH • ATUR PEMENANG • TERBITKAN", 10, ink(), true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(12);
        p.addView(subtitle, sp);

        final boolean[] premium = {false};
        LinearLayout modes = new LinearLayout(act);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        TextView coin = comicButton(act, "🪙  KOIN", true);
        TextView prem = comicButton(act, "👑  PREMIUM", false);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1);
        half.rightMargin = Ui.dp(5);
        modes.addView(coin, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, -2, 1);
        half2.leftMargin = Ui.dp(5);
        modes.addView(prem, half2);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = Ui.dp(10);
        p.addView(modes, mp);

        TextView amountLabel = Ui.text(act, "HADIAH PER ORANG", 11, ink(), true);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.topMargin = Ui.dp(14);
        p.addView(amountLabel, alp);
        final EditText amount = field(act, "Jumlah koin");
        LinearLayout.LayoutParams afp = new LinearLayout.LayoutParams(-1, -2);
        afp.topMargin = Ui.dp(6);
        p.addView(amount, afp);

        TextView winnersLabel = Ui.text(act, "JUMLAH PEMENANG", 11, ink(), true);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
        wlp.topMargin = Ui.dp(12);
        p.addView(winnersLabel, wlp);
        final EditText winners = field(act, "Contoh: 3 orang");
        LinearLayout.LayoutParams wfp = new LinearLayout.LayoutParams(-1, -2);
        wfp.topMargin = Ui.dp(6);
        p.addView(winners, wfp);

        final TextView sum = Ui.text(act, "Memuat info biaya…", 12, ink(), true);
        sum.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        sum.setBackground(Ui.round(0xFFF0F0F0, 8, 1.5f, ink()));
        LinearLayout.LayoutParams sump = new LinearLayout.LayoutParams(-1, -2);
        sump.topMargin = Ui.dp(12);
        p.addView(sum, sump);
        final double[] inf = {0, 0, 0, 0, 0, 2, 3000, 0}; // tax%, coins, premium days, free(1), exp/day, coins/exp, cap, expToday
        final boolean[] loaded = {false};
        final Runnable recalc = () -> {
            if (!loaded[0]) return;
            long a = 0, w = 0;
            try { a = Long.parseLong(amount.getText().toString().trim()); } catch (Exception ignored) { }
            try { w = Long.parseLong(winners.getText().toString().trim()); } catch (Exception ignored) { }
            long cost = a * w, tax = (long) Math.ceil(cost * inf[0] / 100.0), total = cost + tax;
            long wantExp = premium[0] ? (long) (a * w * inf[4]) : (long) (cost / Math.max(1, inf[5]));
            long gainExp = Math.max(0, Math.min(wantExp, (long) (inf[6] - inf[7])));
            String expTxt = "\nEXP yang kamu dapat: +" + gainExp + " (jika semua diambil)" + (gainExp < wantExp ? ", dibatasi batas harian" : "");
            if (premium[0]) {
                String t = inf[3] == 1 ? "GRATIS (role tertinggi)" : total + " hari";
                sum.setText("Total biaya: " + t + "  (hadiah " + cost + " + pajak " + tax + ")\nPremium kamu: " + inf[2] + " hari"
                        + (inf[3] == 1 ? "" : "\nSisa setelah giveaway: " + Math.round((inf[2] - total) * 10) / 10.0 + " hari") + expTxt);
            } else {
                sum.setText("Total biaya: " + total + " koin  (hadiah " + cost + " + pajak " + tax + ")\nKoin kamu: " + (long) inf[1]
                        + "\nSisa setelah giveaway: " + ((long) inf[1] - total) + " koin" + expTxt);
            }
        };
        android.text.TextWatcher tw = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s1, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s1, int a, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable e) { recalc.run(); }
        };
        amount.addTextChangedListener(tw);
        winners.addTextChangedListener(tw);
        Net.get("/giveaways/info", (r, e) -> {
            if (r == null) { sum.setText("Info biaya tidak tersedia. Update server."); return; }
            inf[0] = r.optDouble("tax"); inf[1] = r.optDouble("coins"); inf[2] = r.optDouble("premiumDays"); inf[3] = r.optBoolean("free") ? 1 : 0; inf[4] = r.optDouble("expPerDay"); inf[5] = r.optDouble("coinsPerExp"); inf[6] = r.optDouble("expCap"); inf[7] = r.optDouble("expToday");
            loaded[0] = true; recalc.run();
        });

        TextView note = Ui.text(act,
                "INFO KOMIK: Giveaway koin memotong koinmu, giveaway Premium memotong SISA PREMIUM-mu (hari). Pajak juga dari pembuat. Hadiah diberikan kepada yang tercepat menekan AMBIL. Sisa hadiah dikembalikan saat waktu habis. Notifikasi dikirim untuk 5.000+ koin atau 100+ hari Premium.",
                11, ink(), false);
        note.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        note.setBackground(Ui.round(0xFFF0F0F0, 8, 1.5f, ink()));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = Ui.dp(12);
        p.addView(note, np);

        LinearLayout actions = new LinearLayout(act);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancel = comicButton(act, "BATAL", false);
        TextView submit = comicButton(act, "BUAT  →", true);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1);
        bl.rightMargin = Ui.dp(5);
        actions.addView(cancel, bl);
        LinearLayout.LayoutParams br = new LinearLayout.LayoutParams(0, -2, 1);
        br.leftMargin = Ui.dp(5);
        actions.addView(submit, br);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.topMargin = Ui.dp(14);
        p.addView(actions, ap);

        coin.setOnClickListener(v -> {
            premium[0] = false;
            styleToggle(coin, true);
            styleToggle(prem, false);
            amount.setHint("Jumlah koin");
            recalc.run();
        });
        prem.setOnClickListener(v -> {
            premium[0] = true;
            styleToggle(coin, false);
            styleToggle(prem, true);
            amount.setHint("Jumlah hari Premium");
            recalc.run();
        });
        cancel.setOnClickListener(v -> d.dismiss());
        submit.setOnClickListener(v -> {
            try {
                String a = amount.getText().toString().trim();
                String w = winners.getText().toString().trim();
                if (a.isEmpty() || w.isEmpty()) { Ui.toast(act, "Lengkapi hadiah dan jumlah pemenang."); return; }
                long amountValue = Long.parseLong(a);
                long winnerValue = Long.parseLong(w);
                if (amountValue < 1 || winnerValue < 1) { Ui.toast(act, "Nilai harus lebih dari 0."); return; }
                if (amountValue > (premium[0] ? 365 : 1000000) || winnerValue > 50) {
                    Ui.toast(act, "Batas hadiah atau jumlah pemenang terlampaui."); return;
                }
                JSONObject b = new JSONObject()
                        .put("kind", premium[0] ? "premium" : "coin")
                        .put("amount", amountValue)
                        .put("winners", winnerValue);
                submit.setEnabled(false);
                Net.post("/giveaways", b, (res, err) -> {
                    submit.setEnabled(true);
                    if (err != null) Ui.toast(act, err);
                    else {
                        Ui.toast(act, "Giveaway berhasil dibuat!");
                        d.dismiss();
                        ChatRepo.fetch();
                    }
                });
            } catch (Exception e) {
                Ui.toast(act, "Isi angka dengan benar.");
            }
        });

        d.setContentView(p);
        show(d, act);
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
            java.util.ArrayList<JSONObject> show = new java.util.ArrayList<>();
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject q = a.optJSONObject(i);
                if (q == null) continue;
                JSONArray qc = q.optJSONArray("claimed");
                if (q.optBoolean("done") && (qc == null || qc.length() == 0)) continue;
                show.add(q);
            }
            // yang masih berjalan lebih dulu, tampilkan maksimal 3 supaya tidak menutupi chat global
            java.util.Collections.sort(show, (x, y) -> Boolean.compare(x.optBoolean("done"), y.optBoolean("done")));
            final int more = Math.max(0, show.size() - 3);
            while (show.size() > 3) show.remove(show.size() - 1);
            for (int i = 0; i < show.size(); i++) {
                final JSONObject g = show.get(i);
                boolean over = g.optBoolean("done");
                JSONArray cl = g.optJSONArray("claimed");
                if (cl == null) cl = new JSONArray();

                LinearLayout card = new LinearLayout(act);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(Ui.dp(13), Ui.dp(12), Ui.dp(13), Ui.dp(12));
                card.setBackground(Ui.round(paper(), 8, 2.5f, ink()));

                String prize = "coin".equals(g.optString("kind"))
                        ? g.optLong("amount") + " KOIN"
                        : g.optLong("amount") + " HARI PREMIUM";
                TextView t = Ui.text(act, "🎁  GIVEAWAY DARI " + g.optString("byName") + "  •  " + prize,
                        13.5f, ink(), true);
                t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                card.addView(t);

                StringBuilder who = new StringBuilder();
                for (int k = 0; k < cl.length(); k++)
                    who.append(k > 0 ? ", " : "").append(cl.optString(k));
                String sub = over
                        ? "SELESAI  •  PEMENANG: " + (who.length() == 0 ? "-" : who)
                        : "SISA " + g.optInt("left") + " DARI " + g.optInt("winners")
                                + (who.length() == 0 ? "" : "  •  SUDAH AMBIL: " + who);
                TextView details = Ui.text(act, sub, 11.5f, muted(), true);
                details.setPadding(0, Ui.dp(7), 0, 0);
                card.addView(details);

                if (!over && !g.optBoolean("mine") && !g.optBoolean("got")) {
                    TextView take = comicButton(act, "AMBIL HADIAH!  →", true);
                    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
                    tp.topMargin = Ui.dp(10);
                    card.addView(take, tp);
                    take.setOnClickListener(v -> {
                        take.setEnabled(false);
                        Net.post("/giveaways/" + g.optString("id") + "/claim", new JSONObject(), (r2, e2) -> {
                            take.setEnabled(true);
                            Ui.toast(act, e2 != null ? e2 : "🎉 Kamu dapat hadiahnya!");
                            if (e2 == null) Confetti.burst(act);
                            refresh(act, box);
                        });
                    });
                } else if (g.optBoolean("got")) {
                    TextView got = Ui.text(act, "✓  KAMU SUDAH MENGAMBIL", 11.5f, ink(), true);
                    got.setPadding(0, Ui.dp(8), 0, 0);
                    card.addView(got);
                }

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(Ui.dp(12), Ui.dp(4), Ui.dp(12), Ui.dp(4));
                box.addView(card, lp);
            }
            if (more > 0) {
                TextView mt = Ui.text(act, "+" + more + " giveaway lainnya", 11f, muted(), true);
                mt.setGravity(Gravity.CENTER);
                box.addView(mt, new LinearLayout.LayoutParams(-1, -2));
            }
        });
    }
}
