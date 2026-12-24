// controllers/paymentController.js
// Logika pembayaran pesanan (endpoint 20-22). Input divalidasi di routes/orders.js & routes/payments.js.
const fs = require('fs');
const path = require('path');
const pool = require('../config/db');
const { sendSuccess, sendError } = require('../utils/response');

const UPLOAD_DIR = path.join(__dirname, '..', '..', 'uploads');
const PAYMENT_METHODS = ['transfer', 'cash'];
const VERIFY_STATUSES = ['diterima', 'ditolak'];

function removeUploadedFile(filename) {
  if (!filename) return;
  const filePath = path.join(UPLOAD_DIR, filename);
  fs.promises.unlink(filePath).catch(() => {});
}

async function findPaymentById(id) {
  const [rows] = await pool.query(
    `SELECT p.id, p.order_id, p.amount, p.method, p.proof_image_url,
            p.status, p.verified_by, v.name AS verified_by_name, p.paid_at
     FROM payments p
     LEFT JOIN users v ON v.id = p.verified_by
     WHERE p.id = ?`,
    [id]
  );
  return rows[0] || null;
}

// GET /api/orders/:id/payments  (login: pemilik pesanan / admin)
async function listByOrder(req, res) {
  const orderId = Number(req.params.id);
  const [orders] = await pool.query('SELECT id, user_id FROM orders WHERE id = ?', [orderId]);
  if (orders.length === 0) return sendError(res, 'Pesanan tidak ditemukan', 404);

  if (req.user.role !== 'admin' && orders[0].user_id !== req.user.id) {
    return sendError(res, 'Anda tidak memiliki akses ke pembayaran pesanan ini', 403);
  }

  const [rows] = await pool.query(
    `SELECT p.id, p.order_id, p.amount, p.method, p.proof_image_url,
            p.status, p.verified_by, v.name AS verified_by_name, p.paid_at
     FROM payments p
     LEFT JOIN users v ON v.id = p.verified_by
     WHERE p.order_id = ?
     ORDER BY p.paid_at DESC, p.id DESC`,
    [orderId]
  );

  return sendSuccess(res, 'Riwayat pembayaran berhasil diambil', rows);
}

// POST /api/orders/:id/payments  (login, multipart/form-data: method, image)
// - Pelanggan: upload bukti transfer (status awal: menunggu)
// - Admin: catat pembayaran cash (langsung diterima) atau transfer
async function create(req, res) {
  try {
    const orderId = Number(req.params.id);
    const method = req.body.method;

    const [orders] = await pool.query(
      'SELECT id, user_id, total_price, status FROM orders WHERE id = ?',
      [orderId]
    );
    if (orders.length === 0) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Pesanan tidak ditemukan', 404);
    }

    const order = orders[0];
    const isAdmin = req.user.role === 'admin';

    if (!isAdmin && order.user_id !== req.user.id) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Anda tidak memiliki akses ke pesanan ini', 403);
    }

    if (order.status === 'dibatalkan') {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Pesanan sudah dibatalkan, tidak bisa melakukan pembayaran', 400);
    }

    if (method === 'cash' && !isAdmin) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Pembayaran cash hanya bisa dicatat oleh admin', 403);
    }

    if (method === 'transfer' && !req.file) {
      return sendError(res, 'Foto bukti transfer wajib diunggah', 400);
    }

    // Pastikan tidak ada pembayaran yang sudah diterima (langsung lunas)
    const [existing] = await pool.query(
      "SELECT id, status FROM payments WHERE order_id = ? AND status IN ('diterima', 'menunggu')",
      [orderId]
    );
    if (existing.some((p) => p.status === 'diterima')) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Pesanan ini sudah lunas (pembayaran sudah diterima)', 409);
    }
    if (method === 'transfer' && existing.some((p) => p.status === 'menunggu')) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Masih ada bukti transfer yang menunggu verifikasi admin', 409);
    }

    // Pembayaran cash yang dicatat admin langsung berstatus 'diterima'
    const isCashByAdmin = method === 'cash' && isAdmin;
    const status = isCashByAdmin ? 'diterima' : 'menunggu';
    const verifiedBy = isCashByAdmin ? req.user.id : null;
    const proofUrl = method === 'transfer' && req.file ? `/uploads/${req.file.filename}` : null;

    // Jika bukan transfer (cash), buang file yang tidak sengaja terkirim
    if (method === 'cash' && req.file) {
      removeUploadedFile(req.file.filename);
    }

    const [result] = await pool.query(
      `INSERT INTO payments (order_id, amount, method, proof_image_url, status, verified_by)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [orderId, order.total_price, method, proofUrl, status, verifiedBy]
    );

    const created = await findPaymentById(result.insertId);
    const message = isCashByAdmin
      ? 'Pembayaran cash berhasil dicatat'
      : 'Bukti transfer berhasil diunggah, menunggu verifikasi admin';
    return sendSuccess(res, message, created, 201);
  } catch (err) {
    if (req.file) removeUploadedFile(req.file.filename);
    throw err;
  }
}

// PUT /api/payments/:id/verify  (admin)
async function verify(req, res) {
  const id = Number(req.params.id);
  const nextStatus = req.body.status;

  const existing = await findPaymentById(id);
  if (!existing) return sendError(res, 'Data pembayaran tidak ditemukan', 404);

  if (existing.status !== 'menunggu') {
    return sendError(
      res,
      `Pembayaran ini sudah diverifikasi sebelumnya (${existing.status})`,
      400
    );
  }

  await pool.query(
    'UPDATE payments SET status = ?, verified_by = ? WHERE id = ?',
    [nextStatus, req.user.id, id]
  );

  const updated = await findPaymentById(id);
  const message =
    nextStatus === 'diterima' ? 'Pembayaran berhasil diterima' : 'Pembayaran ditolak';
  return sendSuccess(res, message, updated);
}

module.exports = {
  PAYMENT_METHODS,
  VERIFY_STATUSES,
  listByOrder,
  create,
  verify,
};
