// routes/menus.js
// Route menu makanan, dipasang di app.js pada prefix /api/menus.
// BELUM DIIMPLEMENTASI -- tugas anggota kelompok (buat controllers/menuController.js).
const express = require('express');
// const { verifyToken, requireRole } = require('../middleware/auth');
// const upload = require('../middleware/upload');   // untuk upload foto menu
// const validate = require('../middleware/validate');

const router = express.Router();

// TODO endpoint 9:  GET    /api/menus?search=&category_id=  (Login) Daftar + cari menu
// TODO endpoint 10: GET    /api/menus/:id                   (Login) Detail menu
// TODO endpoint 11: POST   /api/menus                       (Admin) Tambah menu + foto (multipart)
//   contoh: router.post('/', verifyToken, requireRole('admin'), upload.single('image'), ..., menuController.create);
// TODO endpoint 12: PUT    /api/menus/:id                   (Admin) Ubah menu + foto
// TODO endpoint 13: DELETE /api/menus/:id                   (Admin) Hapus menu

module.exports = router;
