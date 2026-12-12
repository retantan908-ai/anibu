# Anibu Android (v0.4.0)

Native Java Android app: anime catalog + community (Home, Explore, Global Chat, Clan, Profile) with an Admin Panel for Android and Web.

## What is in v0.4.0

- Home screen rebuilt to match the design reference: header, profile card (EXP / Anicoin / Collection Point), swipeable banner, Trending Anime with view counts, Clan Teratas, Global Chat, floating bottom navigation with the raised centre button (opens the feature sheet), opening screen.
- Vector icons (no more font glyphs), edge-to-edge layout that works on Android 15.
- Video player: ExoPlayer with redirect/User-Agent support, WebView fallback with fullscreen and pop-up/ad-redirect blocking, automatic next-server on failure, 16:9 stage, episode + server pickers.
- Global Chat (Firestore, live), Profile screen with sign out / bio / email verification, Notifications (announcements), Clan ranking.
- Admin Panel on Android (`AdminActivity`) and Web (`admin-web/`).
- Catalog parser accepts any JSON nesting; posters missing from list endpoints are fetched from the detail endpoint.

## Firebase setup (do this once)

1. Firebase Console > Firestore Database > **Rules**: paste `firestore.rules`, **Publish**.
2. Authentication > Sign-in method: Email/Password enabled.
3. Register in the app, open the verification email and tap the link.
4. Make yourself Super Admin: Firestore > Start collection `roles` > Document ID = your **uid** (Authentication > Users) > field `role` (string) = `superadmin`.
5. Open Admin Panel (centre button > Admin Panel). A Super Admin's first device is trusted automatically; other staff devices wait for approval under "Staf & Perangkat".
6. Optional composite indexes are not needed; all queries use a single `orderBy`.

### Web admin
1. Firebase Console > Project settings > Your apps > add a **Web app**; copy its config into `admin-web/firebase-config.js`.
2. Authentication > Settings > Authorized domains: add the domain where you host `admin-web/` (GitHub Pages, Firebase Hosting, ...).

## Roles

| Role | Can |
|---|---|
| Moderator | delete chat messages, block users from chat |
| Admin | + verified badge, clan tag, EXP/Anicoin/Points, clans, announcements |
| Super Admin | + staff roles, approve/revoke staff devices |

Staff actions need a verified email + role document (enforced by the Firestore rules). **Device approval is enforced by the panels only** (Android and Web); enforcing it on the server needs a Cloud Function or custom claims (Blaze plan).

## Known limits

- The watch counter behind Trending lets any signed-in user add +1 per playback. Move it to a Cloud Function before running a "most watched wins" event.
- Streaming API (`https://www.sankavollerei.web.id`) response shapes could not be verified while writing this version; parsers are tolerant, and error messages list the keys the API returned so mismatches are easy to report.
- `usesCleartextTraffic` is on so embed players that use `http://` can load.

## Build APK

GitHub Actions builds a debug APK on each push to `main` (Actions > Build Anibu APK > artifact `anibu-debug-apk`).

## v0.5.0

- **API**: `https://rest-api-anime-muehehehe.vercel.app` (fallback `http://node-free-sgp-5.hostkita.xyz:20573`), see `ApiClient.BASES`.
  Routes used: `/api/trending`, `/api/ongoing`, `/api/search?q=`, `/api/series/:id`, `/api/episode/:id`, `/api/url/:slug`.
- **Edit profil**: foto (disimpan sebagai JPEG kecil di `profiles/{uid}`), nama, bio, border. Border = file di `app/src/main/assets/borders/`;
  `free_*` bebas dipakai, lainnya eksklusif dan diberikan admin lewat kolom "Border eksklusif" di tab Pengguna.
- **Super Admin pertama**: akun pertama yang login setelah rules dipublish otomatis jadi Super Admin (`meta/bootstrap`). Verifikasi emailnya agar hak staf aktif.
- **Komentar** per episode, **Laporan** (tekan lama chat/komentar) dan **Saran** (Profil > Kirim saran), dikelola di Admin Panel.
- Publish ulang `firestore.rules` di Firebase Console setelah update ini.

## v0.5.1

- Video: `/api/episode/:id` → `data.stream[].video_data[]` (MP4 langsung, 720p dulu lalu 480p/1080p/360p; server lain jadi cadangan otomatis).
- Buat clan (tag, nama, deskripsi, foto), gabung, dan keluar dari clan (Beranda → Clan). Publish ulang `firestore.rules`.

## v0.6.0

- Navigasi bawah dan kartu bergaya liquid glass. Beranda: Genre/Katalog, Lanjutkan Nonton (riwayat lokal), jadwal hari ini, Anime Terbaru.
- ID akun berurutan. Super Admin selalu ID 1 (counter `meta/counter` hanya bisa dibuat Super Admin). Cari pengguna di Admin Panel dengan ID.
- Tombol Admin Panel ada paling bawah di Profil.
- Publish ulang `firestore.rules`, lalu login dengan akun Super Admin lebih dulu supaya dapat ID 1.
