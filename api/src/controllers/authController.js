// controllers/authController.js
// Logika endpoint autentikasi (endpoint 1-4): register, login, me, logout.
// Controller = tempat query SQL dijalankan dan respons dibentuk.
// Input sudah divalidasi oleh express-validator di routes/auth.js sebelum sampai sini.
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const pool = require('../config/db');
const { sendSuccess, sendError } = require('../utils/response');

// Kolom user yang boleh dikirim ke klien (password_hash TIDAK pernah dikirim)
const USER_FIELDS = 'id, name, email, phone, role, created_at';

// POST /api/auth/register  (publik)
// Daftar akun baru. Role selalu 'pelanggan' -- admin tidak bisa dibuat lewat endpoint ini.
async function register(req, res) {
  const { name, email, phone, password } = req.body;

  // Cek email sudah terpakai atau belum (kolom email bersifat UNIQUE)
  const [existing] = await pool.query('SELECT id FROM users WHERE email = ?', [email]);
  if (existing.length > 0) {
    return sendError(res, 'Email sudah terdaftar', 409);
  }

  // Password di-hash dulu (10 = tingkat kerumitan), password asli tidak disimpan
  const passwordHash = await bcrypt.hash(password, 10);

  // Tanda tanya (?) diisi dari array -> mencegah SQL injection
  const [result] = await pool.query(
    'INSERT INTO users (name, email, phone, password_hash, role) VALUES (?, ?, ?, ?, ?)',
    [name, email, phone || null, passwordHash, 'pelanggan']
  );

  const [rows] = await pool.query(`SELECT ${USER_FIELDS} FROM users WHERE id = ?`, [result.insertId]);
  return sendSuccess(res, 'Registrasi berhasil', rows[0], 201);
}

// POST /api/auth/login  (publik)
// Cek email + password. Kalau cocok, kirim token JWT dan data user (termasuk role).
async function login(req, res) {
  const { email, password } = req.body;

  const [rows] = await pool.query('SELECT * FROM users WHERE email = ?', [email]);
  const user = rows[0];

  // Pesan sengaja disamakan untuk email salah / password salah (tidak membocorkan email mana yang terdaftar)
  const passwordOk = user && (await bcrypt.compare(password, user.password_hash));
  if (!passwordOk) {
    return sendError(res, 'Email atau password salah', 401);
  }

  // Isi token: id dan role user. Ditandatangani JWT_SECRET, kedaluwarsa sesuai JWT_EXPIRES_IN
  const token = jwt.sign({ id: user.id, role: user.role }, process.env.JWT_SECRET, {
    expiresIn: process.env.JWT_EXPIRES_IN || '7d',
  });

  return sendSuccess(res, 'Login berhasil', {
    token,
    user: { id: user.id, name: user.name, email: user.email, phone: user.phone, role: user.role },
  });
}

// GET /api/auth/me  (harus login)
// Mengembalikan data user pemilik token. req.user diisi oleh middleware verifyToken.
async function me(req, res) {
  const [rows] = await pool.query(`SELECT ${USER_FIELDS} FROM users WHERE id = ?`, [req.user.id]);
  if (rows.length === 0) {
    // Token masih sah tapi akunnya sudah dihapus dari database
    return sendError(res, 'Akun tidak ditemukan. Silakan login kembali', 401);
  }
  return sendSuccess(res, 'Data user berhasil diambil', rows[0]);
}

// PUT /api/auth/me  (harus login)
// Mengubah profil sendiri (nama, email, nomor telepon) dan opsional mengganti password.
async function updateMe(req, res) {
  const userId = req.user.id;
  const { name, email, phone, current_password, new_password } = req.body;

  const [users] = await pool.query('SELECT * FROM users WHERE id = ?', [userId]);
  const user = users[0];
  if (!user) {
    return sendError(res, 'Akun tidak ditemukan. Silakan login kembali', 401);
  }

  // Lindungi email akun admin bawaan supaya kredensial login admin tidak berubah tanpa sengaja
  if (user.role === 'admin' && email !== user.email.toLowerCase()) {
    return sendError(res, 'Email akun admin tidak dapat diubah', 403);
  }

  // Cek apakah email sudah dipakai oleh akun lain
  const [taken] = await pool.query('SELECT id FROM users WHERE email = ? AND id <> ?', [email, userId]);
  if (taken.length > 0) {
    return sendError(res, 'Email sudah terdaftar', 409);
  }

  let passwordHash = user.password_hash;
  if (new_password) {
    // Balas 400 (bukan 401) agar AuthInterceptor di Android tidak menganggap sesi JWT berakhir
    const passwordOk = await bcrypt.compare(current_password, user.password_hash);
    if (!passwordOk) {
      return sendError(res, 'Password saat ini salah', 400);
    }
    passwordHash = await bcrypt.hash(new_password, 10);
  }

  await pool.query(
    'UPDATE users SET name = ?, email = ?, phone = ?, password_hash = ? WHERE id = ?',
    [name, email, phone || null, passwordHash, userId]
  );

  const [rows] = await pool.query(`SELECT ${USER_FIELDS} FROM users WHERE id = ?`, [userId]);
  return sendSuccess(res, 'Profil berhasil diperbarui', rows[0]);
}

// POST /api/auth/logout  (harus login)
// JWT bersifat stateless: server tidak menyimpan sesi, jadi "logout" yang sebenarnya
// dilakukan di Android dengan menghapus token yang tersimpan. Endpoint ini hanya
// memastikan token masih sah lalu memberi konfirmasi.
async function logout(req, res) {
  return sendSuccess(res, 'Logout berhasil. Hapus token di aplikasi', null);
}

module.exports = { register, login, me, updateMe, logout };
