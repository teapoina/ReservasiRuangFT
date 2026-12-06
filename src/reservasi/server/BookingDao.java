package reservasi.server;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import reservasi.common.Booking;
import reservasi.common.Protocol;

/** Akses tabel bookings. */
public class BookingDao {

    private static final String BASE_SELECT =
            "SELECT b.id, b.user_id, u.full_name, b.room_id, r.code, r.name, b.booking_date, "
            + "b.start_time, b.end_time, b.activity, b.participants, b.status, b.admin_note "
            + "FROM bookings b JOIN users u ON u.id = b.user_id JOIN rooms r ON r.id = b.room_id ";

    private final Database db;

    public BookingDao(Database db) {
        this.db = db;
    }

    /** Simpan pengajuan baru berstatus PENDING. @return id booking yang dibuat */
    public int insertPending(int userId, int roomId, LocalDate date, LocalTime start, LocalTime end,
                             String activity, int participants) throws SQLException {
        String sql = "INSERT INTO bookings (user_id, room_id, booking_date, start_time, end_time, activity, participants, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, roomId);
            ps.setDate(3, Date.valueOf(date));
            ps.setTime(4, Time.valueOf(start));
            ps.setTime(5, Time.valueOf(end));
            ps.setString(6, activity);
            ps.setInt(7, participants);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public Booking findById(int id) throws SQLException {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE_SELECT + "WHERE b.id = ?")) {
            ps.setInt(1, id);
            List<Booking> list = readList(ps);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    public List<Booking> findByUser(int userId) throws SQLException {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE_SELECT
                     + "WHERE b.user_id = ? ORDER BY b.booking_date DESC, b.start_time DESC")) {
            ps.setInt(1, userId);
            return readList(ps);
        }
    }

    public List<Booking> findPending() throws SQLException {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE_SELECT
                     + "WHERE b.status = 'PENDING' ORDER BY b.created_at ASC")) {
            return readList(ps);
        }
    }

    /** Booking PENDING & APPROVED pada ruang + tanggal (untuk tabel jadwal). */
    public List<Booking> findActiveByRoomAndDate(int roomId, LocalDate date) throws SQLException {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE_SELECT
                     + "WHERE b.room_id = ? AND b.booking_date = ? AND b.status IN ('PENDING','APPROVED') "
                     + "ORDER BY b.start_time")) {
            ps.setInt(1, roomId);
            ps.setDate(2, Date.valueOf(date));
            return readList(ps);
        }
    }

    /**
     * Cari booking dengan status tertentu yang beririsan waktu dengan [start, end).
     * excludeId dipakai agar booking yang sedang diproses tidak dianggap bentrok dengan dirinya sendiri.
     */
    public List<Booking> findOverlapping(int roomId, LocalDate date, LocalTime start, LocalTime end,
                                         String status, int excludeId) throws SQLException {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE_SELECT
                     + "WHERE b.room_id = ? AND b.booking_date = ? AND b.status = ? "
                     + "AND b.start_time < ? AND b.end_time > ? AND b.id <> ? ORDER BY b.start_time")) {
            ps.setInt(1, roomId);
            ps.setDate(2, Date.valueOf(date));
            ps.setString(3, status);
            ps.setTime(4, Time.valueOf(end));
            ps.setTime(5, Time.valueOf(start));
            ps.setInt(6, excludeId);
            return readList(ps);
        }
    }

    public void updateStatus(int bookingId, String status, String note, Integer adminId) throws SQLException {
        String sql = "UPDATE bookings SET status = ?, admin_note = ?, decided_by = ?, decided_at = CURRENT_TIMESTAMP "
                + "WHERE id = ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, note);
            if (adminId == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, adminId);
            }
            ps.setInt(4, bookingId);
            ps.executeUpdate();
        }
    }

    private List<Booking> readList(PreparedStatement ps) throws SQLException {
        List<Booking> list = new ArrayList<Booking>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Booking b = new Booking();
                b.setId(rs.getInt(1));
                b.setUserId(rs.getInt(2));
                b.setRequesterName(rs.getString(3));
                b.setRoomId(rs.getInt(4));
                b.setRoomCode(rs.getString(5));
                b.setRoomName(rs.getString(6));
                b.setDate(rs.getDate(7).toLocalDate().toString());
                b.setStartTime(RecurringScheduleDao.hhmm(rs.getTime(8)));
                b.setEndTime(RecurringScheduleDao.hhmm(rs.getTime(9)));
                b.setActivity(rs.getString(10));
                b.setParticipants(rs.getInt(11));
                b.setStatus(rs.getString(12));
                b.setAdminNote(Protocol.nz(rs.getString(13)));
                list.add(b);
            }
        }
        return list;
    }
}
