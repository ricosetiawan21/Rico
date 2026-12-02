package dao;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.FileManager;
import model.ItemPesanan;
import model.Kasir;
import model.Outlet;
import model.Pembayaran;
import model.Pesanan;
import model.Produk;
import model.QRIS;
import model.Tunai;

/**
 * DAO untuk tabel mixue.pesanan dan mixue.item_pesanan.
 * Menggunakan transaksi JDBC (commit / rollback) untuk menjaga konsistensi header dan detail pesanan.
 */
public class PesananDAO {

    public int getNextNomorAntrian() throws SQLException {
        String sql = "SELECT COUNT(*) + 1 AS next_no FROM mixue.pesanan";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt("next_no");
        }
    }

    public boolean existsByNomorNota(String nomorNota) throws SQLException {
        String sql = "SELECT 1 FROM mixue.pesanan WHERE nomor_nota = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nomorNota);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void simpanTransaksi(Pesanan pesanan) throws SQLException {
        String struk = pesanan.getStrukTeks();
        String sqlPesanan = """
                INSERT INTO mixue.pesanan
                    (nomor_nota, nomor_antrian, tipe_layanan, waktu_pesan, id_kasir, outlet_id,
                     jumlah_produk, total, metode_bayar, uang_bayar, kembalian, qris_ref, struk_teks)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        String sqlItem = """
                INSERT INTO mixue.item_pesanan
                    (nomor_nota, kode_produk, nama_produk, harga_satuan, kuantitas,
                     spesifikasi, biaya_tambahan, subtotal)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sqlPesanan)) {
                    ps.setString(1, pesanan.getNomorNota());
                    ps.setInt(2, pesanan.getNomorAntrian());
                    ps.setString(3, pesanan.getTipeLayanan());
                    ps.setTimestamp(4, Timestamp.valueOf(pesanan.getWaktuPesan()));
                    ps.setString(5, pesanan.getKasir().getIdKasir());
                    ps.setLong(6, pesanan.getOutlet().getId());
                    ps.setInt(7, pesanan.getJumlahProduk());
                    ps.setBigDecimal(8, BigDecimal.valueOf(pesanan.hitungTotal()));

                    Pembayaran pemb = pesanan.getPembayaran();
                    ps.setString(9, pemb != null ? pemb.getMetode() : "Tunai");
                    ps.setBigDecimal(10, BigDecimal.valueOf(pesanan.getUangBayar()));
                    ps.setBigDecimal(11, BigDecimal.valueOf(pesanan.getKembalian()));
                    if (pemb instanceof QRIS q) {
                        ps.setString(12, q.getIdTransaksi());
                    } else {
                        ps.setNull(12, java.sql.Types.VARCHAR);
                    }
                    ps.setString(13, struk);
                    ps.executeUpdate();
                }

                try (PreparedStatement psItem = conn.prepareStatement(sqlItem)) {
                    for (ItemPesanan item : pesanan.getListItem()) {
                        psItem.setString(1, pesanan.getNomorNota());
                        psItem.setString(2, item.getKodeProduk());
                        psItem.setString(3, item.getNamaProduk());
                        psItem.setBigDecimal(4, BigDecimal.valueOf(item.getHargaSatuan()));
                        psItem.setInt(5, item.getKuantitas());
                        psItem.setString(6, item.getSpesifikasi());
                        psItem.setBigDecimal(7, BigDecimal.valueOf(item.getBiayaTambahan()));
                        psItem.setBigDecimal(8, BigDecimal.valueOf(item.getSubtotal()));
                        psItem.addBatch();
                    }
                    psItem.executeBatch();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }

        // Arsipkan juga struk teks ke data/struk/ (non-kritis)
        try {
            FileManager.simpanStrukFile(pesanan);
        } catch (IOException ignored) {
        }
    }

    public List<Pesanan> getAllRiwayat() throws SQLException {
        String sql = """
                SELECT p.nomor_nota, p.nomor_antrian, p.tipe_layanan, p.waktu_pesan,
                       p.jumlah_produk, p.total, p.metode_bayar, p.uang_bayar, p.kembalian,
                       p.qris_ref, p.struk_teks,
                       k.id_kasir, k.nama AS nama_kasir,
                       o.id AS outlet_id, o.nama_outlet, o.alamat
                FROM mixue.pesanan p
                JOIN mixue.kasir k ON k.id_kasir = p.id_kasir
                JOIN mixue.outlet o ON o.id = p.outlet_id
                ORDER BY p.waktu_pesan DESC
                """;
        List<Pesanan> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Kasir kasir = new Kasir(rs.getString("id_kasir"), rs.getString("nama_kasir"));
                Outlet outlet = new Outlet(
                        rs.getLong("outlet_id"),
                        rs.getString("nama_outlet"),
                        rs.getString("alamat")
                );
                Timestamp ts = rs.getTimestamp("waktu_pesan");
                LocalDateTime waktu = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

                Pesanan pesanan = new Pesanan(
                        rs.getString("nomor_nota"),
                        rs.getInt("nomor_antrian"),
                        rs.getString("tipe_layanan"),
                        waktu,
                        kasir,
                        outlet
                );
                pesanan.setJumlahProdukTersimpan(rs.getInt("jumlah_produk"));
                pesanan.setTotalTersimpan(rs.getBigDecimal("total").doubleValue());
                pesanan.setKembalian(rs.getBigDecimal("kembalian").doubleValue());
                pesanan.setStrukTeks(rs.getString("struk_teks"));

                String metode = rs.getString("metode_bayar");
                if ("QRIS".equalsIgnoreCase(metode)) {
                    String qrisRef = rs.getString("qris_ref");
                    pesanan.setPembayaran(new QRIS(qrisRef != null ? qrisRef : "-"));
                } else {
                    pesanan.setPembayaran(new Tunai(rs.getBigDecimal("uang_bayar").doubleValue()));
                }
                list.add(pesanan);
            }
        }
        return list;
    }

    public List<ItemPesanan> getItemsByNomorNota(String nomorNota) throws SQLException {
        String sql = """
                SELECT i.kode_produk, i.nama_produk, i.harga_satuan, i.kuantitas,
                       i.spesifikasi, i.biaya_tambahan,
                       pr.kode, pr.kategori, pr.nama, pr.harga, pr.detail
                FROM mixue.item_pesanan i
                LEFT JOIN mixue.produk pr ON pr.kode = i.kode_produk
                WHERE i.nomor_nota = ?
                ORDER BY i.id
                """;
        List<ItemPesanan> items = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nomorNota);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Produk produk = rs.getString("kode") != null ? ProdukDAO.mapRow(rs) : null;
                    items.add(new ItemPesanan(
                            produk,
                            rs.getString("kode_produk"),
                            rs.getString("nama_produk"),
                            rs.getBigDecimal("harga_satuan").doubleValue(),
                            rs.getInt("kuantitas"),
                            rs.getString("spesifikasi"),
                            rs.getBigDecimal("biaya_tambahan").doubleValue()
                    ));
                }
            }
        }
        return items;
    }

    public double[] getRingkasanStatistik() throws SQLException {
        String sql = """
                SELECT COUNT(*) AS jml_transaksi,
                       COALESCE(SUM(jumlah_produk), 0) AS total_item,
                       COALESCE(SUM(total), 0) AS total_omzet
                FROM mixue.pesanan
                """;
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new double[]{
                    rs.getLong("jml_transaksi"),
                    rs.getLong("total_item"),
                    rs.getBigDecimal("total_omzet").doubleValue()
            };
        }
    }

    public boolean deleteByNomorNota(String nomorNota) throws SQLException {
        String sql = "DELETE FROM mixue.pesanan WHERE nomor_nota = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nomorNota);
            return ps.executeUpdate() > 0;
        }
    }
}
