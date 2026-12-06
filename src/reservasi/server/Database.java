package reservasi.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Penyedia koneksi JDBC ke MySQL. Setiap operasi DAO membuka koneksi baru lalu menutupnya (try-with-resources). */
public class Database {

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Dipanggil saat server start untuk memastikan database bisa diakses. */
    public void testConnection() throws SQLException {
        try (Connection c = getConnection()) {
            if (!c.isValid(3)) {
                throw new SQLException("Koneksi database tidak valid");
            }
        }
    }
}
