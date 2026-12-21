// routes/menus.js
// Route menu makanan, dipasang di app.js pada prefix /api/menus.
const express = require('express');
const { body, param } = require('express-validator');
const menuController = require('../controllers/menuController');
const { verifyToken, requireRole } = require('../middleware/auth');
const upload = require('../middleware/upload');
const validate = require('../middleware/validate');

const router = express.Router();

const adminOnly = [verifyToken, requireRole('admin')];
const idRule = param('id').isInt({ min: 1 }).withMessage('ID menu tidak valid');

const menuRules = [
  body('name')
    .isString().withMessage('Nama menu wajib diisi')
    .bail()
    .trim()
    .notEmpty().withMessage('Nama menu wajib diisi')
    .isLength({ max: 150 }).withMessage('Nama menu maksimal 150 karakter'),
  body('category_id')
    .notEmpty().withMessage('Kategori wajib dipilih')
    .bail()
    .isInt({ min: 1 }).withMessage('category_id tidak valid')
    .toInt(),
  body('price_per_portion')
    .notEmpty().withMessage('Harga per porsi wajib diisi')
    .bail()
    .isInt({ min: 0 }).withMessage('Harga per porsi harus berupa angka (>= 0)')
    .toInt(),
  body('description')
    .optional({ values: 'falsy' })
    .isString().withMessage('Deskripsi tidak valid')
    .trim()
    .isLength({ max: 5000 }).withMessage('Deskripsi terlalu panjang'),
  body('is_available')
    .optional({ values: 'falsy' })
    .isIn(['0', '1', 0, 1, true, false, 'true', 'false'])
    .withMessage('is_available harus 0 atau 1'),
];

router.get('/', verifyToken, menuController.list); // 9. Daftar + cari menu
router.get('/:id', verifyToken, idRule, validate, menuController.detail); // 10. Detail menu
router.post('/', adminOnly, upload.single('image'), menuRules, validate, menuController.create); // 11. Tambah menu + foto
router.put('/:id', adminOnly, upload.single('image'), idRule, menuRules, validate, menuController.update); // 12. Ubah menu + foto
router.delete('/:id', adminOnly, idRule, validate, menuController.remove); // 13. Hapus menu

module.exports = router;
