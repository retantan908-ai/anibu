package com.anibu.app;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;

/** Who is signed in, their Firestore profile and (for staff) their admin role. */
final class Session {
    static final class Profile {
        String uid = "", username = "", email = "", bio = "", clanTag = "";
        long exp, anicoin, points;
        boolean verified, banned;

        int level() { return (int) (1 + exp / 300); }
    }

    static boolean available;
    static FirebaseAuth auth;
    static FirebaseFirestore db;
    static Profile me;
    static String role = "";
    static boolean emailVerified;

    private static boolean started;
    private static ListenerRegistration userReg, roleReg;
    private static final ArrayList<Runnable> listeners = new ArrayList<>();

    private Session() {}

    static void listen(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void unlisten(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    static boolean loggedIn() { return auth != null && auth.getCurrentUser() != null; }
    static String uid() { return loggedIn() ? auth.getCurrentUser().getUid() : ""; }
    static boolean isStaff() { return role.equals("moderator") || role.equals("admin") || role.equals("superadmin"); }
    static boolean isAdmin() { return role.equals("admin") || role.equals("superadmin"); }
    static boolean isSuper() { return role.equals("superadmin"); }

    static void start() {
        if (started) return;
        started = true;
        try {
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();
            available = true;
        } catch (Throwable t) {
            available = false;
            return;
        }
        auth.addAuthStateListener(new FirebaseAuth.AuthStateListener() {
            @Override public void onAuthStateChanged(FirebaseAuth a) { onAuth(a.getCurrentUser()); }
        });
    }

    private static void onAuth(final FirebaseUser user) {
        if (userReg != null) { userReg.remove(); userReg = null; }
        if (roleReg != null) { roleReg.remove(); roleReg = null; }
        me = null;
        role = "";
        emailVerified = user != null && user.isEmailVerified();
        ChatRepo.onAuth(user == null ? "" : user.getUid());
        if (user == null) { fire(); return; }

        final String uid = user.getUid();
        final String fallbackName = user.getEmail() == null ? "Pengguna"
                : user.getEmail().split("@")[0];
        me = new Profile();
        me.uid = uid;
        me.username = fallbackName;
        me.email = user.getEmail() == null ? "" : user.getEmail();
        userReg = db.collection("users").document(uid)
                .addSnapshotListener(new com.google.firebase.firestore.EventListener<DocumentSnapshot>() {
                    @Override public void onEvent(DocumentSnapshot s, com.google.firebase.firestore.FirebaseFirestoreException e) {
                        if (s != null && s.exists()) {
                            Profile p = new Profile();
                            p.uid = uid;
                            p.username = nz(s.getString("username"), fallbackName);
                            p.email = nz(s.getString("email"), me == null ? "" : me.email);
                            p.bio = nz(s.getString("bio"), "");
                            p.clanTag = nz(s.getString("clanTag"), "");
                            p.exp = num(s.getLong("exp"));
                            p.anicoin = num(s.getLong("anicoin"));
                            p.points = num(s.getLong("points"));
                            p.verified = Boolean.TRUE.equals(s.getBoolean("verified"));
                            p.banned = Boolean.TRUE.equals(s.getBoolean("banned"));
                            me = p;
                        }
                        fire();
                    }
                });
        roleReg = db.collection("roles").document(uid)
                .addSnapshotListener(new com.google.firebase.firestore.EventListener<DocumentSnapshot>() {
                    @Override public void onEvent(DocumentSnapshot s, com.google.firebase.firestore.FirebaseFirestoreException e) {
                        role = (s != null && s.exists()) ? nz(s.getString("role"), "") : "";
                        fire();
                    }
                });
        fire();
    }

    /** Re-read email-verified status from the server (after the user taps the link in the mail). */
    static void reloadUser(final Runnable done) {
        if (!loggedIn()) { if (done != null) done.run(); return; }
        auth.getCurrentUser().reload().addOnCompleteListener(new com.google.android.gms.tasks.OnCompleteListener<Void>() {
            @Override public void onComplete(com.google.android.gms.tasks.Task<Void> t) {
                FirebaseUser u = auth.getCurrentUser();
                emailVerified = u != null && u.isEmailVerified();
                if (u != null) u.getIdToken(true); // refresh token so rules see email_verified
                fire();
                if (done != null) done.run();
            }
        });
    }

    private static String nz(String s, String def) { return s == null || s.isEmpty() ? def : s; }
    private static long num(Long l) { return l == null ? 0 : l; }
}
