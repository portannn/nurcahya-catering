// routes/payments.js
// Route pembayaran, dipasang di app.js pada prefix /api/payments.
// (Endpoint 20 & 21 berada di routes/orders.js karena URL-nya /api/orders/:id/payments.)
const express = require('express');
const { body, param } = require('express-validator');
const paymentController = require('../controllers/paymentController');
const { verifyToken, requireRole } = require('../middleware/auth');
const validate = require('../middleware/validate');

const router = express.Router();

const idRule = param('id').isInt({ min: 1 }).withMessage('ID pembayaran tidak valid');
const verifyRules = [
  body('status')
    .isIn(paymentController.VERIFY_STATUSES)
    .withMessage('Status verifikasi harus diterima atau ditolak'),
];

router.put(
  '/:id/verify',
  verifyToken,
  requireRole('admin'),
  idRule,
  verifyRules,
  validate,
  paymentController.verify
); // 22. Terima/tolak pembayaran

module.exports = router;
