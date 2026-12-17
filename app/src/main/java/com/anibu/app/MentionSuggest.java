package com.anibu.app;

import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Typing "@dan" under a chat box lists users whose name matches; tapping one inserts the tag. */
final class MentionSuggest {
    private MentionSuggest() {}

    private static final java.util.regex.Pattern TOKEN = java.util.regex.Pattern.compile("(?:^|\\s)@([A-Za-z0-9_.-]{0,20})$");

    /** Returns the suggestion box; add it just above the input row. */
    static LinearLayout attach(final MainActivity act, final EditText input) {
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
        box.setBackground(Ui.round(0xEE1F1F1F, 14, 1, 0x66595959));
        box.setVisibility(View.GONE);
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable[] pending = new Runnable[1];
        final String[] last = {null};
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) { }
            @Override public void onTextChanged(CharSequence s, int st, int before, int count) {
                int cur = Math.max(0, Math.min(input.getSelectionStart(), s.length()));
                java.util.regex.Matcher m = TOKEN.matcher(s.subSequence(0, cur));
                if (!m.find()) { box.setVisibility(View.GONE); last[0] = null; return; }
                final String q = m.group(1);
                if (q.equals(last[0])) return;
                last[0] = q;
                if (pending[0] != null) h.removeCallbacks(pending[0]);
                pending[0] = () -> search(act, input, box, q);
                h.postDelayed(pending[0], 220);
            }
        });
        return box;
    }

    private static void search(final MainActivity act, final EditText input, final LinearLayout box, final String q) {
        if (!Session.loggedIn()) return;
        Net.get("/users/search?q=" + q, (res, err) -> {
            if (res == null) return;
            JSONArray a = res.optJSONArray("users");
            box.removeAllViews();
            if (a == null || a.length() == 0) {
                TextView t = Ui.text(act, "Tidak ada pengguna bernama itu", 12, Ui.MUTED, false);
                t.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
                box.addView(t);
            } else {
                for (int i = 0; i < a.length(); i++) {
                    final JSONObject u = a.optJSONObject(i);
                    if (u == null) continue;
                    final String name = u.optString("username");
                    String role = u.optString("role");
                    TextView row = Ui.text(act, (u.optBoolean("online") ? "● " : "○ ") + "@" + name + (role.isEmpty() ? "" : "  [" + role + "]"), 13,
                            u.optBoolean("online") ? Color.WHITE : 0xFFB5B5B5, true);
                    row.setPadding(Ui.dp(10), Ui.dp(9), Ui.dp(10), Ui.dp(9));
                    row.setOnClickListener(v -> {
                        String text = input.getText().toString();
                        int cur = Math.max(0, Math.min(input.getSelectionStart(), text.length()));
                        java.util.regex.Matcher m = TOKEN.matcher(text.substring(0, cur));
                        if (!m.find()) return;
                        int at = text.lastIndexOf('@', cur - 1);
                        if (at < 0) return;
                        String ins = "@" + name + " ";
                        input.setText(text.substring(0, at) + ins + text.substring(cur));
                        input.setSelection(Math.min(input.length(), at + ins.length()));
                        box.setVisibility(View.GONE);
                    });
                    box.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }
            }
            box.setVisibility(View.VISIBLE);
        });
    }
}
