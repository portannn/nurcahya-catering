// middleware/validate.js
// Dipasang setelah aturan express-validator di route. Kalau ada input yang tidak
// memenuhi aturan, request dihentikan di sini dengan respons 400 berisi daftar errornya.
// Kalau semua valid, request diteruskan ke controller.
const { validationResult } = require('express-validator');
const { sendError } = require('../utils/response');

function validate(req, res, next) {
  const result = validationResult(req);
  if (result.isEmpty()) return next();

  // Ubah jadi [{ field: 'email', message: '...' }, ...] supaya mudah dibaca Android
  const errors = result.array().map((e) => ({ field: e.path, message: e.msg }));
  return sendError(res, errors[0].message, 400, errors);
}

module.exports = validate;
