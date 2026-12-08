// routes/payments.js
// Route pembayaran, dipasang di app.js pada prefix /api/payments.
// (Endpoint 20 & 21 berada di routes/orders.js karena URL-nya /api/orders/:id/payments.)
// BELUM DIIMPLEMENTASI -- tugas anggota kelompok (buat controllers/paymentController.js).
const express = require('express');
// const { verifyToken, requireRole } = require('../middleware/auth');

const router = express.Router();

// TODO endpoint 22: PUT /api/payments/:id/verify  (Admin) Terima/tolak pembayaran

module.exports = router;
