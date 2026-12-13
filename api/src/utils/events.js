// utils/events.js
// "Acara" = pesanan yang tidak dibatalkan. Query dan pengolahannya dipakai bersama
// oleh jadwal (endpoint 23) dan dashboard (endpoint 24) supaya bentuk datanya sama.

// Query dasar: pesanan + nama pelanggan + ringkasan menu ("Nasi Kotak Rendang x50, Puding x50").
// Ringkasan menu berguna untuk dapur supaya masakan acara pagi & malam tidak tertukar.
// Tambahkan kondisi dengan "AND ..." di belakangnya.
const EVENT_SELECT = `
  SELECT o.id, o.order_code, o.event_name, o.event_date, o.event_time, o.service_type,
         o.address, o.total_portions, o.status,
         u.name AS customer_name, u.phone AS customer_phone,
         (SELECT GROUP_CONCAT(CONCAT(m.name, ' x', i.qty) ORDER BY i.id SEPARATOR ', ')
            FROM order_items i JOIN menus m ON m.id = i.menu_id
           WHERE i.order_id = o.id) AS menu_summary
    FROM orders o
    JOIN users u ON u.id = o.user_id
   WHERE o.status <> 'dibatalkan'`;

// Label waktu acara dari jamnya ("HH:MM:SS"): < 11 pagi, 11-16 siang, >= 17 malam
function sessionLabel(time) {
  const hour = Number(time.slice(0, 2));
  if (hour < 11) return 'pagi';
  if (hour < 17) return 'siang';
  return 'malam';
}

function toEvent(row) {
  return { ...row, session: sessionLabel(row.event_time) };
}

// Kelompokkan acara (sudah urut tanggal) per tanggal. has_conflict = lebih dari 1 acara sehari.
function groupByDate(events) {
  const days = new Map();
  for (const event of events) {
    if (!days.has(event.event_date)) days.set(event.event_date, []);
    days.get(event.event_date).push(event);
  }
  return [...days].map(([date, list]) => ({
    date,
    total_events: list.length,
    has_conflict: list.length > 1,
    events: list,
  }));
}

module.exports = { EVENT_SELECT, sessionLabel, toEvent, groupByDate };
