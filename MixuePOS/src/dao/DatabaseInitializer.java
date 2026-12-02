package dao;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import model.FileManager;
import model.Kasir;
import model.Outlet;
import model.Produk;

/**
 * Inisialisasi otomatis skema, tabel, indeks, dan data awal MixuePOS di PostgreSQL.
 * Bersifat idempoten: aman dijalankan berulang kali setiap aplikasi dimulai.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void ensureInitialized() throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                buatSkemaDanTabel(conn);
                seedDataAwalJikaKosong(conn);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    private static void buatSkemaDanTabel(Connection conn) throws SQLException {
        String[] statements = {
            "CREATE SCHEMA IF NOT EXISTS mixue",
            """
            CREATE TABLE IF NOT EXISTS mixue.outlet (
                id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                nama_outlet text NOT NULL UNIQUE,
                alamat      text NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS mixue.kasir (
                id_kasir text PRIMARY KEY,
                nama     text NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS mixue.produk (
                kode     text PRIMARY KEY,
                kategori text NOT NULL CHECK (kategori IN ('ICECREAM', 'SUNDAE', 'MINUMAN')),
                nama     text NOT NULL,
                harga    numeric(12, 2) NOT NULL CHECK (harga >= 0),
                detail   text NOT NULL
            )
            """,
            """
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
            )
            """,
            """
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
            )
            """,
            "CREATE INDEX IF NOT EXISTS pesanan_id_kasir_idx ON mixue.pesanan (id_kasir)",
            "CREATE INDEX IF NOT EXISTS pesanan_outlet_id_idx ON mixue.pesanan (outlet_id)",
            "CREATE INDEX IF NOT EXISTS pesanan_waktu_pesan_idx ON mixue.pesanan (waktu_pesan DESC)",
            "CREATE INDEX IF NOT EXISTS item_pesanan_nomor_nota_idx ON mixue.item_pesanan (nomor_nota)",
            "CREATE INDEX IF NOT EXISTS item_pesanan_kode_produk_idx ON mixue.item_pesanan (kode_produk)"
        };

        try (Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        }
    }

    private static void seedDataAwalJikaKosong(Connection conn) throws SQLException {
        if (hitungBaris(conn, "mixue.outlet") == 0) {
            Outlet outlet = null;
            try {
                outlet = FileManager.bacaOutlet();
            } catch (IOException ignored) {
            }
            if (outlet == null) {
                outlet = new Outlet(
                        "Mixue Wonosari Nongkojajar",
                        "Jl. Raya Wonosari 8A, Desa/Kelurahan Wonosari, Kecamatan Tutur, Kab. Pasuruan"
                );
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO mixue.outlet (nama_outlet, alamat) VALUES (?, ?) ON CONFLICT (nama_outlet) DO NOTHING")) {
                ps.setString(1, outlet.getNamaOutlet());
                ps.setString(2, outlet.getAlamat());
                ps.executeUpdate();
            }
        }

        if (hitungBaris(conn, "mixue.kasir") == 0) {
            List<Kasir> daftarKasir = null;
            try {
                daftarKasir = FileManager.bacaKasir();
            } catch (IOException ignored) {
            }
            if (daftarKasir == null || daftarKasir.isEmpty()) {
                daftarKasir = List.of(
                        new Kasir("80220180501", "Kasir Wonosari"),
                        new Kasir("80220180502", "Dave")
                );
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO mixue.kasir (id_kasir, nama) VALUES (?, ?) ON CONFLICT (id_kasir) DO NOTHING")) {
                for (Kasir k : daftarKasir) {
                    ps.setString(1, k.getIdKasir());
                    ps.setString(2, k.getNama());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }

        if (hitungBaris(conn, "mixue.produk") == 0) {
            List<Produk> daftarProduk = null;
            try {
                daftarProduk = FileManager.bacaProduk();
            } catch (IOException ignored) {
            }
            if (daftarProduk == null || daftarProduk.isEmpty()) {
                daftarProduk = List.of(
                        new model.IceCream("IC01", "Mixue Ice Cream", 8000, "Mix"),
                        new model.IceCream("IC02", "Ice Cream Toffee", 8000, "Toffee"),
                        new model.IceCream("IC03", "Ice Cream Original", 5000, "Original"),
                        new model.Sundae("SD01", "Boba Sundae", 16000, "Boba"),
                        new model.Sundae("SD02", "Boba Toffee Sundae", 16000, "Boba Toffee"),
                        new model.Sundae("SD03", "Strawberry Sundae", 14000, "Strawberry"),
                        new model.Minuman("MN01", "Lemon Tea", 10000, "Regular"),
                        new model.Minuman("MN02", "Boba Milk Tea", 16000, "Regular"),
                        new model.Minuman("MN03", "Fresh Lemonade", 10000, "Large")
                );
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO mixue.produk (kode, kategori, nama, harga, detail) VALUES (?, ?, ?, ?, ?) ON CONFLICT (kode) DO NOTHING")) {
                for (Produk p : daftarProduk) {
                    ps.setString(1, p.getKode().toUpperCase());
                    ps.setString(2, p.getKategori());
                    ps.setString(3, p.getNama());
                    ps.setBigDecimal(4, BigDecimal.valueOf(p.getHarga()));
                    ps.setString(5, p.getDetail());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    private static long hitungBaris(Connection conn, String tableName) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
