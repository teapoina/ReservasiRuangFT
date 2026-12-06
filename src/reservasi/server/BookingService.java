package reservasi.server;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import reservasi.common.Booking;
import reservasi.common.Protocol;
import reservasi.common.Room;
import reservasi.common.ScheduleItem;

/**
 * Logika bisnis reservasi.
 *
 * Bagian "cek bentrok lalu simpan/update" dibungkus synchronized(scheduleLock).
 * Tanpa lock, dua thread ClientStreamHandler bisa sama-sama lolos cek bentrok
 * di waktu yang hampir bersamaan lalu sama-sama menyimpan (race condition / check-then-act).
 * Dengan lock, hanya satu thread yang boleh berada di critical section pada satu waktu.
 */
public class BookingService {

    public static final LocalTime OPEN_TIME = LocalTime.of(7, 0);
    public static final LocalTime CLOSE_TIME = LocalTime.of(21, 0);

    private final Object scheduleLock = new Object();

    private final RoomDao roomDao;
    private final BookingDao bookingDao;
    private final RecurringScheduleDao recurringDao;
    private final ConflictChecker checker;

    public BookingService(RoomDao roomDao, BookingDao bookingDao, RecurringScheduleDao recurringDao) {
        this.roomDao = roomDao;
        this.bookingDao = bookingDao;
        this.recurringDao = recurringDao;
        this.checker = new ConflictChecker(recurringDao, bookingDao);
    }

    // ------------------------------------------------------------------ pengajuan
    public OperationResult submitBooking(UserAccount user, int roomId, String dateStr, String startStr,
                                         String endStr, String activity, int participants) throws SQLException {
        LocalDate date;
        LocalTime start;
        LocalTime end;
        try {
            date = LocalDate.parse(dateStr);
            start = LocalTime.parse(startStr);
            end = LocalTime.parse(endStr);
        } catch (DateTimeParseException e) {
            return OperationResult.fail("Format tanggal/jam tidak valid (yyyy-MM-dd dan HH:mm)");
        }

        Room room = roomDao.findById(roomId);
        if (room == null) {
            return OperationResult.fail("Ruang tidak ditemukan");
        }
        String invalid = validate(room, date, start, end, activity, participants);
        if (invalid != null) {
            return OperationResult.fail(invalid);
        }

        int newId;
        synchronized (scheduleLock) {
            String conflict = checker.findConflict(roomId, date, start, end, 0);
            if (conflict != null) {
                Log.info("Pengajuan " + user.getUsername() + " DITOLAK sistem: " + conflict);
                return OperationResult.fail(conflict);
            }
            newId = bookingDao.insertPending(user.getId(), roomId, date, start, end, activity.trim(), participants);
        }

        Booking saved = bookingDao.findById(newId);
        int competitors = bookingDao.findOverlapping(roomId, date, start, end, Protocol.STATUS_PENDING, newId).size();
        String msg = "Pengajuan #" + newId + " tersimpan dengan status PENDING. Menunggu keputusan admin.";
        if (competitors > 0) {
            msg += " Catatan: ada " + competitors + " pengajuan lain di slot yang sama, admin akan memilih salah satu.";
        }
        Log.info("Pengajuan baru " + saved);
        return OperationResult.success(msg, saved);
    }

    private String validate(Room room, LocalDate date, LocalTime start, LocalTime end,
                            String activity, int participants) {
        if (date.isBefore(LocalDate.now())) {
            return "Tanggal peminjaman tidak boleh di masa lalu";
        }
        if (!start.isBefore(end)) {
            return "Jam mulai harus lebih awal dari jam selesai";
        }
        if (start.isBefore(OPEN_TIME) || end.isAfter(CLOSE_TIME)) {
            return "Peminjaman hanya bisa di jam operasional " + OPEN_TIME + "-" + CLOSE_TIME;
        }
        if (activity == null || activity.trim().isEmpty()) {
            return "Nama kegiatan wajib diisi";
        }
        if (activity.trim().length() > 150) {
            return "Nama kegiatan maksimal 150 karakter";
        }
        if (participants < 1) {
            return "Jumlah peserta minimal 1";
        }
        if (participants > room.getCapacity()) {
            return "Jumlah peserta (" + participants + ") melebihi kapasitas ruang (" + room.getCapacity() + ")";
        }
        return null;
    }

    // ------------------------------------------------------------------ keputusan admin
    public OperationResult decide(UserAccount admin, int bookingId, String decision, String note)
            throws SQLException {
        if (!Protocol.STATUS_APPROVED.equals(decision) && !Protocol.STATUS_REJECTED.equals(decision)) {
            return OperationResult.fail("Keputusan harus APPROVED atau REJECTED");
        }
        List<Integer> autoRejectedIds = new ArrayList<Integer>();

        synchronized (scheduleLock) {
            Booking b = bookingDao.findById(bookingId);
            if (b == null) {
                return OperationResult.fail("Pengajuan #" + bookingId + " tidak ditemukan");
            }
            if (!Protocol.STATUS_PENDING.equals(b.getStatus())) {
                return OperationResult.fail("Pengajuan #" + bookingId + " sudah diputuskan (" + b.getStatus() + ")");
            }

            LocalDate date = LocalDate.parse(b.getDate());
            LocalTime start = LocalTime.parse(b.getStartTime());
            LocalTime end = LocalTime.parse(b.getEndTime());

            if (Protocol.STATUS_APPROVED.equals(decision)) {
                // Validasi ulang: bisa saja ada booking lain yang baru disetujui setelah pengajuan ini dibuat
                String conflict = checker.findConflict(b.getRoomId(), date, start, end, b.getId());
                if (conflict != null) {
                    return OperationResult.fail("Tidak bisa disetujui. " + conflict);
                }
                bookingDao.updateStatus(bookingId, Protocol.STATUS_APPROVED, note, admin.getId());

                // Pengajuan PENDING lain di slot yang sama otomatis ditolak
                List<Booking> losers = bookingDao.findOverlapping(b.getRoomId(), date, start, end,
                        Protocol.STATUS_PENDING, b.getId());
                for (Booking l : losers) {
                    bookingDao.updateStatus(l.getId(), Protocol.STATUS_REJECTED,
                            "Otomatis ditolak: bentrok dengan peminjaman #" + b.getId() + " yang disetujui", admin.getId());
                    autoRejectedIds.add(l.getId());
                }
            } else {
                bookingDao.updateStatus(bookingId, Protocol.STATUS_REJECTED, note, admin.getId());
            }
        }

        Booking updated = bookingDao.findById(bookingId);
        List<Booking> affected = new ArrayList<Booking>();
        for (Integer id : autoRejectedIds) {
            affected.add(bookingDao.findById(id));
        }
        String msg = "Pengajuan #" + bookingId + " berhasil di-" + decision;
        if (!affected.isEmpty()) {
            msg += ". " + affected.size() + " pengajuan lain yang bentrok otomatis ditolak.";
        }
        Log.info("Keputusan oleh " + admin.getUsername() + ": " + updated);
        return OperationResult.success(msg, updated, affected);
    }

    // ------------------------------------------------------------------ query
    public List<Room> getRooms() throws SQLException {
        return roomDao.findAll();
    }

    public List<ScheduleItem> getSchedule(int roomId, String dateStr) throws SQLException {
        LocalDate date;
        try {
            date = LocalDate.parse(dateStr);
        } catch (DateTimeParseException e) {
            return new ArrayList<ScheduleItem>();
        }
        List<ScheduleItem> items = new ArrayList<ScheduleItem>(recurringDao.findByRoomAndDate(roomId, date));
        for (Booking b : bookingDao.findActiveByRoomAndDate(roomId, date)) {
            items.add(new ScheduleItem(ScheduleItem.SOURCE_BOOKING, b.getStartTime(), b.getEndTime(),
                    "#" + b.getId() + " " + b.getActivity() + " / " + b.getRequesterName(), b.getStatus()));
        }
        Collections.sort(items, new Comparator<ScheduleItem>() {
            @Override
            public int compare(ScheduleItem a, ScheduleItem c) {
                return a.getStartTime().compareTo(c.getStartTime());
            }
        });
        return items;
    }

    public List<Booking> getMyBookings(UserAccount user) throws SQLException {
        return bookingDao.findByUser(user.getId());
    }

    public List<Booking> getPending() throws SQLException {
        return bookingDao.findPending();
    }
}
