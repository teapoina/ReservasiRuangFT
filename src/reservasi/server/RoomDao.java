package reservasi.server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import reservasi.common.Room;

/** Akses tabel rooms. */
public class RoomDao {

    private final Database db;

    public RoomDao(Database db) {
        this.db = db;
    }

    public List<Room> findAll() throws SQLException {
        List<Room> list = new ArrayList<Room>();
        String sql = "SELECT id, code, name, building, capacity FROM rooms ORDER BY code";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Room findById(int id) throws SQLException {
        String sql = "SELECT id, code, name, building, capacity FROM rooms WHERE id = ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private Room map(ResultSet rs) throws SQLException {
        return new Room(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                rs.getString("building"), rs.getInt("capacity"));
    }
}
