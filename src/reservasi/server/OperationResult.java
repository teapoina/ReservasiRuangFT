package reservasi.server;

import java.util.ArrayList;
import java.util.List;

import reservasi.common.Booking;

/** Hasil sebuah operasi bisnis (pengajuan / keputusan admin). */
public class OperationResult {

    private final boolean ok;
    private final String message;
    private final Booking booking;
    /** Booking lain yang ikut berubah, misalnya PENDING yang otomatis ditolak karena bentrok. */
    private final List<Booking> affected;

    private OperationResult(boolean ok, String message, Booking booking, List<Booking> affected) {
        this.ok = ok;
        this.message = message;
        this.booking = booking;
        this.affected = affected;
    }

    public static OperationResult success(String message, Booking booking, List<Booking> affected) {
        return new OperationResult(true, message, booking, affected);
    }

    public static OperationResult success(String message, Booking booking) {
        return success(message, booking, new ArrayList<Booking>());
    }

    public static OperationResult fail(String message) {
        return new OperationResult(false, message, null, new ArrayList<Booking>());
    }

    public boolean isOk() { return ok; }
    public String getMessage() { return message; }
    public Booking getBooking() { return booking; }
    public List<Booking> getAffected() { return affected; }
}
