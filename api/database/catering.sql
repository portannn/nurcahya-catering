-- ============================================================================
-- database/catering.sql
-- Skema database aplikasi Catering (6 tabel, sesuai ERD bagian 8 dokumen)
-- + data awal: 1 akun admin, 3 kategori, 8 menu placeholder (bagian 11 dokumen).
--
-- Cara pakai: import lewat phpMyAdmin (lihat README.md).
-- PERHATIAN: mengimpor ulang file ini akan MENGHAPUS & membuat ulang semua tabel
-- (data lama hilang). Berguna untuk reset data saat latihan/demo.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS catering
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE catering;

-- Hapus tabel lama dari yang paling "bergantung" dulu (urutan terbalik dari pembuatan)
-- supaya tidak terhalang foreign key.
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS menus;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. users : akun admin & pelanggan
-- ----------------------------------------------------------------------------
CREATE TABLE users (
  id            INT UNSIGNED NOT NULL AUTO_INCREMENT,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(100) NOT NULL,
  phone         VARCHAR(20)  NULL,
  password_hash VARCHAR(255) NOT NULL,            -- hasil bcrypt, bukan password asli
  role          ENUM('admin','pelanggan') NOT NULL DEFAULT 'pelanggan',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email)               -- email tidak boleh kembar
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. categories : kategori menu (Paket Nasi Kotak, Paket Prasmanan, Tambahan)
-- ----------------------------------------------------------------------------
CREATE TABLE categories (
  id   INT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. menus : daftar menu & harga per porsi
-- ----------------------------------------------------------------------------
CREATE TABLE menus (
  id               INT UNSIGNED NOT NULL AUTO_INCREMENT,
  category_id      INT UNSIGNED NOT NULL,
  name             VARCHAR(150) NOT NULL,
  description      TEXT NULL,
  price_per_portion INT UNSIGNED NOT NULL,        -- rupiah, tanpa desimal
  image_url        VARCHAR(255) NULL,             -- mis. /uploads/1733640000-123.jpg
  is_available     TINYINT(1) NOT NULL DEFAULT 1, -- 1 = tersedia, 0 = tidak
  PRIMARY KEY (id),
  -- Kategori yang masih punya menu tidak bisa dihapus (RESTRICT)
  CONSTRAINT fk_menus_category FOREIGN KEY (category_id)
    REFERENCES categories (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. orders : data pesanan (header)
-- ----------------------------------------------------------------------------
CREATE TABLE orders (
  id             INT UNSIGNED NOT NULL AUTO_INCREMENT,
  order_code     VARCHAR(30) NOT NULL,            -- kode unik, mis. ORD-20261208-001
  user_id        INT UNSIGNED NOT NULL,           -- pelanggan yang memesan
  service_type   ENUM('nasi_kotak','prasmanan_gedung','prasmanan_rumah') NOT NULL,
  event_name     VARCHAR(150) NULL,               -- mis. "Pernikahan Andi & Sari"
  event_date     DATE NOT NULL,
  event_time     TIME NOT NULL,
  address        TEXT NOT NULL,
  total_portions INT UNSIGNED NOT NULL,
  total_price    INT UNSIGNED NOT NULL,
  notes          TEXT NULL,                       -- catatan / request menu sendiri
  tes_food       TINYINT(1) NOT NULL DEFAULT 0,   -- 1 = minta tes food
  payment_method ENUM('transfer','cash') NOT NULL DEFAULT 'transfer',
  status         ENUM('menunggu_konfirmasi','diproses','dikirim','selesai','dibatalkan')
                 NOT NULL DEFAULT 'menunggu_konfirmasi',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_orders_code (order_code),
  KEY idx_orders_event_date (event_date),         -- mempercepat jadwal acara per tanggal
  CONSTRAINT fk_orders_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. order_items : rincian menu di setiap pesanan
-- ----------------------------------------------------------------------------
CREATE TABLE order_items (
  id       INT UNSIGNED NOT NULL AUTO_INCREMENT,
  order_id INT UNSIGNED NOT NULL,
  menu_id  INT UNSIGNED NOT NULL,
  qty      INT UNSIGNED NOT NULL,                 -- jumlah porsi
  price    INT UNSIGNED NOT NULL,                 -- harga/porsi SAAT dipesan (kalau harga menu berubah, pesanan lama tetap)
  PRIMARY KEY (id),
  -- Pesanan dihapus -> rinciannya ikut terhapus (CASCADE)
  CONSTRAINT fk_items_order FOREIGN KEY (order_id)
    REFERENCES orders (id) ON DELETE CASCADE ON UPDATE CASCADE,
  -- Menu yang pernah dipesan tidak bisa dihapus (RESTRICT); gunakan is_available = 0
  CONSTRAINT fk_items_menu FOREIGN KEY (menu_id)
    REFERENCES menus (id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 6. payments : pembayaran pesanan (transfer / cash)
-- ----------------------------------------------------------------------------
CREATE TABLE payments (
  id              INT UNSIGNED NOT NULL AUTO_INCREMENT,
  order_id        INT UNSIGNED NOT NULL,
  amount          INT UNSIGNED NOT NULL,
  method          ENUM('transfer','cash') NOT NULL,
  proof_image_url VARCHAR(255) NULL,              -- foto bukti transfer (kosong kalau cash)
  status          ENUM('menunggu','diterima','ditolak') NOT NULL DEFAULT 'menunggu',
  verified_by     INT UNSIGNED NULL,              -- admin yang memverifikasi
  paid_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_payments_order FOREIGN KEY (order_id)
    REFERENCES orders (id) ON DELETE CASCADE ON UPDATE CASCADE,
  -- Kalau akun admin dihapus, riwayat pembayaran tetap ada (verified_by jadi NULL)
  CONSTRAINT fk_payments_verifier FOREIGN KEY (verified_by)
    REFERENCES users (id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- DATA AWAL
-- ============================================================================

-- Akun admin. Email : admin@catering.com | Password : admin123
-- (password_hash di bawah adalah hasil bcrypt dari "admin123"; ganti setelah demo bila perlu)
INSERT INTO users (name, email, phone, password_hash, role) VALUES
('Admin Catering', 'admin@catering.com', '081234567890',
 '$2b$10$I2spqqJWCLR3BCADm7KdGe7yA35XDQQJrOMmKyZAHUwWcNOqND59y', 'admin');

-- Kategori (id 1-3)
INSERT INTO categories (id, name) VALUES
(1, 'Paket Nasi Kotak'),
(2, 'Paket Prasmanan'),
(3, 'Tambahan');

-- 8 menu placeholder (bagian 11 dokumen). Harga boleh diganti dengan data asli nanti.
INSERT INTO menus (category_id, name, description, price_per_portion, image_url, is_available) VALUES
(1, 'Nasi Kotak Ayam Goreng', 'Nasi putih, ayam goreng, sayur, sambal, dan kerupuk.', 25000, NULL, 1),
(1, 'Nasi Kotak Ayam Bakar',  'Nasi putih, ayam bakar bumbu kecap, sayur, sambal, dan kerupuk.', 27000, NULL, 1),
(1, 'Nasi Kotak Rendang',     'Nasi putih, rendang sapi, sayur, sambal, dan kerupuk.', 32000, NULL, 1),
(2, 'Prasmanan Paket Melati (4 lauk)', 'Paket prasmanan dengan 4 pilihan lauk.', 45000, NULL, 1),
(2, 'Prasmanan Paket Mawar (5 lauk + dessert)', 'Paket prasmanan dengan 5 pilihan lauk dan dessert.', 55000, NULL, 1),
(2, 'Prasmanan Paket Anggrek (6 lauk + dessert + stall)', 'Paket prasmanan dengan 6 pilihan lauk, dessert, dan stall.', 70000, NULL, 1),
(3, 'Es Buah', 'Es buah segar sebagai tambahan paket.', 8000, NULL, 1),
(3, 'Puding',  'Puding sebagai tambahan paket.', 6000, NULL, 1);
