package reservasi.server;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import reservasi.common.Booking;
import reservasi.common.Protocol;
import reservasi.common.ScheduleItem;

/**
 * Deteksi bentrok jadwal.
 *
 * Dua rentang waktu [s1, e1) dan [s2, e2) dianggap BENTROK jika:  s1 < e2  DAN  e1 > s2
 * Contoh: 08:00-10:00 vs 10:00-12:00 tidak bentrok (bersebelahan), 08:00-10:00 vs 09:30-11:00 bentrok.
 *
 * Yang dicek:
 *   1. Jadwal kuliah rutin (recurring_schedules) sesuai hari & masa berlaku.
 *   2. Peminjaman lain yang sudah APPROVED pada ruang & tanggal yang sama.
 */
public class ConflictChecker {

    private final RecurringScheduleDao recurringDao;
    private final BookingDao bookingDao;

    public ConflictChecker(RecurringScheduleDao recurringDao, BookingDao bookingDao) {
        this.recurringDao = recurringDao;
        this.bookingDao = bookingDao;
    }

    /** @return deskripsi bentrok pertama yang ditemukan, atau null jika aman. */
    public String findConflict(int roomId, LocalDate date, LocalTime start, LocalTime end, int excludeBookingId)
            throws SQLException {
        List<ScheduleItem> routine = recurringDao.findOverlapping(roomId, date, start, end);
        if (!routine.isEmpty()) {
            ScheduleItem r = routine.get(0);
            return "Bentrok dengan jadwal kuliah rutin: " + r.getTitle()
                    + " (" + r.getStartTime() + "-" + r.getEndTime() + ")";
        }
        List<Booking> approved = bookingDao.findOverlapping(roomId, date, start, end,
                Protocol.STATUS_APPROVED, excludeBookingId);
        if (!approved.isEmpty()) {
            Booking b = approved.get(0);
            return "Bentrok dengan peminjaman #" + b.getId() + " \"" + b.getActivity() + "\" ("
                    + b.timeRange() + ") yang sudah disetujui";
        }
        return null;
    }

    /** Fungsi murni untuk cek irisan waktu, dipakai juga di unit test sederhana. */
    public static boolean overlaps(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        return s1.isBefore(e2) && e1.isAfter(s2);
    }
}
