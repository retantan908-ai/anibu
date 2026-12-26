package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Afinitas: your circle of bonds (pacar 1, sahabat 4, partner nobar 4, teman jejak 5) around your avatar. */
final class AffinityScreen extends Screen {
    private static final String[] TYPES = {"pacar", "sahabat", "nobar", "jejak"};
    private static final String[] LABEL = {"Pacar", "Sahabat", "Partner Nobar", "Teman Jejak"};
    private static final int[] ICON = {IconView.HEART, IconView.PEOPLE, IconView.PLAY, IconView.STAR};
    private static final int[] TINT = {0xFFFF7EB6, 0xFF7DD3FC, 0xFFFFC857, 0xFF86EFAC};
    private static final int[] LIM = {1, 4, 4, 5};

    private FrameLayout stage;
    private LinearLayout members, bottom;
    private TextView inviteBadge;
    private int sel;
    private final ArrayList<JSONObject> bonds = new ArrayList<>();
    private int invites;
    private final TextView[] counts = new TextView[4];
    private final FrameLayout[] nodes = new FrameLayout[4];

    AffinityScreen(MainActivity a) { super(a); }

    /** Concentric rings, beams to the four slots, drifting sparks and a breathing glow. */
    private static final class Rings extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long t0 = SystemClock.uptimeMillis();
        Rings(android.content.Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density, cx = getWidth() / 2f, cy = getHeight() / 2f;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float g = (96 + 8 * (float) Math.sin(t * 1.8f)) * d;
            p.setShader(new RadialGradient(cx, cy, g, 0x66FF7EB6, 0x00FF7EB6, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, g, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            float[] rad = {72, 118, 158};
            for (int i = 0; i < 3; i++) {
                p.setStrokeWidth(1.2f * d);
                p.setColor(0x33FFFFFF);
                c.drawCircle(cx, cy, rad[i] * d, p);
            }
            // travelling light on the outer ring
            p.setStrokeWidth(2.4f * d);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xCC5EEAD4);
            android.graphics.RectF rf = new android.graphics.RectF(cx - 158 * d, cy - 158 * d, cx + 158 * d, cy + 158 * d);
            c.drawArc(rf, t * 50f, 36, false, p);
            p.setColor(0xAAFF7EB6);
            c.drawArc(rf, t * 50f + 180f, 24, false, p);
            // beams to slots
            p.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 4; k++) {
                double a = -Math.PI / 2 + k * (k == 3 ? 0 : 0);
                float[][] dir = {{0, -1}, {-1, 0}, {1, 0}, {0, 1}};
                float ex = cx + dir[k][0] * 128 * d, ey = cy + dir[k][1] * 118 * d;
                p.setColor(0x1AFFFFFF);
                c.drawCircle((cx + ex) / 2f, (cy + ey) / 2f, 5 * d, p);
                float s = ((t * 0.5f + k * 0.25f) % 1f);
                p.setColor(((int) (200 * (1 - s)) << 24) | 0x00FFFFFF);
                c.drawCircle(cx + (ex - cx) * s, cy + (ey - cy) * s, 2.6f * d, p);
            }
            for (int i = 0; i < 18; i++) {
                float ang = t * (0.2f + (i % 4) * 0.06f) + i * 0.35f, rr = (82 + (i % 5) * 16) * d;
                p.setColor(((int) (60 + 60 * Math.sin(t * 2 + i)) << 24) | 0x00FFFFFF);
                c.drawCircle(cx + (float) Math.cos(ang) * rr, cy + (float) Math.sin(ang) * rr, 1.5f * d, p);
            }
            postInvalidateOnAnimation();
        }
    }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = Rows.topBar(act, "Afinitas", true);
        bar.addView(pill("Teman", v -> showAll()));
        FrameLayout invWrap = new FrameLayout(act);
        TextView inv = pill("Undangan", v -> showInvites());
        invWrap.addView(inv);
        inviteBadge = Ui.text(act, "", 10, Color.WHITE, true);
        inviteBadge.setPadding(Ui.dp(5), Ui.dp(1), Ui.dp(5), Ui.dp(1));
        inviteBadge.setBackground(Ui.round(0xFFFF4D6D, 9, 0, 0));
        inviteBadge.setVisibility(View.GONE);
        invWrap.addView(inviteBadge, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-2, -2);
        ip.leftMargin = Ui.dp(6);
        bar.addView(invWrap, ip);
        TextView help = pill("?", v -> new AlertDialog.Builder(act).setTitle("Tentang Afinitas")
                .setMessage("Undang teman ke lingkaranmu: Pacar (1 slot), Sahabat (4), Partner Nobar (4) dan Teman Jejak (5). Kirim hati sekali sehari ke tiap ikatan untuk menaikkan Closeness (CR). Kalau dua-duanya kirim hati di hari yang sama, CR bonus!")
                .setPositiveButton("Mengerti", null).show());
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, -2);
        hp.leftMargin = Ui.dp(6);
        bar.addView(help, hp);
        col.addView(bar);

        stage = new FrameLayout(act);
        stage.addView(new Rings(act), new FrameLayout.LayoutParams(-1, -1));
        // my avatar in the middle
        Session.Profile me = Session.me;
        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        if (me != null) mid.addView(new AvatarView(act, 96).bind(me.username, Session.photo, me.border, me.bf), new LinearLayout.LayoutParams(Ui.dp(96), Ui.dp(96)));
        TextView nm = Ui.text(act, me == null ? "" : me.username, 14, Color.WHITE, true);
        nm.setPadding(0, Ui.dp(4), 0, 0);
        mid.addView(nm);
        stage.addView(mid, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        int[][] off = {{0, -132}, {-118, 0}, {118, 0}, {0, 112}};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            FrameLayout n = new FrameLayout(act);
            LinearLayout inner = new LinearLayout(act);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setGravity(Gravity.CENTER);
            FrameLayout disc = new FrameLayout(act);
            disc.addView(new IconView(act, ICON[i], TINT[i]), new FrameLayout.LayoutParams(Ui.dp(i == 0 ? 26 : 24), Ui.dp(i == 0 ? 26 : 24), Gravity.CENTER));
            disc.setTag("disc");
            inner.addView(disc, new LinearLayout.LayoutParams(Ui.dp(50), Ui.dp(50)));
            counts[i] = Ui.text(act, "0/" + LIM[i], 11, 0xFFE6FFFA, true);
            counts[i].setPadding(0, Ui.dp(4), 0, 0);
            inner.addView(counts[i]);
            n.addView(inner, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            n.setOnClickListener(v -> { sel = k; render(); });
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(70), Ui.dp(80), Gravity.CENTER);
            lp.leftMargin = Ui.dp(off[i][0] * 2); lp.topMargin = Ui.dp(off[i][1] * 2);
            // translate instead of margins so the node stays centred around the avatar
            lp.leftMargin = 0; lp.topMargin = 0;
            stage.addView(n, lp);
            n.setTranslationX(Ui.dp(off[i][0])); n.setTranslationY(Ui.dp(off[i][1]));
            nodes[i] = n;
            android.animation.ObjectAnimator bob = android.animation.ObjectAnimator.ofFloat(n, View.TRANSLATION_Y, Ui.dp(off[i][1]), Ui.dp(off[i][1]) - Ui.dp(4), Ui.dp(off[i][1]));
            bob.setDuration(2600 + i * 300L);
            bob.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            n.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { if (!bob.isStarted()) bob.start(); }
                @Override public void onViewDetachedFromWindow(View v) { bob.cancel(); }
            });
        }
        col.addView(stage, new LinearLayout.LayoutParams(-1, Ui.dp(350)));

        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        members = new LinearLayout(act);
        members.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        hs.addView(members);
        col.addView(hs, new LinearLayout.LayoutParams(-1, Ui.dp(88)));

        bottom = new LinearLayout(act);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(18));
        col.addView(bottom, new LinearLayout.LayoutParams(-1, -2));
        render();
        return col;
    }

    private TextView pill(String text, View.OnClickListener l) {
        TextView t = Ui.text(act, text, 13, Color.WHITE, true);
        t.setPadding(Ui.dp(14), Ui.dp(8), Ui.dp(14), Ui.dp(8));
        t.setBackground(Ui.glass(16, false));
        t.setOnClickListener(l);
        return t;
    }

    @Override void onShow() { load(); }

    private void load() {
        Net.get("/affinity", (res, err) -> {
            if (err != null || res == null) { Ui.toast(act, "Afinitas gagal dimuat: " + err); return; }
            bonds.clear();
            JSONArray a = res.optJSONArray("bonds");
            if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) bonds.add(o); }
            invites = res.optInt("invites");
            render();
        });
    }

    private ArrayList<JSONObject> of(String type) {
        ArrayList<JSONObject> out = new ArrayList<>();
        for (JSONObject b : bonds) if (type.equals(b.optString("type"))) out.add(b);
        return out;
    }

    private void render() {
        if (members == null) return;
        if (inviteBadge != null) { inviteBadge.setText(String.valueOf(invites)); inviteBadge.setVisibility(invites > 0 ? View.VISIBLE : View.GONE); }
        for (int i = 0; i < 4; i++) {
            counts[i].setText(of(TYPES[i]).size() + "/" + LIM[i]);
            FrameLayout disc = (FrameLayout) ((LinearLayout) nodes[i].getChildAt(0)).getChildAt(0);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(i == 0 ? android.graphics.drawable.GradientDrawable.RECTANGLE : android.graphics.drawable.GradientDrawable.OVAL);
            if (i == 0) g.setCornerRadius(Ui.dp(14));
            g.setColor(i == sel ? 0xFF1B3B3A : 0xDD0A1C1C);
            g.setStroke(Ui.dp(i == sel ? 2.4f : 1.2f), i == sel ? TINT[i] : 0x88FFFFFF);
            disc.setBackground(g);
            nodes[i].setScaleX(i == sel ? 1.12f : 1f); nodes[i].setScaleY(i == sel ? 1.12f : 1f);
        }
        members.removeAllViews();
        ArrayList<JSONObject> list = of(TYPES[sel]);
        int total = 0;
        for (final JSONObject b : list) {
            total += b.optInt("cr");
            JSONObject u = b.optJSONObject("user");
            if (u == null) continue;
            LinearLayout chip = new LinearLayout(act);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER_HORIZONTAL);
            chip.addView(new AvatarView(act, 52).bind(u.optString("username"), u.optString("photo"), u.optString("border"), u.optString("bf")), new LinearLayout.LayoutParams(Ui.dp(52), Ui.dp(52)));
            TextView n = Ui.text(act, u.optString("username"), 10.5f, Color.WHITE, true);
            n.setSingleLine(true); n.setMaxWidth(Ui.dp(64));
            chip.addView(n);
            chip.addView(Ui.text(act, (b.optBoolean("heartToday") ? "💞 " : "") + b.optInt("cr") + " CR", 10, 0xFFFFD98A, false));
            chip.setOnClickListener(v -> bondMenu(b));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = Ui.dp(12);
            members.addView(chip, cp);
        }
        if (list.isEmpty()) members.addView(Ui.text(act, "Belum ada " + LABEL[sel] + ". Undang seseorang!", 12, Ui.MUTED, false));

        bottom.removeAllViews();
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView lb = Ui.text(act, LABEL[sel] + " · " + list.size() + "/" + LIM[sel], 17, TINT[sel], true);
        row.addView(lb);
        TextView cr = Ui.text(act, total + " CR", 12, 0xFFFFD98A, true);
        cr.setPadding(Ui.dp(10), Ui.dp(4), Ui.dp(10), Ui.dp(4));
        cr.setBackground(Ui.round(0x33FFC857, 12, 1, 0x88FFC857));
        LinearLayout.LayoutParams crp = new LinearLayout.LayoutParams(-2, -2);
        crp.leftMargin = Ui.dp(10);
        row.addView(cr, crp);
        bottom.addView(row);
        TextView btn = Ui.text(act, "Undang " + LABEL[sel] + (sel == 0 ? " (Slot Pacar)" : ""), 15, Color.WHITE, true);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(0, Ui.dp(13), 0, Ui.dp(13));
        btn.setBackground(Ui.round(0xFFFFFFFF, 26, 0, 0));
        btn.setOnClickListener(v -> invite());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(12);
        bottom.addView(btn, bp);
    }

    private void invite() {
        if (of(TYPES[sel]).size() >= LIM[sel]) { Ui.toast(act, "Slot " + LABEL[sel] + " sudah penuh."); return; }
        final EditText et = new EditText(act);
        et.setHint("ID angka pengguna (lihat di profilnya)");
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(20), Ui.dp(14));
        new AlertDialog.Builder(act).setTitle("Undang " + LABEL[sel]).setView(et).setNegativeButton("Batal", null)
                .setPositiveButton("Kirim", (d, w) -> {
                    String s = et.getText().toString().trim();
                    if (s.isEmpty()) return;
                    try {
                        Net.post("/affinity/invite", new JSONObject().put("to", Long.parseLong(s)).put("type", TYPES[sel]), (r, e) -> Ui.toast(act, e != null ? e : "Undangan terkirim 💌"));
                    } catch (Exception ex) { Ui.toast(act, "ID tidak valid."); }
                }).show();
    }

    private void bondMenu(final JSONObject b) {
        final JSONObject u = b.optJSONObject("user");
        if (u == null) return;
        new AlertDialog.Builder(act).setTitle(u.optString("username") + " · " + b.optInt("cr") + " CR")
                .setItems(new String[]{b.optBoolean("heartToday") ? "Hati hari ini sudah terkirim" : "Kirim hati 💞", "Lihat profil", "Akhiri ikatan"}, (d, w) -> {
                    if (w == 0 && !b.optBoolean("heartToday")) Net.post("/affinity/" + b.optString("id") + "/heart", null, (r, e) -> {
                        if (e != null) Ui.toast(act, e); else { Confetti.burst(act); Ui.toast(act, "+" + r.optInt("add") + " CR 💞"); load(); }
                    });
                    else if (w == 1 && u.optLong("numId") > 0) act.push(new UserProfileScreen(act, u.optLong("numId")));
                    else if (w == 2) new AlertDialog.Builder(act).setTitle("Akhiri ikatan?").setMessage("CR kalian akan hilang.").setNegativeButton("Batal", null)
                            .setPositiveButton("Akhiri", (d2, w2) -> Net.delete("/affinity/" + b.optString("id"), (r, e) -> { if (e != null) Ui.toast(act, e); load(); })).show();
                }).show();
    }

    private void showAll() {
        if (bonds.isEmpty()) { Ui.toast(act, "Belum ada teman di lingkaranmu."); return; }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) for (JSONObject b : of(TYPES[i])) {
            JSONObject u = b.optJSONObject("user");
            sb.append(LABEL[i]).append(" · ").append(u == null ? "?" : u.optString("username")).append(" · ").append(b.optInt("cr")).append(" CR\n");
        }
        new AlertDialog.Builder(act).setTitle("Semua teman").setMessage(sb.toString().trim()).setPositiveButton("Tutup", null).show();
    }

    private void showInvites() {
        Net.get("/affinity/invites", (res, err) -> {
            if (err != null || res == null) { Ui.toast(act, err); return; }
            final JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) { Ui.toast(act, "Tidak ada undangan."); return; }
            final String[] names = new String[a.length()];
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i), u = o == null ? null : o.optJSONObject("user");
                names[i] = (u == null ? "?" : u.optString("username")) + " → " + (o == null ? "" : LABEL[java.util.Arrays.asList(TYPES).indexOf(o.optString("type"))]);
            }
            new AlertDialog.Builder(act).setTitle("Undangan masuk").setItems(names, (d, w) -> {
                final JSONObject o = a.optJSONObject(w);
                if (o == null) return;
                new AlertDialog.Builder(act).setTitle(names[w]).setNegativeButton("Tolak", (d2, w2) -> Net.post("/affinity/" + o.optString("id") + "/decline", null, (r, e) -> load()))
                        .setPositiveButton("Terima", (d2, w2) -> Net.post("/affinity/" + o.optString("id") + "/accept", null, (r, e) -> { Ui.toast(act, e != null ? e : "Diterima 💞"); load(); })).show();
            }).setPositiveButton("Tutup", null).show();
        });
    }
}
