// config/db.js
// Membuat "pool" koneksi ke MySQL memakai mysql2/promise.
// Pool = kumpulan koneksi yang dipakai bergantian, jadi tidak perlu buka-tutup
// koneksi setiap request. Dipakai di controller dengan: await pool.query(sql, [params]).
require('dotenv').config({ quiet: true });
const mysql = require('mysql2/promise');

const pool = mysql.createPool({
  host: process.env.DB_HOST || 'localhost',
  port: Number(process.env.DB_PORT) || 3306,
  user: process.env.DB_USER || 'root',
  password: process.env.DB_PASS || '',
  database: process.env.DB_NAME || 'catering',
  waitForConnections: true,
  connectionLimit: 10,
  dateStrings: true, // tanggal/jam dikembalikan sebagai teks ("2026-12-08"), bukan objek Date
});

module.exports = pool;
