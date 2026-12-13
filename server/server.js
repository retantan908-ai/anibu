'use strict';
// Anibu backend for Pterodactyl (Node.js egg). No npm packages needed.
// Start command: node server.js     Port: env SERVER_PORT / PORT (default 3000)
// Data: DATA_DIR (default ./data)/db.json  -> keep the data folder, it survives app updates.
const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const PORT = parseInt(process.env.SERVER_PORT || process.env.PORT || '3000', 10);
const DATA_DIR = process.env.DATA_DIR || path.join(__dirname, 'data');
const DB_FILE = path.join(DATA_DIR, 'db.json');
fs.mkdirSync(DATA_DIR, { recursive: true });

// ------------------------------------------------------------------ storage
let db = { seq: 0, nextUser: 1, users: [], sessions: {}, chat: [], comments: {}, clans: [], announcements: [],
  stats: {}, reports: [], suggestions: [], devices: [], clanChat: {}, audit: [],
  settings: { registerOpen: true, chatOpen: true, commentsOpen: true, watchCoins: 5, watchExp: 10, dailyCoins: 25 } };
try { db = Object.assign(db, JSON.parse(fs.readFileSync(DB_FILE, 'utf8'))); } catch (e) { /* first run */ }
db.settings = Object.assign({ registerOpen: true, chatOpen: true, commentsOpen: true, watchCoins: 5, watchExp: 10, dailyCoins: 25 }, db.settings || {});
db.clanChat = db.clanChat || {}; db.audit = db.audit || [];
let saveTimer = null;
function save() {
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    const tmp = DB_FILE + '.tmp';
    fs.writeFile(tmp, JSON.stringify(db), (err) => { if (!err) fs.rename(tmp, DB_FILE, () => {}); });
  }, 300);
}
process.on('SIGTERM', () => { try { fs.writeFileSync(DB_FILE, JSON.stringify(db)); } catch (e) {} process.exit(0); });
process.on('SIGINT', () => { try { fs.writeFileSync(DB_FILE, JSON.stringify(db)); } catch (e) {} process.exit(0); });
const nid = () => ++db.seq;
const now = () => Date.now();

// ------------------------------------------------------------------ helpers
class HttpError extends Error { constructor(code, msg) { super(msg); this.code = code; } }
const bad = (m) => new HttpError(400, m), deny = (m) => new HttpError(403, m || 'Tidak diizinkan.'), nf = (m) => new HttpError(404, m || 'Tidak ditemukan.');
const str = (v, max) => (typeof v === 'string' ? v.trim().slice(0, max) : '');
const ROLES = ['moderator', 'admin', 'superadmin'];
const rank = (r) => ROLES.indexOf(r) + 1;

function hashPass(p) { const salt = crypto.randomBytes(16).toString('hex'); return salt + ':' + crypto.scryptSync(p, salt, 32).toString('hex'); }
function checkPass(p, stored) {
  const [salt, h] = String(stored).split(':');
  if (!salt || !h) return false;
  const x = crypto.scryptSync(p, salt, 32);
  const y = Buffer.from(h, 'hex');
  return x.length === y.length && crypto.timingSafeEqual(x, y);
}
const hits = new Map();
function throttle(key, max, windowMs) {
  const t = now(), arr = (hits.get(key) || []).filter((x) => t - x < windowMs);
  if (arr.length >= max) throw new HttpError(429, 'Terlalu banyak percobaan. Tunggu sebentar.');
  arr.push(t); hits.set(key, arr);
}
setInterval(() => { const t = now(); for (const [k, a] of hits) if (!a.some((x) => t - x < 3600000)) hits.delete(k); }, 600000).unref();

const userById = (id) => db.users.find((u) => u.id === id);
const pub = (u) => ({ id: u.id, numId: u.numId, username: u.username, photo: u.photo || '', border: u.border || '', clanTag: u.clanTag || '', verified: !!u.verified });
const priv = (u) => ({ dailyDone: u.lastDaily === dayKey(), muted: (u.mutedUntil || 0) > now(), lastSeen: u.lastSeen || 0, id: u.id, numId: u.numId, username: u.username, email: u.email, bio: u.bio || '', photo: u.photo || '',
  border: u.border || '', ownedBorders: u.ownedBorders || [], clanTag: u.clanTag || '', exp: u.exp || 0, anicoin: u.anicoin || 0,
  points: u.points || 0, verified: !!u.verified, banned: !!u.banned, role: u.role || '', createdAt: u.createdAt });
function newToken(uid) { const t = crypto.randomBytes(32).toString('hex'); db.sessions[t] = { uid, at: now() }; save(); return t; }

function auth(req, required = true) {
  const m = /^Bearer (\w+)$/.exec(req.headers.authorization || '');
  const s = m && db.sessions[m[1]];
  const u = s && userById(s.uid);
  if (!u) { if (required) throw new HttpError(401, 'Silakan masuk dulu.'); return null; }
  u.lastSeen = now();
  return u;
}
// staff endpoints: role must be high enough and (unless superadmin) the device must be approved
function staff(req, min) {
  const u = auth(req);
  if (rank(u.role) < rank(min)) throw deny('Perannya belum cukup.');
  if (u.role !== 'superadmin') {
    const did = str(req.headers['x-device'], 80);
    const d = db.devices.find((x) => x.uid === u.id && x.deviceId === did);
    if (!d || !d.approved) throw deny('Perangkat ini belum disetujui Super Admin.');
  }
  return u;
}
const notBanned = (u) => {
  if (u.banned) throw deny('Akunmu dibatasi oleh moderator.');
  if ((u.mutedUntil || 0) > now()) throw deny('Kamu di-mute sampai ' + new Date(u.mutedUntil).toLocaleString('id-ID', { timeZone: 'Asia/Jakarta' }) + '.');
};
const logA = (u, action) => { db.audit.push({ id: nid(), by: u.username, byNum: u.numId, action: String(action).slice(0, 200), time: now() }); if (db.audit.length > 500) db.audit.splice(0, db.audit.length - 500); };
const dayKey = () => new Date(now() + 7 * 3600000).toISOString().slice(0, 10); // WIB day
const clanLevel = (points) => 1 + Math.floor((points || 0) / 1000);

// ------------------------------------------------------------------- routes
const routes = [];
const route = (method, pattern, fn) => routes.push({ method, re: new RegExp('^' + pattern.replace(/:(\w+)/g, '([^/]+)') + '$'), names: [...pattern.matchAll(/:(\w+)/g)].map((m) => m[1]), fn });

route('GET', '/health', () => ({ ok: true, name: 'anibu', users: db.users.length, time: now() }));

route('POST', '/auth/register', (req, p, b) => {
  throttle('reg:' + req.ip, 8, 3600000);
  if (!db.settings.registerOpen && db.nextUser > 1) throw deny('Pendaftaran akun baru sedang ditutup.');
  const email = str(b.email, 120).toLowerCase(), username = str(b.username, 20), password = typeof b.password === 'string' ? b.password : '';
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) throw bad('Format email tidak valid.');
  if (!/^[A-Za-z0-9_.-]{3,20}$/.test(username)) throw bad('Nama 3–20 karakter: huruf, angka, titik, strip, garis bawah.');
  if (password.length < 6 || password.length > 100) throw bad('Kata sandi minimal 6 karakter.');
  if (db.users.some((u) => u.email === email)) throw bad('Email sudah terdaftar.');
  if (db.users.some((u) => u.username.toLowerCase() === username.toLowerCase())) throw bad('Nama pengguna sudah dipakai.');
  const numId = db.nextUser++;
  const u = { id: 'u' + numId, numId, email, username, pass: hashPass(password), bio: '', photo: '', border: '', ownedBorders: [],
    clanTag: '', exp: 0, anicoin: 0, points: 0, verified: false, banned: false, role: numId === 1 ? 'superadmin' : '', createdAt: now() };
  db.users.push(u);
  const token = newToken(u.id);
  return { ok: true, token, user: priv(u) };
});
route('POST', '/auth/login', (req, p, b) => {
  const email = str(b.email, 120).toLowerCase();
  throttle('login:' + req.ip, 20, 600000); throttle('login:' + email, 8, 600000);
  const u = db.users.find((x) => x.email === email || x.username.toLowerCase() === email);
  if (!u || !checkPass(typeof b.password === 'string' ? b.password : '', u.pass)) throw bad('Email atau kata sandi salah.');
  return { ok: true, token: newToken(u.id), user: priv(u) };
});
route('POST', '/auth/logout', (req) => {
  const m = /^Bearer (\w+)$/.exec(req.headers.authorization || '');
  if (m) { delete db.sessions[m[1]]; save(); }
  return { ok: true };
});
route('POST', '/auth/password', (req, p, b) => {
  const u = auth(req);
  if (!checkPass(String(b.old || ''), u.pass)) throw bad('Kata sandi lama salah.');
  const n = String(b.new || '');
  if (n.length < 6) throw bad('Kata sandi baru minimal 6 karakter.');
  u.pass = hashPass(n); save();
  return { ok: true };
});

route('GET', '/me', (req) => ({ ok: true, user: priv(auth(req)) }));
route('PUT', '/me', (req, p, b) => {
  const u = auth(req);
  if (b.username !== undefined) {
    const n = str(b.username, 20);
    if (!/^[A-Za-z0-9_.-]{3,20}$/.test(n)) throw bad('Nama 3–20 karakter: huruf, angka, titik, strip, garis bawah.');
    if (db.users.some((x) => x.id !== u.id && x.username.toLowerCase() === n.toLowerCase())) throw bad('Nama pengguna sudah dipakai.');
    u.username = n;
  }
  if (b.bio !== undefined) u.bio = str(b.bio, 60);
  if (b.border !== undefined) {
    const br = str(b.border, 80);
    if (br && !/^free_/.test(br) && !(u.ownedBorders || []).includes(br)) throw deny('Border ini eksklusif.');
    u.border = br;
  }
  if (b.photo !== undefined) {
    if (typeof b.photo !== 'string' || b.photo.length > 60000) throw bad('Foto terlalu besar.');
    u.photo = b.photo;
  }
  save();
  return { ok: true, user: priv(u) };
});

route('GET', '/profiles', (req, p, b, q) => {
  const out = {};
  for (const id of String(q.get('ids') || '').split(',').slice(0, 50)) { const u = userById(id); if (u) out[id] = pub(u); }
  return { ok: true, profiles: out };
});

// chat
const chatOut = () => db.chat.slice(-60);
route('GET', '/chat', (req) => { auth(req); return { ok: true, messages: chatOut() }; });
route('POST', '/chat', (req, p, b) => {
  const u = auth(req); notBanned(u);
  if (!db.settings.chatOpen && !u.role) throw deny('Chat sedang ditutup.');
  const text = str(b.text, 300);
  if (!text) throw bad('Pesan kosong.');
  throttle('chat:' + u.id, 3, 4000);
  const m = { id: nid(), uid: u.id, name: u.username, clan: u.clanTag || '', text, time: now() };
  db.chat.push(m); if (db.chat.length > 500) db.chat.splice(0, db.chat.length - 500);
  save();
  return { ok: true, message: m };
});
route('DELETE', '/chat/:id', (req, p) => {
  logA(staff(req, 'moderator'), 'hapus pesan chat #' + p.id);
  db.chat = db.chat.filter((m) => String(m.id) !== p.id); save();
  return { ok: true };
});

// comments (one thread per episode)
const epKey = (s) => String(s).replace(/[^A-Za-z0-9._~-]/g, '_').slice(0, 120);
route('GET', '/comments/:ep', (req, p) => { auth(req); return { ok: true, comments: (db.comments[epKey(p.ep)] || []).slice(-50).reverse() }; });
route('POST', '/comments/:ep', (req, p, b) => {
  const u = auth(req); notBanned(u);
  if (!db.settings.commentsOpen && !u.role) throw deny('Komentar sedang ditutup.');
  const text = str(b.text, 300);
  if (!text) throw bad('Komentar kosong.');
  throttle('cmt:' + u.id, 3, 10000);
  const k = epKey(p.ep), list = (db.comments[k] = db.comments[k] || []);
  list.push({ id: nid(), uid: u.id, name: u.username, text, time: now() });
  if (list.length > 300) list.splice(0, list.length - 300);
  save();
  return { ok: true };
});
route('DELETE', '/comments/:ep/:id', (req, p) => {
  const u = auth(req), k = epKey(p.ep), list = db.comments[k] || [];
  const c = list.find((x) => String(x.id) === p.id);
  if (!c) throw nf();
  if (c.uid !== u.id && rank(u.role) < 1) throw deny();
  db.comments[k] = list.filter((x) => x !== c); save();
  return { ok: true };
});

// clans
const clanOut = (c) => Object.assign({}, c, { level: clanLevel(c.points), members: db.users.filter((u) => u.clanTag === c.tag).length, donors: undefined });
const clanOf = (tag) => db.clans.find((c) => c.tag === String(tag).toUpperCase());
function leaveClan(u) {
  const c = clanOf(u.clanTag);
  u.clanTag = '';
  if (!c) return;
  const rest = db.users.filter((x) => x.clanTag === c.tag);
  if (!rest.length) { db.clans = db.clans.filter((x) => x !== c); delete db.clanChat[c.tag]; return; }
  if (c.ownerUid === u.id) {
    rest.sort((x, y) => ((c.donors || {})[y.id] || 0) - ((c.donors || {})[x.id] || 0));
    c.ownerUid = rest[0].id; c.ownerName = rest[0].username;
  }
}
route('GET', '/clans', () => ({ ok: true, clans: db.clans.map(clanOut).sort((a, b) => b.points - a.points || b.members - a.members).slice(0, 50) }));
route('GET', '/clans/:tag', (req, p) => {
  auth(req);
  const c = clanOf(p.tag);
  if (!c) throw nf('Clan tidak ada.');
  const members = db.users.filter((u) => u.clanTag === c.tag).map((u) => Object.assign(pub(u), { owner: u.id === c.ownerUid, donated: (c.donors || {})[u.id] || 0, level: 1 + Math.floor((u.exp || 0) / 300) }))
    .sort((a, b) => (b.owner - a.owner) || b.donated - a.donated);
  return { ok: true, clan: clanOut(c), members };
});
route('POST', '/clans', (req, p, b) => {
  const u = auth(req); notBanned(u);
  if (u.clanTag) throw bad('Keluar dari clan lamamu dulu.');
  const tag = str(b.tag, 6).toUpperCase(), name = str(b.name, 24);
  if (!/^[A-Z0-9]{2,6}$/.test(tag)) throw bad('Tag harus 2–6 huruf/angka.');
  if (name.length < 3) throw bad('Nama clan minimal 3 karakter.');
  if (db.clans.some((c) => c.tag === tag)) throw bad('Tag sudah dipakai clan lain.');
  const photo = typeof b.photo === 'string' && b.photo.length <= 60000 ? b.photo : '';
  db.clans.push({ tag, name, desc: str(b.desc, 120), photo, level: 1, points: 0, donors: {}, ownerUid: u.id, ownerName: u.username, createdAt: now() });
  u.clanTag = tag; save();
  return { ok: true, user: priv(u) };
});
route('POST', '/clans/join', (req, p, b) => {
  const u = auth(req); notBanned(u);
  const tag = str(b.tag, 6).toUpperCase();
  if (u.clanTag) throw bad('Kamu sudah ada di clan.');
  if (!clanOf(tag)) throw nf('Clan tidak ada.');
  u.clanTag = tag; save();
  return { ok: true, user: priv(u) };
});
route('POST', '/clans/leave', (req) => { const u = auth(req); leaveClan(u); save(); return { ok: true, user: priv(u) }; });
route('POST', '/clans/donate', (req, p, b) => {
  const u = auth(req); notBanned(u);
  const c = clanOf(u.clanTag);
  if (!c) throw bad('Kamu belum punya clan.');
  const n = Math.floor(Number(b.amount));
  if (!(n >= 1) || n > 1000000) throw bad('Jumlah donasi tidak valid.');
  if ((u.anicoin || 0) < n) throw bad('Anicoin kamu tidak cukup.');
  u.anicoin -= n; u.exp = (u.exp || 0) + Math.floor(n / 10);
  c.points = (c.points || 0) + n; c.donors = c.donors || {}; c.donors[u.id] = (c.donors[u.id] || 0) + n;
  c.level = clanLevel(c.points);
  save();
  return { ok: true, user: priv(u), clan: clanOut(c) };
});
route('POST', '/clans/edit', (req, p, b) => {
  const u = auth(req), c = clanOf(u.clanTag);
  if (!c || c.ownerUid !== u.id) throw deny('Hanya ketua clan.');
  if (b.desc !== undefined) c.desc = str(b.desc, 120);
  if (b.name !== undefined) { const n = str(b.name, 24); if (n.length < 3) throw bad('Nama clan minimal 3 karakter.'); c.name = n; }
  if (b.photo !== undefined) { if (typeof b.photo !== 'string' || b.photo.length > 60000) throw bad('Foto terlalu besar.'); c.photo = b.photo; }
  save();
  return { ok: true, clan: clanOut(c) };
});
route('POST', '/clans/kick', (req, p, b) => {
  const u = auth(req), t = userById(str(b.uid, 40));
  if (!t) throw nf();
  const c = clanOf(t.clanTag);
  if (!c) throw bad('Dia tidak punya clan.');
  if (!(c.ownerUid === u.id || rank(u.role) >= 2)) throw deny('Hanya ketua clan atau admin.');
  if (t.id === c.ownerUid) throw deny('Ketua tidak bisa dikeluarkan.');
  t.clanTag = ''; if (rank(u.role) >= 2 && c.ownerUid !== u.id) logA(u, 'kick ' + t.username + ' dari [' + c.tag + ']');
  save();
  return { ok: true };
});
route('DELETE', '/clans/:tag', (req, p) => {
  const u = auth(req), c = clanOf(p.tag);
  if (!c) throw nf();
  if (c.ownerUid !== u.id) { staff(req, 'admin'); logA(u, 'hapus clan [' + c.tag + ']'); }
  db.clans = db.clans.filter((x) => x !== c); delete db.clanChat[c.tag];
  db.users.forEach((x) => { if (x.clanTag === c.tag) x.clanTag = ''; });
  save();
  return { ok: true };
});
route('GET', '/clanchat', (req) => {
  const u = auth(req);
  if (!u.clanTag) throw bad('Kamu belum punya clan.');
  return { ok: true, tag: u.clanTag, messages: (db.clanChat[u.clanTag] || []).slice(-60) };
});
route('POST', '/clanchat', (req, p, b) => {
  const u = auth(req); notBanned(u);
  if (!u.clanTag) throw bad('Kamu belum punya clan.');
  const text = str(b.text, 300);
  if (!text) throw bad('Pesan kosong.');
  throttle('cchat:' + u.id, 3, 4000);
  const list = (db.clanChat[u.clanTag] = db.clanChat[u.clanTag] || []);
  list.push({ id: nid(), uid: u.id, name: u.username, clan: u.clanTag, text, time: now() });
  if (list.length > 300) list.splice(0, list.length - 300);
  save();
  return { ok: true };
});

// announcements, watch stats, reports, suggestions
route('GET', '/announcements', () => ({ ok: true, items: db.announcements.slice(-30).reverse() }));
route('POST', '/announcements', (req, p, b) => {
  const u = staff(req, 'admin'); logA(u, 'pengumuman: ' + str(b.title, 40));
  const title = str(b.title, 80), body = str(b.body, 500);
  if (!title || !body) throw bad('Isi judul dan isi pengumuman.');
  db.announcements.push({ id: nid(), title, body, by: u.id, time: now() }); save();
  return { ok: true };
});
route('DELETE', '/announcements/:id', (req, p) => { staff(req, 'admin'); db.announcements = db.announcements.filter((a) => String(a.id) !== p.id); save(); return { ok: true }; });

route('GET', '/stats/top', () => ({ ok: true, items: Object.values(db.stats).sort((a, b) => b.views - a.views).slice(0, 12) }));
route('POST', '/stats/view', (req, p, b) => {
  auth(req);
  const slug = str(b.slug, 150);
  if (!slug) throw bad('slug kosong');
  const s = (db.stats[slug] = db.stats[slug] || { slug, title: '', poster: '', views: 0 });
  s.title = str(b.title, 200) || s.title; s.poster = str(b.poster, 400) || s.poster; s.views++;
  // reward: once per episode per day
  const u = auth(req), ek = dayKey() + '|' + str(b.ep || slug, 150);
  u.seen = u.seen || [];
  let reward = null;
  if (!u.seen.includes(ek)) {
    u.seen.push(ek); if (u.seen.length > 300) u.seen.splice(0, u.seen.length - 300);
    u.anicoin = (u.anicoin || 0) + db.settings.watchCoins; u.exp = (u.exp || 0) + db.settings.watchExp;
    reward = { anicoin: db.settings.watchCoins, exp: db.settings.watchExp };
  }
  save();
  return { ok: true, reward };
});
route('POST', '/daily', (req) => {
  const u = auth(req);
  if (u.lastDaily === dayKey()) throw bad('Absen hari ini sudah diambil. Kembali lagi besok!');
  u.lastDaily = dayKey();
  u.anicoin = (u.anicoin || 0) + db.settings.dailyCoins; u.exp = (u.exp || 0) + 20;
  save();
  return { ok: true, reward: { anicoin: db.settings.dailyCoins, exp: 20 }, user: priv(u) };
});
route('POST', '/reports', (req, p, b) => {
  const u = auth(req); notBanned(u); throttle('rep:' + u.id, 5, 600000);
  const reason = str(b.reason, 300);
  if (!reason) throw bad('Isi alasannya.');
  db.reports.push({ id: nid(), uid: u.id, name: u.username, type: str(b.type, 20) || 'other', target: str(b.target, 300), reason, status: 'open', time: now() });
  save();
  return { ok: true };
});
route('POST', '/suggestions', (req, p, b) => {
  const u = auth(req); notBanned(u); throttle('sug:' + u.id, 5, 600000);
  const text = str(b.text, 500);
  if (!text) throw bad('Isi sarannya.');
  db.suggestions.push({ id: nid(), uid: u.id, name: u.username, text, status: 'open', time: now() });
  save();
  return { ok: true };
});

// ------------------------------------------------------------- admin routes
route('POST', '/admin/device', (req, p, b) => {
  const u = auth(req);
  if (!u.role) throw deny('Akun ini bukan staf Anibu.');
  const deviceId = str(b.deviceId, 80);
  if (!deviceId) throw bad('deviceId kosong');
  let d = db.devices.find((x) => x.uid === u.id && x.deviceId === deviceId);
  if (!d) {
    d = { id: nid(), uid: u.id, name: u.username, deviceId, model: str(b.model, 120), platform: str(b.platform, 20), approved: u.role === 'superadmin', time: now() };
    db.devices.push(d); save();
  }
  return { ok: true, approved: d.approved, role: u.role };
});
route('GET', '/admin/counts', (req) => { staff(req, 'moderator');
  const t = now(), day = 86400000, comments = Object.values(db.comments).reduce((n, l) => n + l.length, 0);
  return { ok: true, counts: { Pengguna: db.users.length, 'Online (5 menit)': db.users.filter((u) => t - (u.lastSeen || 0) < 300000).length,
    'Aktif 24 jam': db.users.filter((u) => t - (u.lastSeen || 0) < day).length, 'Baru 24 jam': db.users.filter((u) => t - u.createdAt < day).length,
    'Pesan chat': db.chat.length, Komentar: comments, Clan: db.clans.length, 'Total tontonan': Object.values(db.stats).reduce((n, x) => n + x.views, 0),
    Pengumuman: db.announcements.length, 'Laporan terbuka': db.reports.filter((r) => r.status === 'open').length,
    'Saran terbuka': db.suggestions.filter((r) => r.status === 'open').length, 'Diblokir': db.users.filter((u) => u.banned).length } }; });
route('GET', '/admin/recent', (req) => { staff(req, 'moderator'); return { ok: true, users: db.users.slice(-15).reverse().map(priv) }; });
route('GET', '/admin/audit', (req) => { staff(req, 'admin'); return { ok: true, items: db.audit.slice(-100).reverse() }; });
route('GET', '/admin/settings', (req) => { staff(req, 'moderator'); return { ok: true, settings: db.settings }; });
route('PUT', '/admin/settings', (req, p, b) => {
  const me = staff(req, 'superadmin');
  for (const k of ['registerOpen', 'chatOpen', 'commentsOpen']) if (b[k] !== undefined) db.settings[k] = !!b[k];
  for (const k of ['watchCoins', 'watchExp', 'dailyCoins']) if (b[k] !== undefined) { const n = Math.floor(Number(b[k])); if (n >= 0 && n <= 100000) db.settings[k] = n; }
  logA(me, 'ubah pengaturan ' + Object.keys(b).join(','));
  save();
  return { ok: true, settings: db.settings };
});
route('POST', '/admin/gift', (req, p, b) => {
  const me = staff(req, 'admin');
  const coins = Math.floor(Number(b.anicoin) || 0), exp = Math.floor(Number(b.exp) || 0);
  if (coins < 0 || exp < 0 || coins > 1e7 || exp > 1e7 || (!coins && !exp)) throw bad('Isi jumlah Anicoin dan/atau EXP (angka positif).');
  let targets;
  if (String(b.target).toLowerCase() === 'all') { if (me.role !== 'superadmin') throw deny('Hadiah ke semua hanya Super Admin.'); targets = db.users; }
  else { const t = db.users.find((u) => String(u.numId) === String(b.target).trim()); if (!t) throw nf('ID pengguna tidak ada.'); targets = [t]; }
  targets.forEach((u) => { u.anicoin = (u.anicoin || 0) + coins; u.exp = (u.exp || 0) + exp; });
  logA(me, 'hadiah ' + coins + ' koin + ' + exp + ' exp ke ' + (targets.length > 1 ? 'SEMUA (' + targets.length + ')' : '#' + targets[0].numId));
  save();
  return { ok: true, count: targets.length };
});
route('POST', '/admin/chat/clear', (req) => { const me = staff(req, 'admin'); db.chat = []; logA(me, 'bersihkan Global Chat'); save(); return { ok: true }; });
route('GET', '/admin/users', (req, p, b, q) => {
  staff(req, 'moderator');
  const s = String(q.get('q') || '').trim().toLowerCase();
  if (!s) throw bad('Isi ID, username atau email.');
  const list = db.users.filter((u) => String(u.numId) === s || u.email === s || u.username.toLowerCase().includes(s)).slice(0, 10);
  return { ok: true, users: list.map(priv) };
});
route('PUT', '/admin/users/:id', (req, p, b) => {
  const me = staff(req, 'moderator'), u = userById(p.id);
  if (!u) throw nf();
  logA(me, 'ubah #' + u.numId + ' (' + u.username + '): ' + Object.keys(b).filter((k) => k !== 'password').join(','));
  if (b.muteMinutes !== undefined) {
    if (rank(u.role) >= rank(me.role) && u.id !== me.id) throw deny();
    const m = Math.floor(Number(b.muteMinutes)) || 0;
    u.mutedUntil = m > 0 ? now() + Math.min(m, 43200) * 60000 : 0;
  }
  if (b.banned !== undefined) { if (rank(u.role) >= rank(me.role) && u.id !== me.id) throw deny(); u.banned = !!b.banned; }
  const needAdmin = ['verified', 'clanTag', 'exp', 'anicoin', 'points', 'ownedBorders', 'border'].some((k) => b[k] !== undefined);
  if (needAdmin) {
    if (rank(me.role) < 2) throw deny('Hanya admin.');
    if (b.verified !== undefined) u.verified = !!b.verified;
    if (b.clanTag !== undefined) u.clanTag = str(b.clanTag, 6).toUpperCase();
    for (const k of ['exp', 'anicoin', 'points']) if (b[k] !== undefined) { const n = Math.floor(Number(b[k])); if (n >= 0 && n < 1e12) u[k] = n; }
    if (Array.isArray(b.ownedBorders)) u.ownedBorders = b.ownedBorders.map((x) => str(x, 80)).filter(Boolean).slice(0, 100);
    if (b.border !== undefined) u.border = str(b.border, 80);
  }
  if (b.role !== undefined) {
    if (me.role !== 'superadmin') throw deny('Hanya Super Admin.');
    if (b.role && !ROLES.includes(b.role)) throw bad('Peran tidak dikenal.');
    if (u.numId === 1 && b.role !== 'superadmin') throw deny('Super Admin utama tidak bisa diturunkan.');
    u.role = b.role;
  }
  if (b.password !== undefined) {
    if (me.role !== 'superadmin') throw deny('Hanya Super Admin.');
    if (String(b.password).length < 6) throw bad('Kata sandi minimal 6 karakter.');
    u.pass = hashPass(String(b.password));
    for (const t of Object.keys(db.sessions)) if (db.sessions[t].uid === u.id) delete db.sessions[t];
  }
  save();
  return { ok: true, user: priv(u) };
});
route('GET', '/admin/staff', (req) => { staff(req, 'superadmin'); return { ok: true, users: db.users.filter((u) => u.role).map(priv) }; });
route('GET', '/admin/devices', (req) => { staff(req, 'superadmin'); return { ok: true, devices: db.devices.slice(-100).reverse() }; });
route('PUT', '/admin/devices/:id', (req, p, b) => { logA(staff(req, 'superadmin'), (b.approved ? 'setujui' : 'cabut') + ' perangkat #' + p.id); const d = db.devices.find((x) => String(x.id) === p.id); if (!d) throw nf(); d.approved = !!b.approved; save(); return { ok: true }; });
route('DELETE', '/admin/devices/:id', (req, p) => { staff(req, 'superadmin'); db.devices = db.devices.filter((x) => String(x.id) !== p.id); save(); return { ok: true }; });
for (const [coll, min] of [['reports', 'moderator'], ['suggestions', 'admin']]) {
  route('GET', '/admin/' + coll, (req) => { staff(req, min); return { ok: true, items: db[coll].slice(-100).reverse() }; });
  route('PUT', '/admin/' + coll + '/:id', (req, p, b) => { staff(req, min); const x = db[coll].find((r) => String(r.id) === p.id); if (!x) throw nf(); x.status = b.status === 'done' ? 'done' : 'open'; save(); return { ok: true }; });
  route('DELETE', '/admin/' + coll + '/:id', (req, p) => { staff(req, min); db[coll] = db[coll].filter((r) => String(r.id) !== p.id); save(); return { ok: true }; });
}
route('PUT', '/admin/clans', (req, p, b) => {
  logA(staff(req, 'admin'), 'ubah clan ' + str(b.tag, 6));
  const tag = str(b.tag, 6).toUpperCase(), name = str(b.name, 24);
  if (!/^[A-Z0-9]{2,6}$/.test(tag) || !name) throw bad('Isi tag (2–6 huruf/angka) dan nama.');
  let c = db.clans.find((x) => x.tag === tag);
  if (!c) { c = { tag, name, desc: '', photo: '', level: 1, points: 0, ownerUid: '', ownerName: '', createdAt: now() }; db.clans.push(c); }
  c.name = name;
  if (b.points !== undefined) c.points = Math.max(0, Math.floor(Number(b.points)) || 0);
  c.level = clanLevel(c.points);
  save();
  return { ok: true };
});

// ------------------------------------------------------------------- server
const adminPage = () => fs.readFileSync(path.join(__dirname, 'public', 'admin.html'));
const server = http.createServer((req, res) => {
  req.ip = (req.headers['x-forwarded-for'] || req.socket.remoteAddress || '').toString().split(',')[0].trim();
  const cors = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'Authorization, Content-Type, X-Device',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS' };
  const send = (code, obj) => { const b = JSON.stringify(obj); res.writeHead(code, Object.assign({ 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' }, cors)); res.end(b); };
  if (req.method === 'OPTIONS') { res.writeHead(204, cors); return res.end(); }
  const url = new URL(req.url, 'http://x');
  if (req.method === 'GET' && (url.pathname === '/' || url.pathname === '/admin')) {
    try { res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' }); return res.end(adminPage()); } catch (e) { return send(404, { error: 'admin.html tidak ada' }); }
  }
  const chunks = []; let size = 0;
  req.on('data', (c) => { size += c.length; if (size > 300000) { req.destroy(); } else chunks.push(c); });
  req.on('end', () => {
    try {
      let body = {};
      if (chunks.length) { try { body = JSON.parse(Buffer.concat(chunks).toString('utf8')); } catch (e) { throw bad('JSON tidak valid.'); } }
      for (const r of routes) {
        if (r.method !== req.method) continue;
        const m = r.re.exec(url.pathname);
        if (!m) continue;
        const params = {}; r.names.forEach((n, i) => (params[n] = decodeURIComponent(m[i + 1])));
        return send(200, r.fn(req, params, body && typeof body === 'object' ? body : {}, url.searchParams));
      }
      throw nf('Rute tidak ada.');
    } catch (e) {
      if (e instanceof HttpError) return send(e.code, { error: e.message });
      console.error(e); send(500, { error: 'Kesalahan server.' });
    }
  });
});
server.listen(PORT, '0.0.0.0', () => console.log('Anibu server on port ' + PORT + ', data: ' + DB_FILE));
