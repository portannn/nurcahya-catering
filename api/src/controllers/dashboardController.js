// controllers/dashboardController.js
// Ringkasan untuk layar Dashboard admin (endpoint 24):
// pesanan baru, pembayaran menunggu verifikasi, acara minggu ini, pendapatan bulan ini,
// dan tanggal mendatang yang acaranya bentrok.
// Semua perhitungan tanggal memakai CURDATE() (jam server/laptop). Minggu = Senin s.d. Minggu.
const pool = require('../config/db');
const { sendSuccess } = require('../utils/response');
const { EVENT_SELECT, toEvent } = require('../utils/events');

// GET /api/dashboard  (admin)
async function getSummary(req, res) {
  // Pendapatan = jumlah pembayaran yang DITERIMA dengan paid_at di bulan ini.
  // CAST ... AS UNSIGNED supaya SUM dikirim sebagai angka, bukan teks.
  const [[summary]] = await pool.query(`
    SELECT
      (SELECT COUNT(*) FROM orders WHERE status = 'menunggu_konfirmasi') AS new_orders,
      (SELECT COUNT(*) FROM payments WHERE status = 'menunggu') AS pending_payments,
      (SELECT CAST(COALESCE(SUM(amount), 0) AS UNSIGNED) FROM payments
        WHERE status = 'diterima'
          AND paid_at >= DATE_FORMAT(CURDATE(), '%Y-%m-01')
          AND paid_at <  DATE_ADD(DATE_FORMAT(CURDATE(), '%Y-%m-01'), INTERVAL 1 MONTH)
      ) AS income_this_month,
      DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY) AS week_start,
      DATE_ADD(CURDATE(), INTERVAL 6 - WEEKDAY(CURDATE()) DAY) AS week_end
  `);

  const [weekRows] = await pool.query(
    `${EVENT_SELECT}
       AND o.event_date BETWEEN ? AND ?
     ORDER BY o.event_date, o.event_time`,
    [summary.week_start, summary.week_end]
  );

  // Tanggal mulai hari ini yang punya lebih dari 1 acara aktif
  const [conflicts] = await pool.query(`
    SELECT event_date FROM orders
     WHERE status NOT IN ('dibatalkan', 'selesai') AND event_date >= CURDATE()
     GROUP BY event_date
    HAVING COUNT(*) > 1
     ORDER BY event_date
  `);

  return sendSuccess(res, 'Ringkasan dashboard berhasil diambil', {
    ...summary,
    events_this_week: weekRows.length,
    week_events: weekRows.map(toEvent),
    conflict_dates: conflicts.map((row) => row.event_date),
  });
}

module.exports = { getSummary };
