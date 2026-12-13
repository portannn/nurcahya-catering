// controllers/scheduleController.js
// Jadwal acara per tanggal dalam satu bulan (endpoint 23), menjawab masalah M2 di dokumen:
// dua acara di hari yang sama harus terlihat jelas.
const pool = require('../config/db');
const { sendSuccess } = require('../utils/response');
const { EVENT_SELECT, toEvent, groupByDate } = require('../utils/events');

// GET /api/schedule?month=2026-12  (admin). Tanpa "month" = bulan berjalan.
async function getSchedule(req, res) {
  let { month } = req.query;
  if (!month) {
    const [rows] = await pool.query("SELECT DATE_FORMAT(CURDATE(), '%Y-%m') AS month");
    month = rows[0].month;
  }
  const firstDay = `${month}-01`;

  const [rows] = await pool.query(
    `${EVENT_SELECT}
       AND o.event_date >= ? AND o.event_date < DATE_ADD(?, INTERVAL 1 MONTH)
     ORDER BY o.event_date, o.event_time`,
    [firstDay, firstDay]
  );
  const days = groupByDate(rows.map(toEvent));

  return sendSuccess(res, 'Jadwal acara berhasil diambil', {
    month,
    total_events: rows.length,
    conflict_dates: days.filter((d) => d.has_conflict).map((d) => d.date),
    days,
  });
}

module.exports = { getSchedule };
