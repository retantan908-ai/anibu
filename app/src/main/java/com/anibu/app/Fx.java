package com.anibu.app;

import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.widget.TextView;

/** Name effects sold in the market. The key comes from the server (nameFx item). */
final class Fx {
    static final String[] KEYS = {"gold", "rainbow", "neon", "fire", "ice", "sakura", "glitch", "aurora", "galaxy", "lava", "toxic", "ocean", "candy", "sunset", "matrix", "royal", "diamond", "blood", "thunder", "cyber", "rose"};
    static final String[] LABELS = {"Emas", "Pelangi", "Neon", "Api", "Es", "Sakura", "Glitch", "Aurora", "Galaksi", "Lava", "Racun", "Samudra", "Permen", "Senja", "Matrix", "Kerajaan", "Berlian", "Darah", "Petir", "Cyber", "Mawar"};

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
            case "aurora": return new int[]{0xFF34D399, 0xFF22D3EE, 0xFFA78BFA, 0xFFF9A8D4, 0xFF34D399};
            case "galaxy": return new int[]{0xFF7C3AED, 0xFF22D3EE, 0xFFF0ABFC, 0xFF3B82F6, 0xFF7C3AED};
            case "lava": return new int[]{0xFFFF1A1A, 0xFFFF8A00, 0xFFFFE066, 0xFFFF3B1A, 0xFFFF1A1A};
            case "toxic": return new int[]{0xFFB6FF2B, 0xFF22C55E, 0xFFE8FF6A, 0xFFB6FF2B};
            case "ocean": return new int[]{0xFF0EA5E9, 0xFF22D3EE, 0xFFE0F7FF, 0xFF2563EB, 0xFF0EA5E9};
            case "candy": return new int[]{0xFFFF7EB6, 0xFFFFD166, 0xFF7EE7FF, 0xFFC4A1FF, 0xFFFF7EB6};
            case "sunset": return new int[]{0xFFFFD166, 0xFFFF7A59, 0xFFFF4D8D, 0xFF8B5CF6, 0xFFFFD166};
            case "matrix": return new int[]{0xFF00FF66, 0xFF008F3A, 0xFFB6FFCF, 0xFF00FF66};
            case "royal": return new int[]{0xFFFFF3B0, 0xFFFFC107, 0xFFB8860B, 0xFFFFF3B0};
            case "diamond": return new int[]{0xFFFFFFFF, 0xFF8EE8FF, 0xFFE0F7FF, 0xFF4FC3FF, 0xFFFFFFFF};
            case "blood": return new int[]{0xFFFF3B4E, 0xFF8A0016, 0xFFFF7A8A, 0xFFFF3B4E};
            case "thunder": return new int[]{0xFFFFFFFF, 0xFF38BDF8, 0xFFFFF176, 0xFFFFFFFF};
            case "cyber": return new int[]{0xFFFF2BD6, 0xFF00F5FF, 0xFFFFE600, 0xFFFF2BD6};
            case "rose": return new int[]{0xFFFFB3C7, 0xFFFF3D7F, 0xFFFFD1E0, 0xFFFFB3C7};
            default: return null;
        }
    }

    private static final java.util.WeakHashMap<TextView, android.animation.ValueAnimator> RUN = new java.util.WeakHashMap<>();

    private static int glowOf(String fx) {
        switch (fx) {
            case "neon": return 0xFF39FFD0; case "fire": case "lava": return 0xFFFF5A1A; case "gold": case "royal": return 0xFFFFB300;
            case "aurora": return 0xFF34D399; case "galaxy": return 0xFF8B5CF6; case "toxic": case "matrix": return 0xFF3DFF6A;
            case "ocean": case "ice": case "thunder": case "diamond": return 0xFF7DD3FC; case "candy": case "sakura": case "rose": return 0xFFFF7EB6;
            case "sunset": return 0xFFFF7A59; case "blood": return 0xFFFF1A3C; case "cyber": case "glitch": return 0xFF00F5FF; case "rainbow": return 0xFFFFFFFF;
            default: return 0;
        }
    }

    /** Gradient text that keeps sliding, with a glow in the effect's colour. */
    static void apply(final TextView t, String fx) {
        android.animation.ValueAnimator old = RUN.remove(t);
        if (old != null) old.cancel();
        FxParticles.apply(t, fx);
        int[] c = colors(fx);
        t.getPaint().setShader(null);
        t.setShadowLayer(0, 0, 0, 0);
        if (c == null) return;
        final float w = Math.max(Ui.dp(70), t.getPaint().measureText(String.valueOf(t.getText())));
        final LinearGradient g = new LinearGradient(0, 0, w, 0, c, null, Shader.TileMode.MIRROR);
        t.getPaint().setShader(g);
        int gl = glowOf(fx);
        if (gl != 0) t.setShadowLayer(Ui.dp(6), 0, 0, (gl & 0x00FFFFFF) | 0xCC000000);
        if ("glitch".equals(fx)) t.setShadowLayer(0.1f, Ui.dp(1.5f), 0, 0xFF4DFFEA);
        final android.graphics.Matrix m = new android.graphics.Matrix();
        final android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 2f);
        va.setDuration(3200);
        va.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        va.setInterpolator(new android.view.animation.LinearInterpolator());
        va.addUpdateListener(a -> { m.setTranslate(w * (float) a.getAnimatedValue(), 0); g.setLocalMatrix(m); t.invalidate(); });
        RUN.put(t, va);
        t.addOnAttachStateChangeListener(new android.view.View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(android.view.View v) { if (RUN.get(t) == va && !va.isStarted()) va.start(); }
            @Override public void onViewDetachedFromWindow(android.view.View v) { va.cancel(); }
        });
        if (t.isAttachedToWindow()) va.start();
        t.invalidate();
    }
}
