// controllers/menuController.js
// Logika CRUD menu (endpoint 9-13). Input divalidasi di routes/menus.js.
const fs = require('fs');
const path = require('path');
const pool = require('../config/db');
const { sendSuccess, sendError } = require('../utils/response');

const UPLOAD_DIR = path.join(__dirname, '..', '..', 'uploads');

function toBoolInt(value, fallback = 1) {
  if (value === undefined || value === null || value === '') return fallback;
  if (value === true || value === 'true' || value === 1 || value === '1') return 1;
  if (value === false || value === 'false' || value === 0 || value === '0') return 0;
  return fallback;
}

function removeUploadedFile(filename) {
  if (!filename) return;
  const filePath = path.join(UPLOAD_DIR, filename);
  fs.promises.unlink(filePath).catch(() => {});
}

function imageUrlFromFile(file) {
  return file ? `/uploads/${file.filename}` : null;
}

async function findById(id) {
  const [rows] = await pool.query(
    `SELECT m.id, m.category_id, c.name AS category_name, m.name, m.description,
            m.price_per_portion, m.image_url, m.is_available
     FROM menus m
     JOIN categories c ON c.id = m.category_id
     WHERE m.id = ?`,
    [id]
  );
  return rows[0];
}

async function categoryExists(categoryId) {
  const [rows] = await pool.query('SELECT id FROM categories WHERE id = ?', [categoryId]);
  return rows.length > 0;
}

// GET /api/menus?search=&category_id=  (semua user login)
async function list(req, res) {
  const { search, category_id } = req.query;

  const conditions = [];
  const params = [];

  if (search && String(search).trim()) {
    const term = `%${String(search).trim()}%`;
    conditions.push('(m.name LIKE ? OR m.description LIKE ?)');
    params.push(term, term);
  }

  if (category_id !== undefined && category_id !== '') {
    const catId = Number(category_id);
    if (!Number.isInteger(catId) || catId < 1) {
      return sendError(res, 'category_id tidak valid', 400);
    }
    conditions.push('m.category_id = ?');
    params.push(catId);
  }

  const where = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
  const [rows] = await pool.query(
    `SELECT m.id, m.category_id, c.name AS category_name, m.name, m.description,
            m.price_per_portion, m.image_url, m.is_available
     FROM menus m
     JOIN categories c ON c.id = m.category_id
     ${where}
     ORDER BY m.id DESC`,
    params
  );

  return sendSuccess(res, 'Daftar menu berhasil diambil', rows);
}

// GET /api/menus/:id  (semua user login)
async function detail(req, res) {
  const id = Number(req.params.id);
  const menu = await findById(id);
  if (!menu) return sendError(res, 'Menu tidak ditemukan', 404);
  return sendSuccess(res, 'Detail menu berhasil diambil', menu);
}

// POST /api/menus  (admin, multipart/form-data, field foto: image)
async function create(req, res) {
  try {
    const { name, description, category_id, price_per_portion, is_available } = req.body;
    const catId = Number(category_id);

    if (!(await categoryExists(catId))) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Kategori tidak ditemukan', 404);
    }

    const imageUrl = imageUrlFromFile(req.file);
    const available = toBoolInt(is_available, 1);
    const desc = description === undefined || description === '' ? null : description;

    const [result] = await pool.query(
      `INSERT INTO menus (category_id, name, description, price_per_portion, image_url, is_available)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [catId, name, desc, Number(price_per_portion), imageUrl, available]
    );

    return sendSuccess(res, 'Menu berhasil ditambahkan', await findById(result.insertId), 201);
  } catch (err) {
    if (req.file) removeUploadedFile(req.file.filename);
    throw err;
  }
}

// PUT /api/menus/:id  (admin, multipart/form-data, field foto: image)
async function update(req, res) {
  try {
    const id = Number(req.params.id);
    const existing = await findById(id);
    if (!existing) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Menu tidak ditemukan', 404);
    }

    const { name, description, category_id, price_per_portion, is_available } = req.body;
    const catId = Number(category_id);

    if (!(await categoryExists(catId))) {
      if (req.file) removeUploadedFile(req.file.filename);
      return sendError(res, 'Kategori tidak ditemukan', 404);
    }

    let imageUrl = existing.image_url;
    if (req.file) {
      imageUrl = imageUrlFromFile(req.file);
    }

    const available = toBoolInt(is_available, existing.is_available);
    const desc = description === undefined ? existing.description : (description === '' ? null : description);

    await pool.query(
      `UPDATE menus
       SET category_id = ?, name = ?, description = ?, price_per_portion = ?, image_url = ?, is_available = ?
       WHERE id = ?`,
      [catId, name, desc, Number(price_per_portion), imageUrl, available, id]
    );

    // Hapus foto lama HANYA setelah UPDATE sukses supaya foto lama tidak hilang bila DB error
    if (req.file && existing.image_url && existing.image_url.startsWith('/uploads/')) {
      removeUploadedFile(path.basename(existing.image_url));
    }

    return sendSuccess(res, 'Menu berhasil diubah', await findById(id));
  } catch (err) {
    if (req.file) removeUploadedFile(req.file.filename);
    throw err;
  }
}

// DELETE /api/menus/:id  (admin)
// Menu yang sudah pernah dipesan tidak boleh dihapus (FK RESTRICT). Sarankan nonaktifkan.
async function remove(req, res) {
  const id = Number(req.params.id);
  const existing = await findById(id);
  if (!existing) return sendError(res, 'Menu tidak ditemukan', 404);

  const [used] = await pool.query('SELECT COUNT(*) AS total FROM order_items WHERE menu_id = ?', [id]);
  if (used[0].total > 0) {
    return sendError(
      res,
      `Menu sudah pernah dipesan (${used[0].total} item pesanan), tidak bisa dihapus. Nonaktifkan menu saja (is_available = 0)`,
      409
    );
  }

  await pool.query('DELETE FROM menus WHERE id = ?', [id]);

  if (existing.image_url && existing.image_url.startsWith('/uploads/')) {
    removeUploadedFile(path.basename(existing.image_url));
  }

  return sendSuccess(res, 'Menu berhasil dihapus');
}

module.exports = { list, detail, create, update, remove };
