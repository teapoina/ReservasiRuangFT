package reservasi.client;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

import reservasi.common.Booking;
import reservasi.common.Protocol;
import reservasi.common.Room;
import reservasi.common.ScheduleItem;

/**
 * Thread pendengar di sisi klien.
 * Terus-menerus membaca DataInputStream (blocking) di thread terpisah,
 * sehingga UI Swing (Event Dispatch Thread) tidak pernah freeze.
 * Hasil decode diteruskan ke handler lewat dispatcher (SwingUtilities::invokeLater di UI).
 */
public class ListenerThread extends Thread {

    private final DataInputStream in;
    private final ServerEventHandler handler;
    private final Executor dispatcher;
    private volatile boolean stopped = false;

    public ListenerThread(DataInputStream in, ServerEventHandler handler, Executor dispatcher) {
        super("ListenerThread");
        setDaemon(true);
        this.in = in;
        this.handler = handler;
        this.dispatcher = dispatcher;
    }

    public void stopListening() {
        stopped = true;
        interrupt();
    }

    @Override
    public void run() {
        try {
            while (!stopped) {
                String type = in.readUTF(); // blocking sampai server mengirim sesuatu
                readAndDispatch(type);
            }
        } catch (EOFException | SocketException e) {
            if (!stopped) {
                post(new Runnable() {
                    public void run() {
                        handler.onDisconnected("Koneksi ke server terputus");
                    }
                });
            }
        } catch (IOException e) {
            final String msg = e.getMessage();
            if (!stopped) {
                post(new Runnable() {
                    public void run() {
                        handler.onDisconnected("Kesalahan stream: " + msg);
                    }
                });
            }
        }
    }

    /** Baca payload sesuai tipe (di thread ini), lalu kirim ke handler (di thread dispatcher). */
    private void readAndDispatch(String type) throws IOException {
        if (Protocol.ROOMS.equals(type)) {
            int n = in.readInt();
            final List<Room> rooms = new ArrayList<Room>();
            for (int i = 0; i < n; i++) {
                rooms.add(Room.readFrom(in));
            }
            post(new Runnable() { public void run() { handler.onRooms(rooms); } });

        } else if (Protocol.SCHEDULE.equals(type)) {
            final int roomId = in.readInt();
            final String date = in.readUTF();
            int n = in.readInt();
            final List<ScheduleItem> items = new ArrayList<ScheduleItem>();
            for (int i = 0; i < n; i++) {
                items.add(ScheduleItem.readFrom(in));
            }
            post(new Runnable() { public void run() { handler.onSchedule(roomId, date, items); } });

        } else if (Protocol.BOOK_RESULT.equals(type)) {
            final boolean ok = in.readBoolean();
            final String msg = in.readUTF();
            final int id = in.readInt();
            post(new Runnable() { public void run() { handler.onBookResult(ok, msg, id); } });

        } else if (Protocol.MY_BOOKINGS.equals(type)) {
            final List<Booking> list = readBookings();
            post(new Runnable() { public void run() { handler.onMyBookings(list); } });

        } else if (Protocol.PENDING_LIST.equals(type)) {
            final List<Booking> list = readBookings();
            post(new Runnable() { public void run() { handler.onPendingList(list); } });

        } else if (Protocol.DECISION_ACK.equals(type)) {
            final boolean ok = in.readBoolean();
            final String msg = in.readUTF();
            final int id = in.readInt();
            post(new Runnable() { public void run() { handler.onDecisionAck(ok, msg, id); } });

        } else if (Protocol.NEW_BOOKING_NOTIF.equals(type)) {
            final Booking b = Booking.readFrom(in);
            post(new Runnable() { public void run() { handler.onNewBookingNotif(b); } });

        } else if (Protocol.BROADCAST_DECISION.equals(type)) {
            final Booking b = Booking.readFrom(in);
            post(new Runnable() { public void run() { handler.onBroadcastDecision(b); } });

        } else if (Protocol.ONLINE_COUNT.equals(type)) {
            final int count = in.readInt();
            post(new Runnable() { public void run() { handler.onOnlineCount(count); } });

        } else if (Protocol.ERROR.equals(type)) {
            final String msg = in.readUTF();
            post(new Runnable() { public void run() { handler.onError(msg); } });

        } else {
            throw new IOException("Tipe pesan tidak dikenal dari server: " + type);
        }
    }

    private List<Booking> readBookings() throws IOException {
        int n = in.readInt();
        List<Booking> list = new ArrayList<Booking>();
        for (int i = 0; i < n; i++) {
            list.add(Booking.readFrom(in));
        }
        return list;
    }

    private void post(Runnable r) {
        dispatcher.execute(r);
    }
}
