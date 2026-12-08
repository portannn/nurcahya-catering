// utils/response.js
// Helper supaya SEMUA respons API punya bentuk yang sama:
//   { "success": true/false, "message": "...", "data": ... }
// Android cukup membuat satu class model untuk membaca respons ini.

// Respons sukses. Default status 200 (pakai 201 untuk data yang baru dibuat).
function sendSuccess(res, message, data = null, status = 200) {
  return res.status(status).json({ success: true, message, data });
}

// Respons gagal. status: 400 input salah, 401 belum login, 403 dilarang,
// 404 tidak ditemukan, 500 error server. "data" opsional (mis. daftar error validasi).
function sendError(res, message, status = 400, data = null) {
  return res.status(status).json({ success: false, message, data });
}

module.exports = { sendSuccess, sendError };
