package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Combined leaderboard: EXP, donor total and verified watch minutes. */
final class LeaderboardScreen extends Screen {
    private String metric = "donor";
    private String period = "daily";
    private LinearLayout box, periods;
    private TextView metricButton;

    LeaderboardScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = Rows.topBar(act, "Papan Peringkat", true);
        metricButton = Ui.text(act, "♥ Donatur  ▾", 13, Color.WHITE, true);
        metricButton.setGravity(Gravity.CENTER);
        metricButton.setPadding(Ui.dp(13), Ui.dp(9), Ui.dp(13), Ui.dp(9));
        metricButton.setBackground(Ui.primary(14));
        metricButton.setOnClickListener(v -> chooseMetric());
        root.addView(head);
        LinearLayout.LayoutParams filter = new LinearLayout.LayoutParams(-1, -2);
        filter.setMargins(Ui.dp(16), Ui.dp(6), Ui.dp(16), Ui.dp(10));
        root.addView(metricButton, filter);
        periods = new LinearLayout(act);
        periods.setGravity(Gravity.CENTER);
        periods.setPadding(Ui.dp(12), Ui.dp(4), Ui.dp(12), Ui.dp(10));
        rebuildPeriods();
        root.addView(periods);
        ScrollView sv = new ScrollView(act);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        load();
        return root;
    }

    private void rebuildPeriods() {
        if (periods == null) return;
        periods.removeAllViews();
        periods.addView(periodChip("Harian", "daily"), new LinearLayout.LayoutParams(0, -2, 1));
        periods.addView(periodChip("Mingguan", "weekly"), new LinearLayout.LayoutParams(0, -2, 1));
        periods.addView(periodChip("Semua", "all"), new LinearLayout.LayoutParams(0, -2, 1));
    }

    private View periodChip(String label, String value) {
        boolean selected = period.equals(value);
        TextView t = Ui.text(act, label, 13, selected ? Color.WHITE : 0xFFCCCCCC, selected);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
        t.setBackground(Ui.round(selected ? 0xFF8A8A8A : 0x55313131, 22, 1, 0x44767676));
        t.setOnClickListener(v -> {
            if (period.equals(value)) return;
            period = value;
            rebuildPeriods();
            load();
        });
        return t;
    }

    private void chooseMetric() {
        PopupMenu menu = new PopupMenu(act, metricButton);
        menu.getMenu().add("EXP").setOnMenuItemClickListener(i -> { metric = "exp"; updateMetric(); load(); return true; });
        menu.getMenu().add("Donatur").setOnMenuItemClickListener(i -> { metric = "donor"; updateMetric(); load(); return true; });
        menu.getMenu().add("Waktu Nonton").setOnMenuItemClickListener(i -> { metric = "watch"; updateMetric(); load(); return true; });
        menu.show();
    }

    private void updateMetric() {
        metricButton.setText(("exp".equals(metric) ? "⚡ EXP" : "donor".equals(metric) ? "♥ Donatur" : "◷ Waktu Nonton") + "  ▾");
    }

    private String valueText(long value) {
        if ("donor".equals(metric)) return "Rp" + String.format(java.util.Locale.US, "%,d", value).replace(',', '.');
        if ("watch".equals(metric)) return (value / 60) + "j " + (value % 60) + "m";
        return Ui.compact(value) + " EXP";
    }

    private void load() {
        if (box == null) return;
        box.removeAllViews();
        box.addView(Rows.note(act, "Memuat papan peringkat…"));
        Net.get("/leaderboard?metric=" + metric + "&period=" + period, (res, err) -> {
            if (box == null) return;
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, "Gagal memuat: " + err)); return; }
            JSONArray items = res.optJSONArray("items");
            if (items == null || items.length() == 0) { box.addView(Rows.note(act, "Belum ada data untuk kategori ini.")); return; }
            TextView heading = Ui.text(act, ("exp".equals(metric) ? "Top EXP" : "donor".equals(metric) ? "Top Donatur" : "Top Waktu Nonton"), 17, Color.WHITE, true);
            heading.setPadding(0, 0, 0, Ui.dp(12));
            box.addView(heading);
            for (int n = 0; n < items.length(); n++) {
                JSONObject u = items.optJSONObject(n);
                if (u == null) continue;
                final long id = u.optLong("numId");
                LinearLayout row = new LinearLayout(act);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
                row.setBackground(Ui.glass(17, false));
                TextView no = Ui.text(act, String.valueOf(n + 1), 15, n == 0 ? 0xFFD4D4D4 : 0xFFBBBBBB, true);
                no.setGravity(Gravity.CENTER);
                row.addView(no, new LinearLayout.LayoutParams(Ui.dp(28), -2));
                row.addView(new AvatarView(act, 42).bind(u.optString("username"), u.optString("photo"), u.optString("border"), u.optString("bf")),
                        new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));
                LinearLayout tx = new LinearLayout(act);
                tx.setOrientation(LinearLayout.VERTICAL);
                tx.setPadding(Ui.dp(10), 0, Ui.dp(6), 0);
                TextView name = Ui.text(act, u.optString("username"), 14, Color.WHITE, true);
                name.setMaxLines(1);
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tx.addView(name);
                tx.addView(Ui.text(act, "ID " + id, 10.5f, Ui.MUTED, false));
                row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                row.addView(Ui.text(act, valueText(u.optLong("value")), 13, 0xFFD4D4D4, true));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(7);
                box.addView(row, lp);
                row.setOnClickListener(v -> { if (id > 0) act.push(new UserProfileScreen(act, id)); });
            }
        });
    }
}
