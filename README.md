# Nurcahya Catering

Aplikasi Android untuk UMKM catering (nasi kotak dan prasmanan pernikahan) beserta **REST API buatan sendiri**. Pelanggan melihat menu dan memesan lewat aplikasi, sedangkan admin (pemilik) mengelola menu, memantau pesanan, memverifikasi pembayaran, dan melihat jadwal acara.

Tugas besar mata kuliah **Pengembangan Aplikasi Bergerak**, Telkom University

## Masalah yang diselesaikan

Dari wawancara dengan pemilik catering: pesanan hanya dicatat manual di buku, detail pesanan tersebar di telepon dan obrolan, dan dua acara di hari yang sama bisa bentrok. Aplikasi ini menyimpan semua pesanan di database, menampilkan **jadwal acara per tanggal dengan peringatan bentrok**, dan memudahkan pembayaran lewat unggah bukti transfer. Analisis lengkap, ERD, dan daftar 24 endpoint ada di [Analisis Kebutuhan](docs/Analisis%20Kebutuhan%20-%20Catering.md).

## Fitur

**Pelanggan:** daftar dan login, melihat dan mencari menu per kategori, membuat pesanan (jenis layanan, tanggal dan jam acara, alamat, catatan request, minta tes food), mengubah atau membatalkan pesanan sebelum dikonfirmasi, unggah bukti transfer, memantau status pesanan.

**Admin:** kelola kategori dan menu (dengan foto), melihat dan mencari semua pesanan, mengubah status pesanan, verifikasi pembayaran, melihat jadwal acara dan dashboard ringkasan.

## Teknologi

| Bagian | Teknologi |
|---|---|
| Android | Kotlin, ViewBinding, MVVM (ViewModel + LiveData + Repository), Retrofit 3 + OkHttp 5, Coroutines, DataStore (simpan token), Glide, Material 3. `minSdk` 24 |
| API | Node.js, Express 5, `mysql2/promise` (SQL biasa, tanpa ORM), JWT, bcrypt, multer, express-validator |
| Database | MySQL (6 tabel berelasi) |
| Pengujian API | Postman |

## Struktur repo

```
nurcahya-catering/
├── api/        REST API (Express + MySQL), lihat api/README.md
├── android/    Aplikasi Android (Android Studio)
└── docs/       Analisis kebutuhan dan Postman collection
```

## Cara menjalankan

Prasyarat: **Node.js** 20 ke atas, **MySQL** lokal (XAMPP atau Laragon), **Android Studio**, dan HP atau emulator.

### 1. Database dan API

1. Nyalakan MySQL, lalu import [`api/database/catering.sql`](api/database/catering.sql) (lewat phpMyAdmin atau HeidiSQL). File ini membuat database `catering`, 6 tabel, dan data awal (akun admin, kategori, 8 menu).
2. Siapkan dan jalankan server:

   ```bash
   cd api
   npm install
   cp .env.example .env     # Windows CMD: copy .env.example .env, lalu isi JWT_SECRET
   npm run dev
   ```

3. Cek di browser: `http://localhost:3000/api` harus menampilkan `{"success":true,"message":"Catering API berjalan",...}`. Terminal juga mencetak alamat IP jaringan untuk dipakai di HP.

Langkah rinci (isi `.env`, akun admin bawaan, tes di Postman, firewall) ada di [`api/README.md`](api/README.md). Collection Postman: [`docs/postman/Catering.postman_collection.json`](docs/postman/Catering.postman_collection.json).

### 2. Aplikasi Android

1. Buka folder `android/` di Android Studio dan tunggu Gradle sync selesai.
2. Buka `android/local.properties` (Android Studio membuatnya otomatis; kalau belum ada, salin dari `local.properties.example`) lalu tambahkan alamat API:

   ```properties
   # Emulator Android Studio
   api.base.url=http://10.0.2.2:3000/api/
   # HP asli (satu Wi-Fi dengan laptop): pakai IP laptop, cek lewat `ipconfig`
   # api.base.url=http://192.168.1.10:3000/api/
   ```

   `local.properties` khusus per komputer dan tidak ikut Git. Kalau barisnya tidak ada, aplikasi memakai alamat emulator, sehingga di HP asli koneksi akan gagal.
3. Pastikan API sudah berjalan, lalu jalankan aplikasi (Run).

## Arsitektur singkat

- **API:** `route` → `middleware` (validasi input, cek JWT, cek role) → `controller` (query SQL) → MySQL. Semua respons, termasuk error, berformat seragam `{ "success": true/false, "message": "...", "data": ... }`.
- **Android:** `Activity` → `ViewModel` → `Repository` → `ApiService` (Retrofit). Token JWT disimpan di DataStore dan ditambahkan ke setiap request oleh `AuthInterceptor`. Kalau server membalas 401 (sesi berakhir), pengguna otomatis dipindah ke layar Login.

## Status pengerjaan

Dibagi per fitur: tiap anggota mengerjakan API dan layar Android untuk fiturnya sendiri.

| Bagian | Endpoint | Android | Status |
|---|---|---|---|
| Fondasi (server, database, middleware, format respons) | | | Selesai |
| **A (Triztan):** Kategori, jadwal, dashboard | 5-8, 23-24 | Dashboard admin + jadwal | Selesai |
| **B: (Alif)** Menu | 9-13 | Beranda + search, detail menu, kelola menu | Belum |
| **C: (Azriel)** Pesanan dan pembayaran | 14-22 | Form pesanan, pesanan saya, detail + bukti bayar, kelola pesanan | Belum |

Beranda pelanggan di Android saat ini masih placeholder (nama pengguna dan tombol Logout). Jadwal dan dashboard membaca tabel pesanan, jadi isinya kosong sampai endpoint pesanan (bagian C) selesai.

## Alur kerja Git

Satu repo untuk `api/` dan `android/`. Tiap anggota bekerja di branch sendiri (`fitur/akun`, `fitur/menu`, `fitur/pesanan`) dan menggabungkan ke `main` lewat Pull Request.

## Batasan

Manajemen pegawai, stok bahan baku, dan rute pengiriman tidak termasuk. Tidak ada payment gateway: pembayaran diverifikasi manual oleh admin. Server berjalan lokal di laptop.
