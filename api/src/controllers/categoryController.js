// controllers/categoryController.js
// Logika CRUD kategori menu (endpoint 5-8). Input sudah divalidasi di routes/categories.js.
const pool = require('../config/db');
const { sendSuccess, sendError } = require('../utils/response');

async function findById(id) {
  const [rows] = await pool.query('SELECT id, name FROM categories WHERE id = ?', [id]);
  return rows[0];
}

// Apakah nama sudah dipakai kategori LAIN? (collation database membuatnya tidak peka huruf besar/kecil)
async function isNameTaken(name, exceptId = 0) {
  const [rows] = await pool.query('SELECT id FROM categories WHERE name = ? AND id <> ?', [name, exceptId]);
  return rows.length > 0;
}

// GET /api/categories  (semua user login)
async function list(req, res) {
  const [rows] = await pool.query('SELECT id, name FROM categories ORDER BY id');
  return sendSuccess(res, 'Daftar kategori berhasil diambil', rows);
}

// POST /api/categories  (admin)
async function create(req, res) {
  const { name } = req.body;
  if (await isNameTaken(name)) return sendError(res, 'Nama kategori sudah ada', 409);

  const [result] = await pool.query('INSERT INTO categories (name) VALUES (?)', [name]);
  return sendSuccess(res, 'Kategori berhasil ditambahkan', await findById(result.insertId), 201);
}

// PUT /api/categories/:id  (admin)
async function update(req, res) {
  const id = Number(req.params.id);
  const { name } = req.body;

  if (!(await findById(id))) return sendError(res, 'Kategori tidak ditemukan', 404);
  if (await isNameTaken(name, id)) return sendError(res, 'Nama kategori sudah ada', 409);

  await pool.query('UPDATE categories SET name = ? WHERE id = ?', [name, id]);
  return sendSuccess(res, 'Kategori berhasil diubah', await findById(id));
}

// DELETE /api/categories/:id  (admin)
// Kategori yang masih punya menu tidak boleh dihapus (sesuai foreign key ON DELETE RESTRICT).
async function remove(req, res) {
  const id = Number(req.params.id);
  if (!(await findById(id))) return sendError(res, 'Kategori tidak ditemukan', 404);

  const [rows] = await pool.query('SELECT COUNT(*) AS total FROM menus WHERE category_id = ?', [id]);
  if (rows[0].total > 0) {
    return sendError(res, `Kategori masih dipakai ${rows[0].total} menu, pindahkan atau hapus menunya dulu`, 409);
  }

  await pool.query('DELETE FROM categories WHERE id = ?', [id]);
  return sendSuccess(res, 'Kategori berhasil dihapus');
}

module.exports = { list, create, update, remove };
