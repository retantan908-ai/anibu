package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Saves the stack trace of a crash and shows it (with a copy button) the next time the app opens. */
final class CrashLog {
    private CrashLog() {}

    private static File file(Context c) { return new File(c.getFilesDir(), "last_crash.txt"); }

    static void install(Context c) {
        final Context app = c.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        if (prev != null && prev.getClass().getName().startsWith("com.anibu.app.CrashLog")) return;
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    e.printStackTrace(new PrintWriter(sw));
                    String head = "NexaStream 0.12.0 | " + Build.MANUFACTURER + " " + Build.MODEL + " | Android " + Build.VERSION.RELEASE
                            + " (API " + Build.VERSION.SDK_INT + ") | thread " + t.getName() + "\n\n";
                    FileOutputStream o = new FileOutputStream(file(app));
                    o.write((head + sw).getBytes("UTF-8"));
                    o.close();
                } catch (Throwable ignored) { /* never make a crash worse */ }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }

    static void showIfAny(final Activity a) {
        try {
            File f = file(a);
            if (!f.exists()) return;
            byte[] b = new byte[(int) Math.min(f.length(), 12000)];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(b);
            in.close();
            f.delete();
            final String txt = new String(b, 0, Math.max(n, 0), "UTF-8");
            String shown = txt.length() > 3500 ? txt.substring(0, 3500) : txt;
            android.widget.ScrollView sv = new android.widget.ScrollView(a);
            android.widget.TextView tv = new android.widget.TextView(a);
            tv.setText(shown);
            tv.setTextSize(11);
            tv.setTextIsSelectable(true);
            tv.setPadding(40, 20, 40, 20);
            sv.addView(tv);
            new AlertDialog.Builder(a)
                    .setTitle("Aplikasi sempat crash")
                    .setView(sv)
                    .setPositiveButton("Salin", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("crash", txt));
                        }
                    })
                    .setNegativeButton("Tutup", null)
                    .show();
        } catch (Throwable ignored) { /* diagnostics only */ }
    }
}
