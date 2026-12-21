package com.anibu.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Notifikasi instan: layanan latar belakang menahan koneksi long-poll ke server dan menampilkan notifikasi saat itu juga. */
public class NotifyService extends Service {
    private static final int FG_ID = 7001;
    private volatile boolean run;
    private Thread th;

    static boolean enabled(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE).getBoolean("notifInstant", true); }

    static void start(Context c) {
        try {
            if (!enabled(c)) return;
            Intent i = new Intent(c, NotifyService.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
        } catch (Exception ignored) { /* dilarang dari latar belakang: dicoba lagi saat aplikasi dibuka */ }
    }

    /** Ask once to be exempt from battery optimisation, otherwise many phones kill the background service. */
    static void askBattery(android.app.Activity a, boolean force) {
        try {
            if (Build.VERSION.SDK_INT < 23) return;
            android.content.SharedPreferences sp = a.getSharedPreferences("anibu", Context.MODE_PRIVATE);
            if (!force && sp.getBoolean("battAsked", false)) return;
            android.os.PowerManager pm = (android.os.PowerManager) a.getSystemService(Context.POWER_SERVICE);
            if (pm.isIgnoringBatteryOptimizations(a.getPackageName())) return;
            sp.edit().putBoolean("battAsked", true).apply();
            a.startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + a.getPackageName())));
        } catch (Exception ignored) { }
    }

    static void stop(Context c) { try { c.stopService(new Intent(c, NotifyService.class)); } catch (Exception ignored) { } }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("anibu_bg", "Notifikasi instan", NotificationManager.IMPORTANCE_MIN));
            PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "anibu_bg") : new Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.stat_notify_sync_noanim).setContentTitle("NexaStream aktif").setContentText("Menunggu notifikasi baru").setContentIntent(pi).setOngoing(true);
            if (Build.VERSION.SDK_INT >= 34) startForeground(FG_ID, b.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(FG_ID, b.build());
        } catch (Exception e) { stopSelf(); return START_NOT_STICKY; }
        Net.init(getApplicationContext());
        if (th == null || !th.isAlive()) {
            run = true;
            th = new Thread(this::loop, "nx-notify");
            th.start();
        }
        return START_STICKY;
    }

    @Override public void onDestroy() { run = false; if (th != null) th.interrupt(); super.onDestroy(); }

    private static void nap(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }

    private static String read(HttpURLConnection c, int code) throws Exception {
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        if (in == null) return "";
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[4096]; int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        return o.toString("UTF-8");
    }

    private void loop() {
        final Context ctx = getApplicationContext();
        final SharedPreferences sp = ctx.getSharedPreferences("anibu", Context.MODE_PRIVATE);
        while (run) {
            if (!enabled(ctx)) { stopSelf(); return; }
            if (!Session.loggedIn() || !sp.getBoolean("notifOn", true) || !sp.getBoolean("notifSys", true) || Net.base.isEmpty()) { nap(15000); continue; }
            HttpURLConnection c = null;
            try {
                long last = sp.getLong("notifLast", -1);
                boolean baseline = last < 0;
                c = (HttpURLConnection) new URL(Net.base + (baseline ? "/notifs" : "/notifs/wait?after=" + last)).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(40000);
                c.setRequestProperty("Authorization", "Bearer " + Net.token);
                int code = c.getResponseCode();
                String body = read(c, code);
                if (code != 200) { nap(10000); continue; }
                JSONArray items = new JSONObject(body).optJSONArray("items");
                long max = Math.max(last, 0);
                for (int i = items == null ? -1 : items.length() - 1; i >= 0; i--) {
                    JSONObject n = items.optJSONObject(i);
                    if (n == null) continue;
                    long id = n.optLong("id");
                    if (!baseline && id > last && !n.optBoolean("read")) Notifier.system(ctx, n);
                    max = Math.max(max, id);
                }
                if (max != last) sp.edit().putLong("notifLast", max).apply();
                if (baseline) nap(500);
            } catch (Exception e) {
                nap(8000);
            } finally {
                if (c != null) c.disconnect();
            }
        }
    }
}
