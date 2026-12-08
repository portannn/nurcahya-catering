// middleware/errorHandler.js
// Penangkap semua error supaya respons error tetap berformat
// { success: false, message, data } -- bukan halaman HTML bawaan Express.
// Dipasang PALING AKHIR di app.js.
const multer = require('multer');
const { sendError } = require('../utils/response');

// Dipanggil kalau tidak ada route yang cocok -> 404
function notFound(req, res) {
  return sendError(res, `Endpoint ${req.method} ${req.originalUrl} tidak ditemukan`, 404);
}

// Dipanggil otomatis kalau ada error di route/middleware/controller
// (di Express 5, error dari fungsi async juga otomatis sampai ke sini).
// 4 parameter (err, req, res, next) adalah tanda bagi Express bahwa ini error handler.
// eslint-disable-next-line no-unused-vars
function errorHandler(err, req, res, next) {
  // Error dari multer (mis. file lebih dari 2 MB)
  if (err instanceof multer.MulterError) {
    const message =
      err.code === 'LIMIT_FILE_SIZE' ? 'Ukuran file maksimal 2 MB' : `Upload gagal: ${err.message}`;
    return sendError(res, message, 400);
  }

  // Body JSON yang dikirim formatnya rusak
  if (err.type === 'entity.parse.failed') {
    return sendError(res, 'Format JSON tidak valid', 400);
  }

  // Error yang sengaja kita beri status (mis. filter file di upload.js)
  if (err.status && err.status < 500) {
    return sendError(res, err.message, err.status);
  }

  // Sisanya dianggap error server. Detail hanya dicetak di terminal, tidak dikirim ke klien.
  console.error('[ERROR]', err);
  return sendError(res, 'Terjadi kesalahan pada server', 500);
}

module.exports = { notFound, errorHandler };
