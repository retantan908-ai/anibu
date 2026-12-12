# Anibu

Aplikasi Android (Java native) untuk nonton anime + komunitas. Data akun/chat/clan disimpan di **server sendiri** (Pterodactyl),
lihat `server/README.md`.

- Katalog & video: `https://rest-api-anime-muehehehe.vercel.app` (cadangan `http://node-free-sgp-5.hostkita.xyz:20573`), lihat `ApiClient.BASES`.
- Server Anibu: folder `server/` (Node.js tanpa dependensi). Isi alamatnya di aplikasi (Profil → Alamat server),
  atau tulis di `Net.DEFAULT_BASE` sebelum build supaya APK langsung terhubung.
- Border avatar: file di `app/src/main/assets/borders/` (`free_*` bebas dipakai, lainnya eksklusif lewat Admin Panel).
- Build APK: GitHub Actions (`Build Anibu APK`).
