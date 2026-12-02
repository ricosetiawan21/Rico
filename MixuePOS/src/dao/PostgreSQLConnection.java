package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Utility class untuk mengelola koneksi JDBC ke PostgreSQL lokal.
 * Database: oop | Schema: mixue | Port: 5432
 */
public final class PostgreSQLConnection {
    private static final String URL = "jdbc:postgresql://localhost:5432/oop?currentSchema=mixue";
    private static final String USER = "wira";
    private static final String PASSWORD = "lala123";

    private PostgreSQLConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Memastikan koneksi PostgreSQL aktif dan dapat menjalankan query sederhana. */
    public static boolean testConnection() throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) == 1;
        }
    }

    public static String getDatabaseInfo() {
        return "localhost:5432/oop (schema: mixue, user: " + USER + ")";
    }
}
