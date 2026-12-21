# Catering API

REST API untuk aplikasi Android catering UMKM (Tubes Pengembangan Aplikasi Bergerak).
Teknologi: **Node.js + Express.js**, **MySQL** (XAMPP) lewat `mysql2/promise` dengan query SQL biasa, autentikasi **JWT**, password di-hash **bcrypt**.

Daftar kebutuhan, ERD, dan 25 endpoint ada di [`../docs/Analisis Kebutuhan - Catering.md`](../docs/Analisis%20Kebutuhan%20-%20Catering.md).

## Status pengerjaan

| Bagian | Status |
|---|---|
| Fondasi (server, koneksi DB, middleware, format respons) | Selesai |
| Auth & profil: endpoint 1-4, 25 (register, login, me, ubah profil & password, logout) | Selesai |
| Kategori (5-8), Jadwal (23), Dashboard (24) | Selesai |
| Menu: endpoint 9-13 (daftar/cari/filter, detail, tambah/ubah/hapus + upload foto) | Selesai |
| Pesanan (14-21), Pembayaran (22) | **Belum**: file route sudah ada berisi komentar TODO |

## Akun admin bawaan

| Email | Password |
|---|---|
| `admin@catering.com` | `admin123` |

Akun ini dibuat otomatis saat `database/catering.sql` diimport. Akun pelanggan dibuat lewat endpoint register.

## 1. Persiapan

Yang perlu terpasang: **Node.js** (disarankan versi 20 ke atas, cek dengan `node -v`) dan **XAMPP**.

## 2. Import database ke phpMyAdmin

1. Buka **XAMPP Control Panel**, klik **Start** pada **Apache** dan **MySQL**.
2. Buka http://localhost/phpmyadmin di browser.
3. Klik tab **Import** (di bagian atas).
4. Klik **Choose File**, pilih `api/database/catering.sql`.
5. Gulir ke bawah, klik **Import** (atau **Go**).
6. Di panel kiri akan muncul database **catering** berisi 6 tabel: `users`, `categories`, `menus`, `orders`, `order_items`, `payments`.

> File SQL sudah berisi `CREATE DATABASE`, jadi tidak perlu membuat database manual.
> Mengimpor ulang akan **menghapus dan membuat ulang semua tabel** (data kembali ke kondisi awal). Pakai ini untuk reset data.

## 3. Isi file `.env`

Di folder `api/`, salin `.env.example` menjadi `.env`:

```bash
# Windows (PowerShell / CMD)
copy .env.example .env
# Mac / Linux / Git Bash
cp .env.example .env
```

Lalu buka `.env` dan sesuaikan:

| Variabel | Arti | Nilai umum di XAMPP |
|---|---|---|
| `PORT` | Port server API | `3000` |
| `DB_HOST` | Alamat MySQL | `localhost` |
| `DB_PORT` | Port MySQL (opsional) | `3306` |
| `DB_USER` | User MySQL | `root` |
| `DB_PASS` | Password MySQL | *(kosong)* |
| `DB_NAME` | Nama database | `catering` |
| `JWT_SECRET` | Kunci rahasia penanda token. **Ganti** dengan teks acak yang panjang | - |
| `JWT_EXPIRES_IN` | Masa berlaku token | `7d` |

`.env` sudah masuk `.gitignore`, jadi tidak ikut ter-commit. Tiap anggota kelompok membuat `.env`-nya sendiri.

## 4. Install dan jalankan

```bash
cd api
npm install
npm run dev     # mode pengembangan: server restart otomatis saat file diubah (nodemon)
# atau
npm start       # mode biasa
```

Kalau berhasil, terminal menampilkan:

```
Server berjalan di port 3000
  Laptop : http://localhost:3000/api
  Jaringan: http://192.168.x.x:3000/api  <- pakai ini di Android
Koneksi database MySQL berhasil
```

Kalau muncul **"Koneksi database GAGAL"**: pastikan MySQL di XAMPP sudah Start, isi `.env` benar, dan database `catering` sudah diimport.

## 5. Tes di Postman

1. Buka Postman, klik **Import**, pilih `docs/postman/Catering.postman_collection.json`.
2. Collection **Catering API** punya dua variabel (tab **Variables**):
   - `base_url`: `http://localhost:3000`
   - `token`: kosong, terisi otomatis setelah login
3. Jalankan **Auth > 2a. Login - Admin**. Token otomatis tersimpan ke `{{token}}` (lihat tab **Test Results** atau Console).
4. Jalankan **Auth > 3. Me**. Request ini otomatis memakai token tadi dan harus mengembalikan data admin.
5. Coba juga **1. Register**, lalu **2b. Login - Pelanggan** (token berganti jadi token pelanggan).

Untuk request baru yang butuh login, tidak perlu mengisi apa-apa: autentikasi Bearer `{{token}}` sudah diset di level collection. Untuk endpoint publik, pilih **Auth > No Auth** di request-nya.

### Endpoint yang sudah jadi

| # | Method | URL | Akses | Body (JSON) |
|---|---|---|---|---|
| 1 | POST | `/api/auth/register` | Publik | `name`, `email`, `phone` (opsional), `password` (min 6) |
| 2 | POST | `/api/auth/login` | Publik | `email`, `password` |
| 3 | GET | `/api/auth/me` | Login | - |
| 25 | PUT | `/api/auth/me` | Login | `name`, `email`, `phone` (opsional), `current_password` & `new_password` (opsional, min 6) |
| 4 | POST | `/api/auth/logout` | Login | - |
| 5 | GET | `/api/categories` | Login | - |
| 6 | POST | `/api/categories` | Admin | `name` (unik, maks 100) |
| 7 | PUT | `/api/categories/:id` | Admin | `name` |
| 8 | DELETE | `/api/categories/:id` | Admin | - (ditolak 409 bila masih punya menu) |
| 9 | GET | `/api/menus?search=&category_id=` | Login | - (`search` dan `category_id` opsional) |
| 10 | GET | `/api/menus/:id` | Login | - |
| 11 | POST | `/api/menus` | Admin | `multipart/form-data`: `name`, `category_id`, `price_per_portion`, `description` (opsional), `is_available` (opsional, 0/1), `image` (file foto, opsional) |
| 12 | PUT | `/api/menus/:id` | Admin | `multipart/form-data`: sama dengan tambah menu (tanpa `image` = foto lama dipertahankan) |
| 13 | DELETE | `/api/menus/:id` | Admin | - (ditolak 409 bila menu sudah pernah dipesan) |
| 23 | GET | `/api/schedule?month=YYYY-MM` | Admin | - (tanpa `month` = bulan ini) |
| 24 | GET | `/api/dashboard` | Admin | - |

Aturan hitung dashboard dan jadwal:

- "Acara" = semua pesanan yang tidak `dibatalkan`. Label waktu: sebelum 11:00 pagi, 11:00-16:59 siang, 17:00 ke atas malam.
- Bentrok = lebih dari 1 acara pada tanggal yang sama. Peringatan di dashboard hanya untuk tanggal mulai hari ini yang acaranya belum selesai.
- Minggu ini = Senin s.d. Minggu. Pendapatan bulan ini = jumlah pembayaran berstatus `diterima` dengan `paid_at` di bulan berjalan.

Login berhasil mengembalikan:

```json
{
  "success": true,
  "message": "Login berhasil",
  "data": {
    "token": "eyJhbGciOi...",
    "user": { "id": 1, "name": "Admin Catering", "email": "admin@catering.com", "phone": "081234567890", "role": "admin" }
  }
}
```

### Format respons (semua endpoint, termasuk error)

```json
{ "success": true,  "message": "...", "data": { } }
{ "success": false, "message": "...", "data": null }
```

| Status | Kapan terjadi |
|---|---|
| 200 / 201 | Berhasil / berhasil membuat data baru |
| 400 | Input tidak valid (`data` berisi daftar `{field, message}`), JSON rusak, upload salah |
| 401 | Belum login, token salah/kedaluwarsa, email/password salah |
| 403 | Sudah login tapi role tidak boleh mengakses (mis. pelanggan membuka fitur admin) |
| 404 | Endpoint atau data tidak ditemukan |
| 409 | Data bentrok: email/nama kategori sudah ada, kategori masih dipakai, menu sudah pernah dipesan |
| 500 | Error di server (detail hanya tampil di terminal) |

## 6. Mengakses API dari HP atau emulator Android

Server sudah mendengarkan di `0.0.0.0`, jadi bisa diakses dari perangkat lain di jaringan yang sama.

**Cek IP laptop (Windows):**

1. Buka **Command Prompt** atau PowerShell, ketik `ipconfig`.
2. Cari adapter **Wireless LAN adapter Wi-Fi** (atau Ethernet), lalu lihat baris **IPv4 Address**, misalnya `192.168.1.10`.
3. (IP ini juga dicetak di terminal saat `npm run dev` dijalankan.)

**Base URL di aplikasi Android:**

| Perangkat | Base URL |
|---|---|
| HP asli (satu Wi-Fi dengan laptop) | `http://192.168.1.10:3000/` (pakai IP laptop kalian) |
| Emulator Android Studio | `http://10.0.2.2:3000/` (alias khusus ke laptop) |

**Cek cepat dari HP:** buka browser HP ke `http://192.168.1.10:3000/api`. Harus muncul `{"success":true,"message":"Catering API berjalan",...}`.

**Kalau tidak bisa terhubung:**

- HP dan laptop harus di Wi-Fi yang sama (hindari Wi-Fi kampus yang memblokir antar perangkat; hotspot HP biasanya aman).
- **Windows Firewall** sering memblokir. Saat pertama menjalankan Node, klik **Allow access** pada kotak dialog. Atau buka PowerShell sebagai Administrator lalu jalankan:
  `netsh advfirewall firewall add rule name="Catering API" dir=in action=allow protocol=TCP localport=3000`
- Aplikasi Android memakai `http://` (bukan https), jadi di `AndroidManifest.xml` tag `<application>` perlu `android:usesCleartextTraffic="true"`.
- IP laptop bisa berubah kalau pindah jaringan atau Wi-Fi reconnect. Cek ulang dan ubah base URL di Android.

## 7. Struktur folder

```
api/
├── database/catering.sql        Skema 6 tabel + data awal (admin, kategori, 8 menu)
├── uploads/                     Foto hasil upload (disajikan di /uploads/<nama-file>)
├── src/
│   ├── app.js                   Titik masuk: pasang middleware, route, jalankan server
│   ├── config/db.js             Koneksi MySQL (pool)
│   ├── middleware/
│   │   ├── auth.js              verifyToken (cek JWT) & requireRole (cek role)
│   │   ├── upload.js            multer: upload gambar maks. 2 MB (JPG/PNG/WEBP)
│   │   ├── validate.js          Hentikan request bila input gagal validasi (express-validator)
│   │   └── errorHandler.js      404 & penangkap error -> format respons seragam
│   ├── routes/                  Daftar URL -> middleware -> controller
│   ├── controllers/             Logika + query SQL
│   └── utils/response.js        sendSuccess() & sendError()
├── .env.example
└── package.json
```

## 8. Panduan menambah endpoint (untuk anggota kelompok)

Contoh nyata yang bisa ditiru: endpoint 5 `GET /api/categories` (hanya perlu login).

1. **Buat controller** `src/controllers/categoryController.js`:

   ```js
   const pool = require('../config/db');
   const { sendSuccess } = require('../utils/response');

   async function list(req, res) {
     const [rows] = await pool.query('SELECT id, name FROM categories ORDER BY name');
     return sendSuccess(res, 'Daftar kategori berhasil diambil', rows);
   }
   module.exports = { list };
   ```

2. **Pasang di route** `src/routes/categories.js` (hapus komentar TODO endpoint 5 dan aktifkan `require`-nya):

   ```js
   const { verifyToken, requireRole } = require('../middleware/auth');
   const categoryController = require('../controllers/categoryController');

   router.get('/', verifyToken, categoryController.list);                          // semua user login
   router.post('/', verifyToken, requireRole('admin'), categoryController.create); // khusus admin
   ```

Aturan yang dipakai bersama:

- **Selalu** balas lewat `sendSuccess` / `sendError` (jangan `res.json(...)` sendiri) supaya formatnya seragam.
- Query SQL selalu pakai tanda tanya: `pool.query('... WHERE id = ?', [id])`. Jangan menyambung string dari input user (rawan SQL injection).
- Error tak terduga (mis. database mati) tidak perlu di-`try/catch`: Express 5 meneruskannya otomatis ke `errorHandler` yang membalas 500.
- Validasi input: ikuti pola di `src/routes/auth.js` (aturan `body(...)` + middleware `validate`).
- Upload foto: pasang `upload.single('image')` di route, lalu simpan `'/uploads/' + req.file.filename` ke database.
- Nilai `status` pesanan di database: `menunggu_konfirmasi`, `dikonfirmasi`, `diproses`, `dikirim`, `selesai`, `dibatalkan`.
