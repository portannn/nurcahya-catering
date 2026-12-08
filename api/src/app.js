// app.js
// Titik masuk server. Tugasnya: menyiapkan middleware global, memasang semua route,
// menyajikan folder uploads/ secara statis, lalu menjalankan server.
// Urutan pemasangan itu PENTING -- request diproses dari atas ke bawah.
require('dotenv').config({ quiet: true });
const os = require('os');
const path = require('path');
const express = require('express');
const cors = require('cors');

const pool = require('./config/db');
const { sendSuccess } = require('./utils/response');
const { notFound, errorHandler } = require('./middleware/errorHandler');

const app = express();

// --- Middleware global (jalan untuk semua request) ---
app.use(cors());           // izinkan akses dari aplikasi lain (Android, Postman, browser)
app.use(express.json());   // baca body JSON -> req.body

// --- File statis: foto upload bisa dibuka lewat http://<ip>:3000/uploads/<nama-file> ---
app.use('/uploads', express.static(path.join(__dirname, '..', 'uploads')));

// --- Route ---
app.get('/api', (req, res) => sendSuccess(res, 'Catering API berjalan', { version: '1.0.0' }));

app.use('/api/auth', require('./routes/auth'));
app.use('/api/categories', require('./routes/categories'));
app.use('/api/menus', require('./routes/menus'));
app.use('/api/orders', require('./routes/orders'));
app.use('/api/payments', require('./routes/payments'));
app.use('/api/schedule', require('./routes/schedule'));
app.use('/api/dashboard', require('./routes/dashboard'));

// --- Penanganan error (HARUS paling akhir) ---
app.use(notFound);      // tidak ada route yang cocok -> 404
app.use(errorHandler);  // error apa pun -> format respons seragam

// --- Jalankan server ---
// File ini juga di-require saat testing, jadi server hanya dijalankan kalau file ini dieksekusi langsung
if (require.main === module) {
  const PORT = process.env.PORT || 3000;

  if (!process.env.JWT_SECRET) {
    console.error('JWT_SECRET belum diisi. Salin .env.example menjadi .env lalu isi nilainya.');
    process.exit(1);
  }

  // '0.0.0.0' = terima koneksi dari semua perangkat di jaringan yang sama (HP/emulator), bukan hanya laptop ini
  app.listen(PORT, '0.0.0.0', async () => {
    console.log(`Server berjalan di port ${PORT}`);
    console.log(`  Laptop : http://localhost:${PORT}/api`);
    for (const list of Object.values(os.networkInterfaces())) {
      for (const net of list) {
        if (net.family === 'IPv4' && !net.internal) {
          console.log(`  Jaringan: http://${net.address}:${PORT}/api  <- pakai ini di Android`);
        }
      }
    }

    // Tes koneksi database saat start supaya kesalahan konfigurasi langsung terlihat
    try {
      await pool.query('SELECT 1');
      console.log('Koneksi database MySQL berhasil');
    } catch (err) {
      console.error(`Koneksi database GAGAL: ${err.code || err.message}`);
      console.error('Cek: XAMPP (MySQL) sudah Start? Isi .env benar? Database "catering" sudah diimport?');
    }
  });
}

module.exports = app;
