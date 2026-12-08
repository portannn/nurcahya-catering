// routes/auth.js
// Route autentikasi (endpoint 1-4), dipasang di app.js pada prefix /api/auth.
// Urutan di setiap route: [aturan validasi] -> validate -> controller
//                     atau: verifyToken -> controller
const express = require('express');
const { body } = require('express-validator');
const authController = require('../controllers/authController');
const { verifyToken } = require('../middleware/auth');
const validate = require('../middleware/validate');

const router = express.Router();

// Aturan validasi input register
const registerRules = [
  body('name').trim().notEmpty().withMessage('Nama wajib diisi'),
  body('email')
    .trim()
    .notEmpty().withMessage('Email wajib diisi')
    .isEmail().withMessage('Format email tidak valid')
    .toLowerCase(),
  body('phone')
    .optional({ values: 'falsy' }) // boleh kosong
    .trim()
    .matches(/^[0-9+]{8,15}$/).withMessage('Nomor telepon harus 8-15 digit angka'),
  body('password')
    .isString().withMessage('Password wajib diisi')
    .isLength({ min: 6 }).withMessage('Password minimal 6 karakter'),
];

// Aturan validasi input login
const loginRules = [
  body('email')
    .trim()
    .notEmpty().withMessage('Email wajib diisi')
    .isEmail().withMessage('Format email tidak valid')
    .toLowerCase(),
  body('password').notEmpty().withMessage('Password wajib diisi'),
];

router.post('/register', registerRules, validate, authController.register); // 1. Daftar (publik)
router.post('/login', loginRules, validate, authController.login);           // 2. Login (publik)
router.get('/me', verifyToken, authController.me);                           // 3. Data user login
router.post('/logout', verifyToken, authController.logout);                  // 4. Logout

module.exports = router;
