// routes/orders.js
// Route pesanan, dipasang di app.js pada prefix /api/orders.
// Termasuk route pembayaran milik pesanan (/api/orders/:id/payments).
const express = require('express');
const { body, param, query } = require('express-validator');
const orderController = require('../controllers/orderController');
const paymentController = require('../controllers/paymentController');
const { verifyToken, requireRole } = require('../middleware/auth');
const upload = require('../middleware/upload');
const validate = require('../middleware/validate');

const router = express.Router();

const idRule = param('id').isInt({ min: 1 }).withMessage('ID pesanan tidak valid');
const isScalar = (val) => typeof val === 'string' || typeof val === 'number';
const DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;
const TIME_REGEX = /^([01]\d|2[0-3]):[0-5]\d(:[0-5]\d)?$/;

function isValidCalendarDate(value) {
  if (!DATE_REGEX.test(value)) return false;
  const [y, m, d] = value.split('-').map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d));
  return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d;
}

const listRules = [
  query('search').optional().isString().withMessage('Parameter search tidak valid'),
  query('status')
    .optional({ values: 'falsy' })
    .isIn(orderController.ORDER_STATUSES)
    .withMessage('Status filter tidak valid'),
  query('date')
    .optional({ values: 'falsy' })
    .custom(isValidCalendarDate)
    .withMessage('Format tanggal filter harus YYYY-MM-DD'),
];

const orderRules = [
  body('service_type')
    .isIn(orderController.SERVICE_TYPES)
    .withMessage('Jenis layanan harus nasi_kotak, prasmanan_gedung, atau prasmanan_rumah'),
  body('event_name')
    .optional({ values: 'null' })
    .isString().withMessage('Nama acara tidak valid')
    .bail()
    .trim()
    .isLength({ max: 150 }).withMessage('Nama acara maksimal 150 karakter'),
  body('event_date')
    .notEmpty().withMessage('Tanggal acara wajib diisi')
    .bail()
    .isString().withMessage('Tanggal acara tidak valid')
    .bail()
    .custom(isValidCalendarDate).withMessage('Format tanggal acara harus YYYY-MM-DD'),
  body('event_time')
    .notEmpty().withMessage('Jam acara wajib diisi')
    .bail()
    .isString().withMessage('Jam acara tidak valid')
    .bail()
    .matches(TIME_REGEX).withMessage('Format jam acara harus HH:MM atau HH:MM:SS'),
  body('address')
    .isString().withMessage('Alamat acara wajib diisi')
    .bail()
    .trim()
    .notEmpty().withMessage('Alamat acara wajib diisi')
    .isLength({ max: 2000 }).withMessage('Alamat terlalu panjang'),
  body('notes')
    .optional({ values: 'null' })
    .isString().withMessage('Catatan tidak valid')
    .bail()
    .trim()
    .isLength({ max: 2000 }).withMessage('Catatan terlalu panjang'),
  body('tes_food')
    .optional({ values: 'null' })
    .custom((val) => val === '' || ['0', '1', 0, 1, true, false, 'true', 'false'].includes(val))
    .withMessage('tes_food harus 0 atau 1'),
  body('payment_method')
    .optional({ values: 'falsy' })
    .isIn(orderController.PAYMENT_METHODS)
    .withMessage('Metode pembayaran harus transfer atau cash'),
  body('items')
    .isArray({ min: 1 }).withMessage('Pilih minimal 1 menu untuk dipesan'),
  body('items.*.menu_id')
    .notEmpty().withMessage('ID menu wajib diisi')
    .bail()
    .custom(isScalar).withMessage('menu_id tidak valid')
    .bail()
    .isInt({ min: 1 }).withMessage('menu_id tidak valid')
    .toInt(),
  body('items.*.qty')
    .notEmpty().withMessage('Jumlah porsi wajib diisi')
    .bail()
    .custom(isScalar).withMessage('Jumlah porsi harus berupa angka (>= 1)')
    .bail()
    .isInt({ min: 1 }).withMessage('Jumlah porsi minimal 1')
    .toInt(),
];

const statusRules = [
  body('status')
    .isIn(orderController.ORDER_STATUSES)
    .withMessage('Status pesanan tidak valid'),
];

const paymentCreateRules = [
  body('method')
    .isIn(paymentController.PAYMENT_METHODS)
    .withMessage('Metode pembayaran harus transfer atau cash'),
];

router.get('/', verifyToken, listRules, validate, orderController.list); // 14. Daftar pesanan
router.get('/:id', verifyToken, idRule, validate, orderController.detail); // 15. Detail pesanan
router.post('/', verifyToken, requireRole('pelanggan'), orderRules, validate, orderController.create); // 16. Buat pesanan
router.put('/:id', verifyToken, requireRole('pelanggan'), idRule, orderRules, validate, orderController.update); // 17. Ubah pesanan
router.delete('/:id', verifyToken, idRule, validate, orderController.cancel); // 18. Batalkan pesanan
router.patch('/:id/status', verifyToken, requireRole('admin'), idRule, statusRules, validate, orderController.updateStatus); // 19. Ubah status pesanan

router.post(
  '/:id/payments',
  verifyToken,
  upload.single('image'),
  idRule,
  paymentCreateRules,
  validate,
  paymentController.create
); // 20. Upload bukti transfer / catat cash
router.get('/:id/payments', verifyToken, idRule, validate, paymentController.listByOrder); // 21. Riwayat pembayaran pesanan

module.exports = router;
