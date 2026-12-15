// routes/categories.js
// Route kategori menu (endpoint 5-8), dipasang di app.js pada prefix /api/categories.
// Semua harus login; tambah/ubah/hapus khusus admin.
const express = require('express');
const { body, param } = require('express-validator');
const categoryController = require('../controllers/categoryController');
const { verifyToken, requireRole } = require('../middleware/auth');
const validate = require('../middleware/validate');

const router = express.Router();

const idRule = param('id').isInt({ min: 1 }).withMessage('ID kategori tidak valid');
const nameRule = body('name')
  .isString().withMessage('Nama kategori wajib diisi')
  .bail()
  .trim()
  .notEmpty().withMessage('Nama kategori wajib diisi')
  .isLength({ max: 100 }).withMessage('Nama kategori maksimal 100 karakter');

const adminOnly = [verifyToken, requireRole('admin')];

router.get('/', verifyToken, categoryController.list);                                  // 5. Daftar
router.post('/', adminOnly, nameRule, validate, categoryController.create);             // 6. Tambah
router.put('/:id', adminOnly, idRule, nameRule, validate, categoryController.update);   // 7. Ubah
router.delete('/:id', adminOnly, idRule, validate, categoryController.remove);          // 8. Hapus

module.exports = router;
