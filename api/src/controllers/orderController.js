// controllers/orderController.js
// Logika CRUD & status pesanan (endpoint 14-19). Input divalidasi di routes/orders.js.
const pool = require('../config/db');
const { sendSuccess, sendError } = require('../utils/response');

const SERVICE_TYPES = ['nasi_kotak', 'prasmanan_gedung', 'prasmanan_rumah'];
const PAYMENT_METHODS = ['transfer', 'cash'];
const ORDER_STATUSES = [
  'menunggu_konfirmasi',
  'diproses',
  'dikirim',
  'selesai',
  'dibatalkan',
];

// Aturan bisnis minimal porsi & batas waktu pemesanan (bagian 11 dokumen)
const SERVICE_RULES = {
  nasi_kotak: { minPortions: 30, minDaysAhead: 3, label: 'Nasi kotak' },
  prasmanan_gedung: { minPortions: 100, minDaysAhead: 14, label: 'Prasmanan gedung' },
  prasmanan_rumah: { minPortions: 100, minDaysAhead: 14, label: 'Prasmanan rumah' },
};

// Transisi status yang diperbolehkan untuk admin
const ALLOWED_TRANSITIONS = {
  menunggu_konfirmasi: ['diproses', 'dibatalkan'],
  diproses: ['dikirim', 'dibatalkan'],
  dikirim: ['selesai', 'dibatalkan'],
  selesai: [],
  dibatalkan: [],
};

function toBoolInt(value, fallback = 0) {
  if (value === undefined || value === null || value === '') return fallback;
  if (value === true || value === 'true' || value === 1 || value === '1') return 1;
  if (value === false || value === 'false' || value === 0 || value === '0') return 0;
  return fallback;
}

// Normalisasi HH:MM -> HH:MM:SS agar konsisten dengan kolom TIME MySQL
function normalizeTime(time) {
  const trimmed = String(time).trim();
  return trimmed.length === 5 ? `${trimmed}:00` : trimmed;
}

// Hitung selisih hari dari hari ini (YYYY-MM-DD lokal server) ke eventDate
function daysFromToday(dateStr) {
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const eventUtc = Date.UTC(y, m - 1, d);
  return Math.round((eventUtc - todayUtc) / 86400000);
}

// Validasi tanggal acara (H-3 / H-14) sesuai jenis layanan
function validateLeadTime(serviceType, eventDate) {
  const rule = SERVICE_RULES[serviceType];
  const diff = daysFromToday(eventDate);
  if (diff < rule.minDaysAhead) {
    return `${rule.label} minimal dipesan H-${rule.minDaysAhead} sebelum tanggal acara`;
  }
  return null;
}

// Gabungkan item dengan menu_id duplikat lalu ambil harga resmi dari database
async function prepareOrderItems(conn, serviceType, rawItems) {
  const qtyByMenu = new Map();
  for (const item of rawItems) {
    const menuId = Number(item.menu_id);
    const qty = Number(item.qty);
    qtyByMenu.set(menuId, (qtyByMenu.get(menuId) || 0) + qty);
  }

  const menuIds = [...qtyByMenu.keys()];
  const [menus] = await conn.query(
    `SELECT m.id, m.name, m.price_per_portion, m.is_available, c.name AS category_name
     FROM menus m
     JOIN categories c ON c.id = m.category_id
     WHERE m.id IN (?)`,
    [menuIds]
  );

  const menuMap = new Map(menus.map((m) => [m.id, m]));
  for (const id of menuIds) {
    const menu = menuMap.get(id);
    if (!menu) {
      return { error: `Menu dengan ID ${id} tidak ditemukan`, status: 404 };
    }
    if (!menu.is_available) {
      return { error: `Menu "${menu.name}" sedang tidak tersedia`, status: 400 };
    }
  }

  let mainPortions = 0;
  let allPortions = 0;
  let totalPrice = 0;
  const items = [];
  for (const [menuId, qty] of qtyByMenu.entries()) {
    const menu = menuMap.get(menuId);
    const isAddon = String(menu.category_name || '').toLowerCase() === 'tambahan';
    allPortions += qty;
    if (!isAddon) mainPortions += qty;
    totalPrice += qty * menu.price_per_portion;
    items.push({ menu_id: menuId, qty, price: menu.price_per_portion });
  }

  // Add-on (kategori Tambahan) mengikuti jumlah porsi menu utama, jadi tidak menggandakan total_portions
  const totalPortions = mainPortions > 0 ? mainPortions : allPortions;

  const rule = SERVICE_RULES[serviceType];
  if (totalPortions < rule.minPortions) {
    return {
      error: `${rule.label} minimal ${rule.minPortions} porsi (saat ini ${totalPortions} porsi)`,
      status: 400,
    };
  }

  return { items, totalPortions, totalPrice };
}

// Buat kode unik ORD-YYYYMMDD-XXX berdasarkan jumlah pesanan di tanggal event_date/hari ini
async function generateOrderCode(conn) {
  const now = new Date();
  const y = String(now.getFullYear());
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  const prefix = `ORD-${y}${m}${d}-`;

  const [rows] = await conn.query(
    `SELECT order_code FROM orders
     WHERE order_code LIKE ?
     ORDER BY id DESC
     LIMIT 1
     FOR UPDATE`,
    [`${prefix}%`]
  );

  let next = 1;
  if (rows.length > 0) {
    const lastSeq = Number(rows[0].order_code.slice(prefix.length));
    if (Number.isFinite(lastSeq) && lastSeq >= 1) next = lastSeq + 1;
  }
  return `${prefix}${String(next).padStart(3, '0')}`;
}

async function findOrderDetail(id, conn = pool) {
  const [rows] = await conn.query(
    `SELECT o.id, o.order_code, o.user_id, o.service_type, o.event_name,
            o.event_date, o.event_time, o.address, o.total_portions,
            o.total_price, o.notes, o.tes_food, o.payment_method, o.status, o.created_at,
            u.name AS customer_name, u.phone AS customer_phone, u.email AS customer_email,
            (SELECT GROUP_CONCAT(CONCAT(m.name, ' x', i.qty) ORDER BY i.id SEPARATOR ', ')
               FROM order_items i JOIN menus m ON m.id = i.menu_id
              WHERE i.order_id = o.id) AS menu_summary
     FROM orders o
     JOIN users u ON u.id = o.user_id
     WHERE o.id = ?`,
    [id]
  );

  if (rows.length === 0) return null;

  const [items] = await conn.query(
    `SELECT i.id, i.order_id, i.menu_id, m.name AS menu_name, c.name AS category_name, i.qty, i.price
     FROM order_items i
     JOIN menus m ON m.id = i.menu_id
     JOIN categories c ON c.id = m.category_id
     WHERE i.order_id = ?
     ORDER BY i.id`,
    [id]
  );

  return { ...rows[0], items };
}

// GET /api/orders?search=&status=&date=  (login)
// Pelanggan: hanya pesanan sendiri. Admin: semua pesanan.
async function list(req, res) {
  const { search, status, date } = req.query;
  const conditions = [];
  const params = [];

  if (req.user.role !== 'admin') {
    conditions.push('o.user_id = ?');
    params.push(req.user.id);
  }

  if (search && String(search).trim()) {
    const term = `%${String(search).trim()}%`;
    conditions.push('(o.order_code LIKE ? OR u.name LIKE ? OR o.event_name LIKE ?)');
    params.push(term, term, term);
  }

  if (status && String(status).trim()) {
    conditions.push('o.status = ?');
    params.push(String(status).trim());
  }

  if (date && String(date).trim()) {
    conditions.push('o.event_date = ?');
    params.push(String(date).trim());
  }

  const where = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
  const [rows] = await pool.query(
    `SELECT o.id, o.order_code, o.user_id, o.service_type, o.event_name,
            o.event_date, o.event_time, o.address, o.total_portions,
            o.total_price, o.notes, o.tes_food, o.payment_method, o.status, o.created_at,
            u.name AS customer_name, u.phone AS customer_phone,
            (SELECT GROUP_CONCAT(CONCAT(m.name, ' x', i.qty) ORDER BY i.id SEPARATOR ', ')
               FROM order_items i JOIN menus m ON m.id = i.menu_id
              WHERE i.order_id = o.id) AS menu_summary
     FROM orders o
     JOIN users u ON u.id = o.user_id
     ${where}
     ORDER BY o.created_at DESC, o.id DESC`,
    params
  );

  return sendSuccess(res, 'Daftar pesanan berhasil diambil', rows);
}

// GET /api/orders/:id  (login)
async function detail(req, res) {
  const id = Number(req.params.id);
  const order = await findOrderDetail(id);
  if (!order) return sendError(res, 'Pesanan tidak ditemukan', 404);

  if (req.user.role !== 'admin' && order.user_id !== req.user.id) {
    return sendError(res, 'Anda tidak memiliki akses ke pesanan ini', 403);
  }

  return sendSuccess(res, 'Detail pesanan berhasil diambil', order);
}

// POST /api/orders  (pelanggan)
async function create(req, res) {
  const {
    service_type,
    event_name,
    event_date,
    event_time,
    address,
    notes,
    tes_food,
    payment_method,
    items,
  } = req.body;

  const leadError = validateLeadTime(service_type, event_date);
  if (leadError) return sendError(res, leadError, 400);

  const conn = await pool.getConnection();
  try {
    await conn.beginTransaction();

    const prepared = await prepareOrderItems(conn, service_type, items);
    if (prepared.error) {
      await conn.rollback();
      return sendError(res, prepared.error, prepared.status);
    }

    const orderCode = await generateOrderCode(conn);
    const cleanEventName = event_name === undefined || event_name === '' ? null : event_name;
    const cleanNotes = notes === undefined || notes === '' ? null : notes;
    const tesFoodInt = toBoolInt(tes_food, 0);
    const payMethod = PAYMENT_METHODS.includes(payment_method) ? payment_method : 'transfer';

    const [result] = await conn.query(
      `INSERT INTO orders
         (order_code, user_id, service_type, event_name, event_date, event_time,
          address, total_portions, total_price, notes, tes_food, payment_method, status)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'menunggu_konfirmasi')`,
      [
        orderCode,
        req.user.id,
        service_type,
        cleanEventName,
        event_date,
        normalizeTime(event_time),
        address,
        prepared.totalPortions,
        prepared.totalPrice,
        cleanNotes,
        tesFoodInt,
        payMethod,
      ]
    );

    const orderId = result.insertId;
    const itemValues = prepared.items.map((it) => [orderId, it.menu_id, it.qty, it.price]);
    await conn.query(
      'INSERT INTO order_items (order_id, menu_id, qty, price) VALUES ?',
      [itemValues]
    );

    await conn.commit();
    const created = await findOrderDetail(orderId);
    return sendSuccess(res, 'Pesanan berhasil dibuat', created, 201);
  } catch (err) {
    await conn.rollback();
    throw err;
  } finally {
    conn.release();
  }
}

// PUT /api/orders/:id  (pelanggan - hanya selama menunggu_konfirmasi)
async function update(req, res) {
  const id = Number(req.params.id);
  const {
    service_type,
    event_name,
    event_date,
    event_time,
    address,
    notes,
    tes_food,
    payment_method,
    items,
  } = req.body;

  const leadError = validateLeadTime(service_type, event_date);
  if (leadError) return sendError(res, leadError, 400);

  const conn = await pool.getConnection();
  try {
    await conn.beginTransaction();

    const [rows] = await conn.query('SELECT id, user_id, status FROM orders WHERE id = ? FOR UPDATE', [id]);
    if (rows.length === 0) {
      await conn.rollback();
      return sendError(res, 'Pesanan tidak ditemukan', 404);
    }

    const existing = rows[0];
    if (existing.user_id !== req.user.id) {
      await conn.rollback();
      return sendError(res, 'Anda tidak memiliki akses untuk mengubah pesanan ini', 403);
    }
    if (existing.status !== 'menunggu_konfirmasi') {
      await conn.rollback();
      return sendError(
        res,
        'Pesanan hanya bisa diubah selama berstatus Menunggu konfirmasi',
        400
      );
    }

    const prepared = await prepareOrderItems(conn, service_type, items);
    if (prepared.error) {
      await conn.rollback();
      return sendError(res, prepared.error, prepared.status);
    }

    const cleanEventName = event_name === undefined || event_name === '' ? null : event_name;
    const cleanNotes = notes === undefined || notes === '' ? null : notes;
    const tesFoodInt = toBoolInt(tes_food, 0);
    const payMethod = PAYMENT_METHODS.includes(payment_method) ? payment_method : 'transfer';

    await conn.query(
      `UPDATE orders
       SET service_type = ?, event_name = ?, event_date = ?, event_time = ?,
           address = ?, total_portions = ?, total_price = ?, notes = ?, tes_food = ?, payment_method = ?
       WHERE id = ?`,
      [
        service_type,
        cleanEventName,
        event_date,
        normalizeTime(event_time),
        address,
        prepared.totalPortions,
        prepared.totalPrice,
        cleanNotes,
        tesFoodInt,
        payMethod,
        id,
      ]
    );

    await conn.query('DELETE FROM order_items WHERE order_id = ?', [id]);
    const itemValues = prepared.items.map((it) => [id, it.menu_id, it.qty, it.price]);
    await conn.query(
      'INSERT INTO order_items (order_id, menu_id, qty, price) VALUES ?',
      [itemValues]
    );

    await conn.commit();
    const updated = await findOrderDetail(id);
    return sendSuccess(res, 'Pesanan berhasil diubah', updated);
  } catch (err) {
    await conn.rollback();
    throw err;
  } finally {
    conn.release();
  }
}

// DELETE /api/orders/:id  (pelanggan / admin - batalkan pesanan)
async function cancel(req, res) {
  const id = Number(req.params.id);
  const [rows] = await pool.query('SELECT id, user_id, status FROM orders WHERE id = ?', [id]);
  if (rows.length === 0) return sendError(res, 'Pesanan tidak ditemukan', 404);

  const existing = rows[0];
  if (req.user.role !== 'admin' && existing.user_id !== req.user.id) {
    return sendError(res, 'Anda tidak memiliki akses untuk membatalkan pesanan ini', 403);
  }

  if (existing.status === 'dibatalkan') {
    return sendError(res, 'Pesanan sudah dibatalkan sebelumnya', 400);
  }
  if (existing.status === 'selesai') {
    return sendError(res, 'Pesanan yang sudah selesai tidak bisa dibatalkan', 400);
  }
  if (req.user.role !== 'admin' && existing.status !== 'menunggu_konfirmasi') {
    return sendError(
      res,
      'Pesanan hanya bisa dibatalkan selama berstatus Menunggu konfirmasi',
      400
    );
  }

  await pool.query("UPDATE orders SET status = 'dibatalkan' WHERE id = ?", [id]);
  return sendSuccess(res, 'Pesanan berhasil dibatalkan');
}

// PATCH /api/orders/:id/status  (admin)
async function updateStatus(req, res) {
  const id = Number(req.params.id);
  const nextStatus = req.body.status;

  const [rows] = await pool.query('SELECT id, status FROM orders WHERE id = ?', [id]);
  if (rows.length === 0) return sendError(res, 'Pesanan tidak ditemukan', 404);

  const currentStatus = rows[0].status;
  if (currentStatus === nextStatus) {
    return sendSuccess(res, 'Status pesanan tidak berubah', await findOrderDetail(id));
  }

  const allowed = ALLOWED_TRANSITIONS[currentStatus] || [];
  if (!allowed.includes(nextStatus)) {
    return sendError(
      res,
      `Status tidak bisa diubah dari "${currentStatus}" ke "${nextStatus}"`,
      400
    );
  }

  // Aturan bagian 11: pesanan baru bisa diproses setelah pembayaran diterima admin
  if (nextStatus === 'diproses') {
    const [paid] = await pool.query(
      "SELECT id FROM payments WHERE order_id = ? AND status = 'diterima' LIMIT 1",
      [id]
    );
    if (paid.length === 0) {
      return sendError(
        res,
        'Pesanan belum bisa diproses karena pembayaran belum diterima',
        400
      );
    }
  }

  await pool.query('UPDATE orders SET status = ? WHERE id = ?', [nextStatus, id]);
  return sendSuccess(res, 'Status pesanan berhasil diperbarui', await findOrderDetail(id));
}

module.exports = {
  SERVICE_TYPES,
  PAYMENT_METHODS,
  ORDER_STATUSES,
  list,
  detail,
  create,
  update,
  cancel,
  updateStatus,
};
