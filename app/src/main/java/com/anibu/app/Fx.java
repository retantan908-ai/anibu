package com.anibu.app;

import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.widget.TextView;

/** Name effects sold in the market. The key comes from the server (nameFx item). */
final class Fx {
    static final String[] KEYS = {"gold", "rainbow", "neon", "fire", "ice", "sakura", "glitch"};
    static final String[] LABELS = {"Emas", "Pelangi", "Neon", "Api", "Es", "Sakura", "Glitch"};

    private Fx() {}

    static int[] colors(String fx) {
        switch (fx == null ? "" : fx) {
            case "gold": return new int[]{0xFFFFE27A, 0xFFFFB300, 0xFFFFF0B0};
            case "rainbow": return new int[]{0xFFFF5C7A, 0xFFFFC93C, 0xFF5CE08B, 0xFF4FC3FF, 0xFFA77BFF};
            case "neon": return new int[]{0xFF39FFD0, 0xFF3A8DFF};
            case "fire": return new int[]{0xFFFFE066, 0xFFFF8A00, 0xFFFF3B30};
            case "ice": return new int[]{0xFFFFFFFF, 0xFF9AE0FF, 0xFF4FA8FF};
            case "sakura": return new int[]{0xFFFFD1E8, 0xFFFF7FB8, 0xFFFFD1E8};
            case "glitch": return new int[]{0xFFFFFFFF, 0xFFFF4D8D, 0xFF4DFFEA};
            default: return null;
        }
    }

    static void apply(TextView t, String fx) {
        int[] c = colors(fx);
        t.getPaint().setShader(null);
        t.setShadowLayer(0, 0, 0, 0);
        if (c == null) return;
        float w = Math.max(Ui.dp(60), t.getPaint().measureText(String.valueOf(t.getText())));
        t.getPaint().setShader(new LinearGradient(0, 0, w, 0, c, null, Shader.TileMode.CLAMP));
        if ("neon".equals(fx)) t.setShadowLayer(Ui.dp(5), 0, 0, 0xFF39FFD0);
        else if ("fire".equals(fx)) t.setShadowLayer(Ui.dp(4), 0, Ui.dp(1), 0xAAFF3B30);
        else if ("glitch".equals(fx)) t.setShadowLayer(0.1f, Ui.dp(1.5f), 0, 0xFF4DFFEA);
        else if ("gold".equals(fx)) t.setShadowLayer(Ui.dp(3), 0, 0, 0x88FFB300);
        t.invalidate();
    }
}
