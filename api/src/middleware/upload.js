// middleware/upload.js
// Konfigurasi multer untuk upload gambar (foto menu & bukti transfer).
// File disimpan di folder uploads/ dengan nama unik, lalu bisa diakses lewat
// http://<ip-laptop>:3000/uploads/<nama-file>.
//
// Contoh pemakaian di route (nama field "image" harus sama dengan yang dikirim Android):
//   router.post('/', verifyToken, requireRole('admin'), upload.single('image'), controller.create);
// Di controller, file yang diupload ada di req.file (req.file.filename),
// simpan ke database sebagai: '/uploads/' + req.file.filename
const path = require('path');
const multer = require('multer');

const UPLOAD_DIR = path.join(__dirname, '..', '..', 'uploads');
const MAX_SIZE = 2 * 1024 * 1024; // 2 MB
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

const storage = multer.diskStorage({
  destination: (req, file, cb) => cb(null, UPLOAD_DIR),
  // Nama file = waktu + angka acak + ekstensi asli, supaya tidak ada file yang tertimpa
  filename: (req, file, cb) => {
    const unique = `${Date.now()}-${Math.round(Math.random() * 1e6)}`;
    cb(null, unique + path.extname(file.originalname).toLowerCase());
  },
});

// Hanya terima gambar JPG/PNG/WEBP
function fileFilter(req, file, cb) {
  if (ALLOWED_TYPES.includes(file.mimetype)) return cb(null, true);
  const err = new Error('File harus berupa gambar (JPG, PNG, atau WEBP)');
  err.status = 400;
  cb(err);
}

const upload = multer({ storage, fileFilter, limits: { fileSize: MAX_SIZE } });

module.exports = upload;
