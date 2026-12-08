// routes/orders.js
// Route pesanan, dipasang di app.js pada prefix /api/orders.
// Termasuk route pembayaran milik pesanan (/api/orders/:id/payments).
// BELUM DIIMPLEMENTASI -- tugas anggota kelompok (buat controllers/orderController.js).
const express = require('express');
// const { verifyToken, requireRole } = require('../middleware/auth');
// const upload = require('../middleware/upload');   // untuk upload bukti transfer
// const validate = require('../middleware/validate');

const router = express.Router();

// TODO endpoint 14: GET    /api/orders?search=&status=&date=  (Login) Pelanggan: pesanan sendiri. Admin: semua
// TODO endpoint 15: GET    /api/orders/:id                    (Login) Detail pesanan
// TODO endpoint 16: POST   /api/orders                        (Pelanggan) Buat pesanan
//   catatan: validasi min. porsi & batas waktu (nasi kotak 30 porsi/H-3, prasmanan 100 porsi/H-14), lihat bagian 11 dokumen
// TODO endpoint 17: PUT    /api/orders/:id                    (Pelanggan) Ubah pesanan (selama belum dikonfirmasi)
// TODO endpoint 18: DELETE /api/orders/:id                    (Pelanggan/Admin) Batalkan pesanan
// TODO endpoint 19: PATCH  /api/orders/:id/status             (Admin) Ubah status pesanan
// TODO endpoint 20: POST   /api/orders/:id/payments           (Login) Upload bukti transfer / catat cash
// TODO endpoint 21: GET    /api/orders/:id/payments           (Login) Riwayat pembayaran pesanan

module.exports = router;
