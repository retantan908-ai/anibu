package com.anibu.app;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

/** Cek notifikasi ketika aplikasi sedang tidak dibuka (JobScheduler berkala, bertahan setelah restart HP). */
public class BgNotify extends JobService {
    private static final int JOB_ID = 4417;
    private boolean finished;

    static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            for (JobInfo j : js.getAllPendingJobs()) if (j.getId() == JOB_ID) return;
            JobInfo.Builder b = new JobInfo.Builder(JOB_ID, new ComponentName(c, BgNotify.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(15 * 60 * 1000L)
                    .setPersisted(true);
            js.schedule(b.build());
        } catch (Exception ignored) { }
    }

    @Override public boolean onStartJob(final JobParameters p) {
        finished = false;
        final Context c = getApplicationContext();
        Net.init(c);
        if (!Session.loggedIn() || !ProfileMenuScreen.notifOn(c) || !ProfileMenuScreen.notifSystem(c)) return false;
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable timeout = () -> done(p);
        h.postDelayed(timeout, 25000);
        Net.get("/notifs", (res, err) -> {
            try {
                if (res != null) {
                    JSONArray items = res.optJSONArray("items");
                    SharedPreferences sp = c.getSharedPreferences("anibu", Context.MODE_PRIVATE);
                    long last = sp.getLong("notifLast", -1), max = Math.max(last, 0);
                    for (int i = items == null ? -1 : items.length() - 1; i >= 0; i--) {
                        JSONObject n = items.optJSONObject(i);
                        if (n == null) continue;
                        long id = n.optLong("id");
                        if (last >= 0 && id > last && !n.optBoolean("read")) Notifier.system(c, n);
                        max = Math.max(max, id);
                    }
                    sp.edit().putLong("notifLast", max).apply();
                }
            } catch (Exception ignored) { }
            h.removeCallbacks(timeout);
            done(p);
        });
        return true;
    }

    private void done(JobParameters p) {
        if (finished) return;
        finished = true;
        jobFinished(p, false);
    }

    @Override public boolean onStopJob(JobParameters p) { finished = true; return true; }
}
