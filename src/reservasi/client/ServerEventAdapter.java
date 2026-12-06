package reservasi.client;

import java.util.List;

import reservasi.common.Booking;
import reservasi.common.Room;
import reservasi.common.ScheduleItem;

/** Implementasi kosong dari ServerEventHandler, tinggal override yang dibutuhkan. */
public class ServerEventAdapter implements ServerEventHandler {
    public void onRooms(List<Room> rooms) { }
    public void onSchedule(int roomId, String date, List<ScheduleItem> items) { }
    public void onBookResult(boolean ok, String message, int bookingId) { }
    public void onMyBookings(List<Booking> bookings) { }
    public void onPendingList(List<Booking> bookings) { }
    public void onDecisionAck(boolean ok, String message, int bookingId) { }
    public void onNewBookingNotif(Booking booking) { }
    public void onBroadcastDecision(Booking booking) { }
    public void onOnlineCount(int count) { }
    public void onError(String message) { }
    public void onDisconnected(String reason) { }
}
