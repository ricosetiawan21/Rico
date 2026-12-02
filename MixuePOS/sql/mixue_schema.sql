-- =====================================================================
-- Skema Database PostgreSQL untuk Sistem Kasir Mixue (MixuePOS)
-- Database : oop
-- Schema   : mixue
-- User     : wira
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS mixue;

-- 1. Tabel Outlet
CREATE TABLE IF NOT EXISTS mixue.outlet (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama_outlet text NOT NULL UNIQUE,
    alamat      text NOT NULL
);

-- 2. Tabel Kasir
CREATE TABLE IF NOT EXISTS mixue.kasir (
    id_kasir text PRIMARY KEY,
    nama     text NOT NULL
);

-- 3. Tabel Produk (Single Table Inheritance: ICECREAM, SUNDAE, MINUMAN)
CREATE TABLE IF NOT EXISTS mixue.produk (
    kode     text PRIMARY KEY,
    kategori text NOT NULL CHECK (kategori IN ('ICECREAM', 'SUNDAE', 'MINUMAN')),
    nama     text NOT NULL,
    harga    numeric(12, 2) NOT NULL CHECK (harga >= 0),
    detail   text NOT NULL
);

-- 4. Tabel Pesanan (Header Transaksi)
CREATE TABLE IF NOT EXISTS mixue.pesanan (
    nomor_nota    text PRIMARY KEY,
    nomor_antrian integer NOT NULL CHECK (nomor_antrian > 0),
    tipe_layanan  text NOT NULL CHECK (tipe_layanan IN ('DINE IN', 'TAKE AWAY')),
    waktu_pesan   timestamptz NOT NULL DEFAULT now(),
    id_kasir      text NOT NULL REFERENCES mixue.kasir(id_kasir) ON UPDATE CASCADE ON DELETE RESTRICT,
    outlet_id     bigint NOT NULL REFERENCES mixue.outlet(id) ON UPDATE CASCADE ON DELETE RESTRICT,
    jumlah_produk integer NOT NULL CHECK (jumlah_produk > 0),
    total         numeric(12, 2) NOT NULL CHECK (total >= 0),
    metode_bayar  text NOT NULL CHECK (metode_bayar IN ('Tunai', 'QRIS')),
    uang_bayar    numeric(12, 2) NOT NULL CHECK (uang_bayar >= 0),
    kembalian     numeric(12, 2) NOT NULL CHECK (kembalian >= 0),
    qris_ref      text,
    struk_teks    text NOT NULL
);

-- 5. Tabel Item Pesanan (Detail Transaksi)
CREATE TABLE IF NOT EXISTS mixue.item_pesanan (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nomor_nota     text NOT NULL REFERENCES mixue.pesanan(nomor_nota) ON UPDATE CASCADE ON DELETE CASCADE,
    kode_produk    text NOT NULL REFERENCES mixue.produk(kode) ON UPDATE CASCADE ON DELETE RESTRICT,
    nama_produk    text NOT NULL,
    harga_satuan   numeric(12, 2) NOT NULL CHECK (harga_satuan >= 0),
    kuantitas      integer NOT NULL CHECK (kuantitas > 0),
    spesifikasi    text NOT NULL DEFAULT '',
    biaya_tambahan numeric(12, 2) NOT NULL DEFAULT 0 CHECK (biaya_tambahan >= 0),
    subtotal       numeric(12, 2) NOT NULL CHECK (subtotal >= 0)
);

-- 6. Indeks Foreign Key & Query Performa
CREATE INDEX IF NOT EXISTS pesanan_id_kasir_idx ON mixue.pesanan (id_kasir);
CREATE INDEX IF NOT EXISTS pesanan_outlet_id_idx ON mixue.pesanan (outlet_id);
CREATE INDEX IF NOT EXISTS pesanan_waktu_pesan_idx ON mixue.pesanan (waktu_pesan DESC);
CREATE INDEX IF NOT EXISTS item_pesanan_nomor_nota_idx ON mixue.item_pesanan (nomor_nota);
CREATE INDEX IF NOT EXISTS item_pesanan_kode_produk_idx ON mixue.item_pesanan (kode_produk);

-- 7. Data Awal (Seed Data)
INSERT INTO mixue.outlet (nama_outlet, alamat)
VALUES (
    'Mixue Wonosari Nongkojajar',
    'Jl. Raya Wonosari 8A, Desa/Kelurahan Wonosari, Kecamatan Tutur, Kab. Pasuruan'
)
ON CONFLICT (nama_outlet) DO NOTHING;

INSERT INTO mixue.kasir (id_kasir, nama) VALUES
    ('80220180501', 'Kasir Wonosari'),
    ('80220180502', 'Dave')
ON CONFLICT (id_kasir) DO NOTHING;

INSERT INTO mixue.produk (kode, kategori, nama, harga, detail) VALUES
    ('IC01', 'ICECREAM', 'Mixue Ice Cream',    8000,  'Mix'),
    ('IC02', 'ICECREAM', 'Ice Cream Toffee',   8000,  'Toffee'),
    ('IC03', 'ICECREAM', 'Ice Cream Original', 5000,  'Original'),
    ('SD01', 'SUNDAE',   'Boba Sundae',        16000, 'Boba'),
    ('SD02', 'SUNDAE',   'Boba Toffee Sundae', 16000, 'Boba Toffee'),
    ('SD03', 'SUNDAE',   'Strawberry Sundae',  14000, 'Strawberry'),
    ('MN01', 'MINUMAN',  'Lemon Tea',          10000, 'Regular'),
    ('MN02', 'MINUMAN',  'Boba Milk Tea',      16000, 'Regular'),
    ('MN03', 'MINUMAN',  'Fresh Lemonade',     10000, 'Large')
ON CONFLICT (kode) DO NOTHING;
