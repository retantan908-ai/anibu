package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;

/** Live Global Chat feed (latest 60 messages), shared by Home and the Chat tab. */
final class ChatRepo {
    static final class Msg {
        String id = "", uid = "", name = "", text = "", clan = "";
        long time;
    }

    static final ArrayList<Msg> messages = new ArrayList<>();
    static String error = "";
    private static final ArrayList<Runnable> listeners = new ArrayList<>();
    private static ListenerRegistration reg;

    private ChatRepo() {}

    static void listen(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void unlisten(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    static void onAuth(String uid) {
        if (reg != null) { reg.remove(); reg = null; }
        messages.clear();
        error = "";
        if (uid.isEmpty() || !Session.available) { fire(); return; }
        reg = Session.db.collection("globalChat")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(60)
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override public void onEvent(QuerySnapshot snap, FirebaseFirestoreException e) {
                        if (e != null) {
                            error = "Chat tidak bisa dimuat: " + e.getMessage();
                            fire();
                            return;
                        }
                        if (snap == null) return;
                        error = "";
                        ArrayList<Msg> list = new ArrayList<>();
                        for (DocumentSnapshot d : snap.getDocuments()) {
                            Msg m = new Msg();
                            m.id = d.getId();
                            m.uid = str(d.getString("uid"));
                            m.name = str(d.getString("name"));
                            m.text = str(d.getString("text"));
                            m.clan = str(d.getString("clan"));
                            Date t = d.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                            m.time = t == null ? System.currentTimeMillis() : t.getTime();
                            list.add(m);
                        }
                        Collections.reverse(list);
                        messages.clear();
                        messages.addAll(list);
                        fire();
                    }
                });
    }

    private static String str(String s) { return s == null ? "" : s; }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("anibu", Context.MODE_PRIVATE);
    }

    static void markSeen(Context c) {
        long latest = messages.isEmpty() ? 0 : messages.get(messages.size() - 1).time;
        prefs(c).edit().putLong("chatSeen", latest).apply();
    }

    static int unread(Context c) {
        long seen = prefs(c).getLong("chatSeen", 0);
        String me = Session.uid();
        int n = 0;
        for (Msg m : messages) if (m.time > seen && !m.uid.equals(me)) n++;
        return n;
    }

    static int activeSenders() {
        java.util.HashSet<String> set = new java.util.HashSet<>();
        for (Msg m : messages) set.add(m.uid);
        return set.size();
    }
}
