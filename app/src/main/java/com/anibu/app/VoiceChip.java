package com.anibu.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** A small "Kembali ke Voice" button shown over other screens while you are still in a voice room. */
final class VoiceChip {
    private VoiceChip() {}

    static void sync(final Activity a) {
        View old = a.findViewById(0x7f0a7001);
        boolean on = !VoiceRoomActivity.activeRoom.isEmpty();
        if (old != null) { old.setVisibility(on ? View.VISIBLE : View.GONE); return; }
        if (!on) return;
        TextView t = Ui.text(a, "Kembali ke Voice", 12, Color.WHITE, true);
        t.setId(0x7f0a7001);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(14), Ui.dp(8), Ui.dp(14), Ui.dp(8));
        t.setBackground(Ui.round(0xEE1B1B1B, 18, 2, 0xFFFFFFFF));
        t.setOnClickListener(v -> {
            Intent i = new Intent(a, VoiceRoomActivity.class);
            i.putExtra("roomId", VoiceRoomActivity.activeRoom);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            a.startActivity(i);
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        lp.topMargin = Ui.dp(70);
        lp.rightMargin = Ui.dp(12);
        a.addContentView(t, lp);
    }
}
