package reservasi.server;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import reservasi.common.ScheduleItem;

/** Akses tabel recurring_schedules (jadwal kuliah rutin). */
public class RecurringScheduleDao {

    private final Database db;

    public RecurringScheduleDao(Database db) {
        this.db = db;
    }

    /**
     * Cari jadwal rutin yang beririsan dengan rentang [start, end) di ruang & tanggal tertentu.
     * Aturan irisan: mulaiBaru < selesaiLama DAN selesaiBaru > mulaiLama.
     */
    public List<ScheduleItem> findOverlapping(int roomId, LocalDate date, LocalTime start, LocalTime end)
            throws SQLException {
        String sql = "SELECT start_time, end_time, course_name, lecturer FROM recurring_schedules "
                + "WHERE room_id = ? AND day_of_week = ? AND ? BETWEEN valid_from AND valid_until "
                + "AND start_time < ? AND end_time > ? ORDER BY start_time";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, date.getDayOfWeek().getValue()); // 1 = Senin ... 7 = Minggu
            ps.setDate(3, Date.valueOf(date));
            ps.setTime(4, Time.valueOf(end));
            ps.setTime(5, Time.valueOf(start));
            return readItems(ps);
        }
    }

    /** Semua jadwal rutin pada ruang & tanggal tertentu (untuk ditampilkan di tabel jadwal). */
    public List<ScheduleItem> findByRoomAndDate(int roomId, LocalDate date) throws SQLException {
        String sql = "SELECT start_time, end_time, course_name, lecturer FROM recurring_schedules "
                + "WHERE room_id = ? AND day_of_week = ? AND ? BETWEEN valid_from AND valid_until "
                + "ORDER BY start_time";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, date.getDayOfWeek().getValue());
            ps.setDate(3, Date.valueOf(date));
            return readItems(ps);
        }
    }

    private List<ScheduleItem> readItems(PreparedStatement ps) throws SQLException {
        List<ScheduleItem> list = new ArrayList<ScheduleItem>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ScheduleItem(ScheduleItem.SOURCE_RUTIN,
                        hhmm(rs.getTime("start_time")), hhmm(rs.getTime("end_time")),
                        rs.getString("course_name") + " / " + rs.getString("lecturer"),
                        "KULIAH"));
            }
        }
        return list;
    }

    static String hhmm(Time t) {
        return t.toLocalTime().toString().substring(0, 5);
    }
}
