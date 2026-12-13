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
Supaya pengguna lain TIDAK diminta mengisi alamat: edit file `app/src/main/assets/server.txt` di repo APK, tulis satu baris
`http://IP:PORT`, lalu build ulang APK. Kalau file itu kosong, aplikasi akan meminta alamat saat dibuka
(atau lewat Profil → Alamat server).

## Fitur server (v0.8)
- EXP + Anicoin tiap menonton episode (sekali per episode per hari) dan absen harian — nilainya bisa diubah di Admin → Pengaturan.
- Clan: detail, donasi Anicoin, chat clan, ketua bisa edit/kick, level naik tiap 1000 poin.
- Admin: dashboard, pengguna terbaru, mute, hadiah (satu orang / semua), bersihkan chat, log aktivitas, buka-tutup pendaftaran/chat/komentar.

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

## Login Google (v0.9)
1. Google Cloud Console → APIs & Services → Credentials → buat **OAuth client ID** tipe **Web application** (salin Client ID-nya)
   dan satu lagi tipe **Android** (package `com.anibu.app`, SHA-1 dari APK; SHA dicetak di log GitHub Actions langkah "signingReport").
2. Di Pterodactyl isi variabel environment `GOOGLE_CLIENT_ID` dengan **Web** Client ID tadi, lalu restart server.
3. Daftar dengan email dimatikan; akun lama masih bisa masuk lewat tombol "Masuk dengan email". Untuk menyalakan lagi: `ALLOW_EMAIL_SIGNUP=1`.

## Trakteer
Di Trakteer → Integrasi → Webhook: URL `http://IP:PORT/webhook/trakteer`, lalu isi tokennya di Admin → Pengaturan.
Donatur menulis `ID <angka>` di pesan agar tercatat di akunnya.

## Backup otomatis ke Telegram
Server mengirim file `db.json` (tanpa sesi login) ke Telegram owner tiap 6 jam (dan 1 menit setelah start).
Isi lewat Admin → Pengaturan → "Backup otomatis ke Telegram" (token bot dari @BotFather, ID angka owner, username),
atau lewat env `TELEGRAM_BOT_TOKEN` dan `TELEGRAM_CHAT_ID`. Tekan Start di bot dulu supaya bot boleh mengirim pesan.
Foto upload Market (`data/uploads`) tidak ikut terkirim; salin folder itu manual kalau mau.
