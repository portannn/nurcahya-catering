# Analisis Kebutuhan & Rancangan Awal: Aplikasi Catering (Tubes PAB)

Draft dari hasil wawancara dengan pemilik catering, 8 Des 2026. Asumsi yang belum dari Ibu ditulis di bagian 11.

## 1. Profil usaha (hasil wawancara)

- Berdiri ±30 tahun, 7 pegawai tetap: 2 masak nasi, 2 potong sayur, 2 masak lauk, 1 cuci alat. Waiters tambahan untuk acara di gedung (jumlahnya tergantung porsi). Ada sopir mobil box untuk pengiriman.
- Layanan: **nasi kotak** dan **acara pernikahan** (prasmanan di gedung dengan waiters, atau di rumah).
- Pemesanan lewat **telepon** atau **datang ke rumah**. Urutannya: pelanggan tanya harga per porsi & menu → bisa minta **tes food** → setelah deal baru kasih jumlah porsi, tanggal acara, alamat.
- Menu sudah ada, tapi pelanggan sering **request menu sendiri**.
- Bayar **transfer atau cash**.
- Pesanan dicatat **manual di buku**.
- Pengiriman **gratis ongkir**, diantar sopir dengan mobil box.

## 2. Masalah yang ditemukan

| # | Masalah | Dampak |
|---|---|---|
| M1 | Pesanan hanya dicatat di buku | Sulit melihat jadwal, rawan terlewat, tidak bisa dicari cepat |
| M2 | Ada 2 acara di hari yang sama (pagi & malam), masakan untuk malam terbawa ke acara pagi | Harus masak ulang, rugi bahan & tenaga |
| M3 | Info pesanan tersebar di telepon/obrolan langsung (menu, porsi, tanggal, alamat, request) | Detail mudah lupa |
| M4 | Acara terlalu pagi + lokasi jauh | Pengiriman mepet |
| M5 | Pegawai sakit saat pesanan banyak, bahan baku kosong di pasar | Di luar cakupan aplikasi, cukup ditulis sebagai batasan |

Harapan pemilik: **aplikasi order management** untuk memudahkan proses pesanan.

## 3. Solusi yang ditawarkan

| Masalah | Fitur aplikasi |
|---|---|
| M1, M3 | Pelanggan pesan lewat app dengan form lengkap (menu, porsi, jenis layanan, tanggal & jam, alamat, catatan request). Semua tersimpan di database dan bisa dicari. |
| M2 | **Jadwal acara per tanggal** untuk admin. Tiap pesanan punya kode & label jelas (pagi/siang/malam, nama acara), dan ada peringatan kalau satu tanggal punya >1 acara. |
| M4 | Jam acara + alamat wajib diisi, tampil di jadwal supaya bisa atur jam berangkat. |
| Tes food | Pelanggan bisa centang "minta tes food" saat pesan. |
| Bayar transfer/cash | Bayar langsung lunas. Pelanggan upload foto bukti transfer, admin verifikasi. Bayar cash dicatat admin. |

## 4. Aktor (2 peran)

- **Admin (Pemilik):** kelola menu & kategori, lihat dan ubah status pesanan, verifikasi pembayaran, lihat jadwal acara.
- **Pelanggan:** daftar/login, lihat & cari menu, buat pesanan, upload bukti bayar, pantau status pesanan.

(Opsional untuk nilai inovasi: peran **Sopir** yang cuma lihat jadwal kirim & tandai "terkirim".)

## 5. Kebutuhan fungsional

**Pelanggan**
1. Register, login, logout, kelola profil & ganti password
2. Lihat daftar menu per kategori + **search**
3. Lihat detail menu (foto, harga/porsi, deskripsi)
4. Buat pesanan: pilih menu + jumlah porsi, jenis layanan (nasi kotak / prasmanan gedung / prasmanan rumah), tanggal & jam acara, alamat, catatan request, minta tes food
5. Edit / batalkan pesanan selama status masih "Menunggu Konfirmasi"
6. Upload bukti transfer (**unggah gambar**)
7. Lihat riwayat & status pesanan

**Admin**
8. CRUD kategori
9. CRUD menu + upload foto menu (**unggah gambar**)
10. Lihat semua pesanan, cari per nama pelanggan / kode / tanggal, filter status
11. Ubah status pesanan: Menunggu Konfirmasi → Dikonfirmasi → Diproses → Dikirim → Selesai (atau Dibatalkan)
12. Verifikasi pembayaran (transfer) atau catat pembayaran cash
13. Lihat jadwal acara per tanggal dengan peringatan acara bentrok di hari yang sama

## 6. Kebutuhan non-fungsional

- Login pakai token (JWT), password di-hash (bcrypt)
- Semua respons API format sama: `{ "success": true, "message": "...", "data": ... }`
- Validasi input di Android dan di API
- Loading & pesan error di setiap layar yang ambil data
- Jalan di server lokal (laptop) + emulator/HP satu jaringan

## 7. Daftar screen (Android)

| # | Screen | Peran |
|---|---|---|
| 1 | Splash (cek token) | Semua |
| 2 | Login | Semua |
| 3 | Register | Pelanggan |
| 4 | Beranda: daftar menu + search | Pelanggan |
| 5 | Detail menu | Pelanggan |
| 6 | Form pesanan | Pelanggan |
| 7 | Pesanan saya | Pelanggan |
| 8 | Detail pesanan + upload bukti bayar | Pelanggan |
| 9 | Dashboard admin: ringkasan + jadwal acara | Admin |
| 10 | Kelola menu (list + form tambah/edit + foto) | Admin |
| 11 | Kelola pesanan (list + search/filter) | Admin |
| 12 | Detail pesanan admin (ubah status, verifikasi bayar) | Admin |
| 13 | Akun saya: ubah profil & ganti password | Semua |

## 8. Rancangan database (MySQL, 6 tabel berelasi)

```mermaid
erDiagram
    users ||--o{ orders : membuat
    categories ||--o{ menus : berisi
    orders ||--|{ order_items : memiliki
    menus ||--o{ order_items : dipesan
    orders ||--o{ payments : dibayar
    users ||--o{ payments : memverifikasi

    users {
        int id PK
        varchar name
        varchar email UK
        varchar phone
        varchar password_hash
        enum role "admin, pelanggan"
        datetime created_at
    }
    categories {
        int id PK
        varchar name
    }
    menus {
        int id PK
        int category_id FK
        varchar name
        text description
        int price_per_portion
        varchar image_url
        boolean is_available
    }
    orders {
        int id PK
        varchar order_code UK
        int user_id FK
        enum service_type "nasi_kotak, prasmanan_gedung, prasmanan_rumah"
        varchar event_name
        date event_date
        time event_time
        text address
        int total_portions
        int total_price
        text notes
        boolean tes_food
        enum status
        datetime created_at
    }
    order_items {
        int id PK
        int order_id FK
        int menu_id FK
        int qty
        int price
    }
    payments {
        int id PK
        int order_id FK
        int amount
        enum method "transfer, cash"
        varchar proof_image_url
        enum status "menunggu, diterima, ditolak"
        int verified_by FK
        datetime paid_at
    }
```

## 9. Daftar endpoint REST API (Express.js), 25 endpoint

Semua kecuali register/login butuh header `Authorization: Bearer <token>`.

| # | Method | Endpoint | Akses | Fungsi |
|---|---|---|---|---|
| 1 | POST | /api/auth/register | Publik | Daftar pelanggan |
| 2 | POST | /api/auth/login | Publik | Login, dapat token |
| 3 | GET | /api/auth/me | Login | Data user yang login |
| 4 | POST | /api/auth/logout | Login | Logout |
| 5 | GET | /api/categories | Login | Daftar kategori |
| 6 | POST | /api/categories | Admin | Tambah kategori |
| 7 | PUT | /api/categories/:id | Admin | Ubah kategori |
| 8 | DELETE | /api/categories/:id | Admin | Hapus kategori |
| 9 | GET | /api/menus?search=&category_id= | Login | Daftar + cari menu |
| 10 | GET | /api/menus/:id | Login | Detail menu |
| 11 | POST | /api/menus | Admin | Tambah menu + foto (multipart) |
| 12 | PUT | /api/menus/:id | Admin | Ubah menu + foto |
| 13 | DELETE | /api/menus/:id | Admin | Hapus menu |
| 14 | GET | /api/orders?search=&status=&date= | Login | Pelanggan: pesanan sendiri. Admin: semua |
| 15 | GET | /api/orders/:id | Login | Detail pesanan |
| 16 | POST | /api/orders | Pelanggan | Buat pesanan |
| 17 | PUT | /api/orders/:id | Pelanggan | Ubah pesanan (selama belum dikonfirmasi) |
| 18 | DELETE | /api/orders/:id | Pelanggan/Admin | Batalkan pesanan |
| 19 | PATCH | /api/orders/:id/status | Admin | Ubah status pesanan |
| 20 | POST | /api/orders/:id/payments | Login | Upload bukti transfer / catat cash |
| 21 | GET | /api/orders/:id/payments | Login | Riwayat pembayaran pesanan |
| 22 | PUT | /api/payments/:id/verify | Admin | Terima/tolak pembayaran |
| 23 | GET | /api/schedule?month=2026-12 | Admin | Jadwal acara per tanggal + tanda bentrok |
| 24 | GET | /api/dashboard | Admin | Ringkasan: pesanan baru, acara minggu ini, pendapatan bulan ini |
| 25 | PUT | /api/auth/me | Login | Ubah profil sendiri (nama, email, telepon) & ganti password opsional |

## 10. Use case (ringkas)

- **Pelanggan:** Register, Login, Logout, Kelola Profil & Password, Melihat Menu, Mencari Menu, Membuat Pesanan, Mengubah/Membatalkan Pesanan, Upload Bukti Bayar, Melihat Status Pesanan
- **Admin:** Login, Logout, Kelola Profil & Password, Kelola Kategori, Kelola Menu, Melihat & Mencari Pesanan, Mengubah Status Pesanan, Verifikasi Pembayaran, Melihat Jadwal Acara
- Relasi `<<include>>`: semua use case selain Register/Login include **Login**.

## 11. Asumsi yang dipakai (disepakati kelompok, 8 Des 2026)

1. **Minimal pesanan & batas waktu** (asumsi kelompok, bukan dari Ibu):
   - Nasi kotak: minimal **30 porsi**, pesan paling lambat **H-3**
   - Prasmanan (gedung/rumah): minimal **100 porsi**, pesan paling lambat **H-14**
   - Divalidasi di form pesanan (Android) dan di API (`POST /api/orders`)
2. **Pembayaran langsung lunas** (tanpa DP). Satu pesanan = satu pembayaran sebesar `total_price`. Status pesanan baru bisa "Dikonfirmasi" setelah pembayaran diterima admin.
3. **Menu & harga pakai placeholder** dulu (lihat tabel di bawah), nanti bisa diganti data asli tanpa ubah kode.
4. **Nama usaha boleh dipakai** di laporan dan demo.
5. Request menu sendiri cukup ditulis di **catatan pesanan**.

### Data placeholder (seed database)

| Kategori | Menu | Harga/porsi |
|---|---|---|
| Paket Nasi Kotak | Nasi Kotak Ayam Goreng | Rp25.000 |
| Paket Nasi Kotak | Nasi Kotak Ayam Bakar | Rp27.000 |
| Paket Nasi Kotak | Nasi Kotak Rendang | Rp32.000 |
| Paket Prasmanan | Prasmanan Paket Melati (4 lauk) | Rp45.000 |
| Paket Prasmanan | Prasmanan Paket Mawar (5 lauk + dessert) | Rp55.000 |
| Paket Prasmanan | Prasmanan Paket Anggrek (6 lauk + dessert + stall) | Rp70.000 |
| Tambahan | Es Buah | Rp8.000 |
| Tambahan | Puding | Rp6.000 |

## 12. Batasan

- Manajemen pegawai, stok bahan baku, dan rute pengiriman tidak termasuk.
- Tidak ada payment gateway; pembayaran diverifikasi manual oleh admin.
- Server berjalan lokal sesuai ketentuan tubes.
