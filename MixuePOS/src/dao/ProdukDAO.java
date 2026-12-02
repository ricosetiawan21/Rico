package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.IceCream;
import model.Minuman;
import model.Produk;
import model.Sundae;

/**
 * DAO untuk tabel mixue.produk.
 * Mengonversi baris tabel ke subclass Produk (IceCream / Sundae / Minuman) secara polimorfik.
 */
public class ProdukDAO {

    public List<Produk> getAll() throws SQLException {
        String sql = "SELECT kode, kategori, nama, harga, detail FROM mixue.produk ORDER BY kategori, kode";
        List<Produk> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Produk> findByKategori(String kategori) throws SQLException {
        String sql = "SELECT kode, kategori, nama, harga, detail FROM mixue.produk WHERE kategori = ? ORDER BY kode";
        List<Produk> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kategori.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Produk findByKode(String kode) throws SQLException {
        String sql = "SELECT kode, kategori, nama, harga, detail FROM mixue.produk WHERE UPPER(kode) = UPPER(?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public boolean insert(Produk p) throws SQLException {
        String sql = "INSERT INTO mixue.produk (kode, kategori, nama, harga, detail) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getKode().trim().toUpperCase());
            ps.setString(2, p.getKategori());
            ps.setString(3, p.getNama().trim());
            ps.setBigDecimal(4, BigDecimal.valueOf(p.getHarga()));
            ps.setString(5, p.getDetail().trim());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean update(String kodeLama, Produk p) throws SQLException {
        String sql = "UPDATE mixue.produk SET kode = ?, kategori = ?, nama = ?, harga = ?, detail = ? "
                   + "WHERE UPPER(kode) = UPPER(?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getKode().trim().toUpperCase());
            ps.setString(2, p.getKategori());
            ps.setString(3, p.getNama().trim());
            ps.setBigDecimal(4, BigDecimal.valueOf(p.getHarga()));
            ps.setString(5, p.getDetail().trim());
            ps.setString(6, kodeLama.trim());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(String kode) throws SQLException {
        String sql = "DELETE FROM mixue.produk WHERE UPPER(kode) = UPPER(?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode.trim());
            return ps.executeUpdate() > 0;
        }
    }

    public static Produk mapRow(ResultSet rs) throws SQLException {
        String kode = rs.getString("kode");
        String kategori = rs.getString("kategori");
        String nama = rs.getString("nama");
        double harga = rs.getBigDecimal("harga").doubleValue();
        String detail = rs.getString("detail");

        return switch (kategori.toUpperCase()) {
            case "ICECREAM" -> new IceCream(kode, nama, harga, detail);
            case "SUNDAE" -> new Sundae(kode, nama, harga, detail);
            case "MINUMAN" -> new Minuman(kode, nama, harga, detail);
            default -> throw new SQLException("Kategori produk tidak dikenal di database: " + kategori);
        };
    }
}
