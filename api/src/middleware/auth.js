// middleware/auth.js
// Dua middleware penjaga route:
//   verifyToken       -> memastikan request membawa token JWT yang sah (sudah login)
//   requireRole(...)  -> memastikan role user sesuai (mis. hanya 'admin')
//
// Contoh pemakaian di file route:
//   router.get('/', verifyToken, controller.list);                              // semua user login
//   router.post('/', verifyToken, requireRole('admin'), controller.create);     // khusus admin
const jwt = require('jsonwebtoken');
const { sendError } = require('../utils/response');

// Membaca header "Authorization: Bearer <token>", memverifikasinya,
// lalu menyimpan isi token di req.user = { id, role } untuk dipakai controller.
function verifyToken(req, res, next) {
  const header = req.headers.authorization || '';
  const [scheme, token] = header.split(' ');

  if (scheme !== 'Bearer' || !token) {
    return sendError(res, 'Token tidak ditemukan. Silakan login terlebih dahulu', 401);
  }

  try {
    const payload = jwt.verify(token, process.env.JWT_SECRET);
    req.user = { id: payload.id, role: payload.role };
    next();
  } catch (err) {
    const message =
      err.name === 'TokenExpiredError'
        ? 'Sesi sudah berakhir. Silakan login kembali'
        : 'Token tidak valid';
    return sendError(res, message, 401);
  }
}

// Pabrik middleware: requireRole('admin') atau requireRole('admin', 'pelanggan').
// HARUS dipasang SETELAH verifyToken karena membaca req.user.
function requireRole(...roles) {
  return (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return sendError(res, 'Anda tidak memiliki akses ke fitur ini', 403);
    }
    next();
  };
}

module.exports = { verifyToken, requireRole };
