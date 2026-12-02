package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Kasir;

/**
 * DAO untuk tabel mixue.kasir.
 */
public class KasirDAO {

    public List<Kasir> getAll() throws SQLException {
        String sql = "SELECT id_kasir, nama FROM mixue.kasir ORDER BY id_kasir";
        List<Kasir> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Kasir(rs.getString("id_kasir"), rs.getString("nama")));
            }
        }
        return list;
    }

    public Kasir findById(String idKasir) throws SQLException {
        String sql = "SELECT id_kasir, nama FROM mixue.kasir WHERE id_kasir = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idKasir.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Kasir(rs.getString("id_kasir"), rs.getString("nama"));
                }
            }
        }
        return null;
    }

    public boolean insert(Kasir kasir) throws SQLException {
        String sql = "INSERT INTO mixue.kasir (id_kasir, nama) VALUES (?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kasir.getIdKasir().trim());
            ps.setString(2, kasir.getNama().trim());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean update(String idLama, Kasir kasir) throws SQLException {
        String sql = "UPDATE mixue.kasir SET id_kasir = ?, nama = ? WHERE id_kasir = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kasir.getIdKasir().trim());
            ps.setString(2, kasir.getNama().trim());
            ps.setString(3, idLama.trim());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(String idKasir) throws SQLException {
        String sql = "DELETE FROM mixue.kasir WHERE id_kasir = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idKasir.trim());
            return ps.executeUpdate() > 0;
        }
    }
}
