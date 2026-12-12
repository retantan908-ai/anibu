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
        String uid = "", username = "", email = "", bio = "", clanTag = "", border = "";
        java.util.ArrayList<String> ownedBorders = new java.util.ArrayList<>();
        long exp, anicoin, points, numId;
        boolean verified, banned;

        int level() { return (int) (1 + exp / 300); }
    }

    static boolean available;
    static FirebaseAuth auth;
    static FirebaseFirestore db;
    static Profile me;
    static String role = "";
    static boolean emailVerified;
    static String photo = "";
    static boolean photoKnown;
    static boolean roleLoaded;

    private static boolean started;
    private static ListenerRegistration userReg, roleReg, profReg;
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
        if (profReg != null) { profReg.remove(); profReg = null; }
        me = null;
        role = "";
        photo = "";
        photoKnown = false;
        roleLoaded = false;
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
                            p.border = nz(s.getString("border"), "");
                            p.numId = num(s.getLong("numId"));
                            Object ob = s.get("ownedBorders");
                            if (ob instanceof java.util.List) for (Object o : (java.util.List<?>) ob) if (o != null) p.ownedBorders.add(String.valueOf(o));
                            me = p;
                            maybeAllocateId(uid);
                        }
                        fire();
                    }
                });
        roleReg = db.collection("roles").document(uid)
                .addSnapshotListener(new com.google.firebase.firestore.EventListener<DocumentSnapshot>() {
                    @Override public void onEvent(DocumentSnapshot s, com.google.firebase.firestore.FirebaseFirestoreException e) {
                        role = (s != null && s.exists()) ? nz(s.getString("role"), "") : "";
                        roleLoaded = s != null && e == null;
                        if (roleLoaded && role.isEmpty()) claimSuperAdmin(uid);
                        maybeAllocateId(uid);
                        fire();
                    }
                });
        profReg = db.collection("profiles").document(uid)
                .addSnapshotListener(new com.google.firebase.firestore.EventListener<DocumentSnapshot>() {
                    @Override public void onEvent(DocumentSnapshot s, com.google.firebase.firestore.FirebaseFirestoreException e) {
                        if (s == null || e != null) return;
                        Profiles.Prof p = Profiles.from(s);
                        photo = p.photo;
                        Profiles.put(uid, p);
                        Profiles.syncIfNeeded(p);
                        photoKnown = true;
                        fire();
                    }
                });
        fire();
    }

    private static boolean allocating;

    /**
     * Every account gets a running number (ID). ID 1 is reserved for the Super Admin: the counter document
     * can only be created by a super admin, so nobody else can take 1 first.
     */
    private static void maybeAllocateId(final String uid) {
        if (allocating || db == null || me == null || me.numId > 0 || !roleLoaded) return;
        allocating = true;
        final com.google.firebase.firestore.DocumentReference counter = db.collection("meta").document("counter");
        final com.google.firebase.firestore.DocumentReference userRef = db.collection("users").document(uid);
        db.runTransaction(new com.google.firebase.firestore.Transaction.Function<Void>() {
            @Override public Void apply(com.google.firebase.firestore.Transaction tr)
                    throws com.google.firebase.firestore.FirebaseFirestoreException {
                DocumentSnapshot c = tr.get(counter);
                DocumentSnapshot u = tr.get(userRef);
                if (u.getLong("numId") != null) return null;
                long next;
                if (!c.exists()) {
                    if (!isSuper()) throw new com.google.firebase.firestore.FirebaseFirestoreException(
                            "counter belum dibuat", com.google.firebase.firestore.FirebaseFirestoreException.Code.ABORTED);
                    next = 1;
                    java.util.Map<String, Object> m = new java.util.HashMap<>();
                    m.put("next", 2L);
                    tr.set(counter, m);
                } else {
                    Long n = c.getLong("next");
                    next = n == null ? 1 : n;
                    tr.update(counter, "next", next + 1);
                }
                tr.update(userRef, "numId", next);
                return null;
            }
        }).addOnCompleteListener(t -> allocating = false);
    }

    private static boolean claiming;

    /** First account ever to sign in claims meta/bootstrap and becomes super admin (rules enforce "only once"). */
    private static void claimSuperAdmin(final String uid) {
        if (claiming || db == null) return;
        claiming = true;
        db.collection("meta").document("bootstrap").get().addOnCompleteListener(t -> {
            if (!t.isSuccessful() || t.getResult() == null || t.getResult().exists()) { claiming = false; return; }
            java.util.Map<String, Object> boot = new java.util.HashMap<>();
            boot.put("uid", uid);
            boot.put("createdAt", com.google.firebase.firestore.FieldValue.serverTimestamp());
            java.util.Map<String, Object> r = new java.util.HashMap<>();
            r.put("role", "superadmin");
            r.put("email", me == null ? "" : me.email);
            r.put("createdAt", com.google.firebase.firestore.FieldValue.serverTimestamp());
            com.google.firebase.firestore.WriteBatch b = db.batch();
            b.set(db.collection("meta").document("bootstrap"), boot);
            b.set(db.collection("roles").document(uid), r);
            b.commit().addOnCompleteListener(x -> claiming = false);
        });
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
