// middleware/validate.js
// Dipasang setelah aturan express-validator di route. Kalau ada input yang tidak
// memenuhi aturan, request dihentikan di sini dengan respons 400 berisi daftar errornya.
// Kalau semua valid, request diteruskan ke controller.
const fs = require('fs');
const { validationResult } = require('express-validator');
const { sendError } = require('../utils/response');

function validate(req, res, next) {
  const result = validationResult(req);
  if (result.isEmpty()) return next();

  // Jika request multipart sudah telanjur menyimpan file lewat multer, hapus agar tidak menumpuk
  if (req.file && req.file.path) {
    fs.promises.unlink(req.file.path).catch(() => {});
  }

  // Ubah jadi [{ field: 'email', message: '...' }, ...] supaya mudah dibaca Android
  const errors = result.array().map((e) => ({ field: e.path, message: e.msg }));
  return sendError(res, errors[0].message, 400, errors);
}

module.exports = validate;
