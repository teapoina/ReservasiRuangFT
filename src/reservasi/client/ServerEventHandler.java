package reservasi.client;

import java.util.List;

import reservasi.common.Booking;
import reservasi.common.Room;
import reservasi.common.ScheduleItem;

/**
 * Callback untuk setiap jenis pesan dari server.
 * ListenerThread memanggil method ini lewat dispatcher (di UI: SwingUtilities.invokeLater).
 * Extend ServerEventAdapter jika hanya butuh sebagian method.
 */
public interface ServerEventHandler {

    void onRooms(List<Room> rooms);

    void onSchedule(int roomId, String date, List<ScheduleItem> items);

    void onBookResult(boolean ok, String message, int bookingId);

    void onMyBookings(List<Booking> bookings);

    void onPendingList(List<Booking> bookings);

    void onDecisionAck(boolean ok, String message, int bookingId);

    void onNewBookingNotif(Booking booking);

    void onBroadcastDecision(Booking booking);

    void onOnlineCount(int count);

    void onError(String message);

    void onDisconnected(String reason);
}
