# Anibu Server (Pterodactyl)

Backend untuk aplikasi Anibu: akun, ID, chat, clan, komentar, pengumuman, laporan, saran, admin panel.
Tanpa paket npm. Semua data ada di `data/db.json`, jadi **hapus/update APK tidak menghapus data**.

## Pasang di Pterodactyl
1. Buat server dengan egg **Node.js** (Node 18 atau lebih baru).
2. Upload isi folder ini ke File Manager: `server.js`, `package.json`, dan folder `public/`.
3. Startup command / main file: `node server.js` (atau `server.js`). Port diambil dari variabel `SERVER_PORT` yang
   disediakan Pterodactyl otomatis, jadi cukup pakai port dari tab Network (Allocation).
4. Start server. Di console harus muncul: `Anibu server on port ...`.
5. Tes dari HP: buka `http://IP:PORT/health`, harus keluar `{"ok":true,...}`.
6. Admin panel web: `http://IP:PORT/` (login dengan akun Super Admin).

## Di aplikasi
Buka aplikasi, isi alamat `IP:PORT` saat diminta (atau Profil → Alamat server).

## Akun pertama
Orang pertama yang mendaftar di server baru otomatis **ID 1 dan Super Admin**. Daftar sendiri dulu sebelum membagikan APK.
ID berikutnya bertambah otomatis (2, 3, ...). Super Admin bisa menambah Admin/Moderator, menyetujui perangkat staf, dan mereset sandi.

## Backup
Salin `data/db.json` (File Manager → download). Untuk memulihkan, taruh kembali di folder `data/` lalu restart.

## Catatan keamanan
- Koneksi lewat HTTP biasa (port Pterodactyl), jadi kata sandi tidak terenkripsi di jalan. Kalau bisa, taruh di belakang
  domain HTTPS (Cloudflare Tunnel / reverse proxy) dan isi alamat `https://domain-kamu` di aplikasi.
- Kata sandi disimpan dengan hash scrypt. Login dibatasi percobaannya.
- Tidak ada verifikasi email (server tidak punya SMTP). Staf dilindungi peran + persetujuan perangkat oleh Super Admin.
