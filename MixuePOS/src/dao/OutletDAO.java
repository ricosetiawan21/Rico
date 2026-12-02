package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Outlet;

/**
 * DAO untuk tabel mixue.outlet.
 */
public class OutletDAO {

    public List<Outlet> getAll() throws SQLException {
        String sql = "SELECT id, nama_outlet, alamat FROM mixue.outlet ORDER BY id";
        List<Outlet> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Outlet(
                        rs.getLong("id"),
                        rs.getString("nama_outlet"),
                        rs.getString("alamat")
                ));
            }
        }
        return list;
    }

    public Outlet getDefaultOutlet() throws SQLException {
        String sql = "SELECT id, nama_outlet, alamat FROM mixue.outlet ORDER BY id LIMIT 1";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new Outlet(
                        rs.getLong("id"),
                        rs.getString("nama_outlet"),
                        rs.getString("alamat")
                );
            }
        }
        return null;
    }

    public long insert(Outlet outlet) throws SQLException {
        String sql = "INSERT INTO mixue.outlet (nama_outlet, alamat) VALUES (?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, outlet.getNamaOutlet().trim());
            ps.setString(2, outlet.getAlamat().trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    outlet.setId(id);
                    return id;
                }
            }
        }
        return 0;
    }

    public boolean update(Outlet outlet) throws SQLException {
        String sql = "UPDATE mixue.outlet SET nama_outlet = ?, alamat = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, outlet.getNamaOutlet().trim());
            ps.setString(2, outlet.getAlamat().trim());
            ps.setLong(3, outlet.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(long id) throws SQLException {
        String sql = "DELETE FROM mixue.outlet WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
