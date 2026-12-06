package reservasi.server;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;
import java.util.List;

import reservasi.common.Booking;
import reservasi.common.Protocol;
import reservasi.common.Room;
import reservasi.common.ScheduleItem;

/**
 * Satu objek handler = satu klien = satu thread dari thread pool.
 * Membungkus socket.getInputStream()/getOutputStream() menjadi DataInputStream/DataOutputStream,
 * membaca perintah klien di loop, lalu membalas lewat DataOutputStream.
 */
public class ClientStreamHandler implements Runnable {

    /** Penulis pesan, dipakai agar satu pesan utuh ditulis di bawah satu lock. */
    public interface StreamWriter {
        void write(DataOutputStream out) throws IOException;
    }

    private final Socket socket;
    private final BookingStreamServer server;
    private final BookingService service;
    private final String remote;

    private DataInputStream in;
    private DataOutputStream out;

    /**
     * Lock untuk menulis. Penting karena DataOutputStream klien ini bisa ditulis oleh
     * thread handler-nya sendiri (balasan) DAN thread handler lain (broadcast) secara bersamaan.
     * Tanpa lock, byte dari dua pesan bisa bercampur dan stream klien jadi rusak.
     */
    private final Object writeLock = new Object();

    private volatile UserAccount user;
    private volatile boolean closed = false;

    public ClientStreamHandler(Socket socket, BookingStreamServer server, BookingService service) {
        this.socket = socket;
        this.server = server;
        this.service = service;
        this.remote = socket.getRemoteSocketAddress().toString();
    }

    @Override
    public void run() {
        Thread.currentThread().setName("Handler-" + remote);
        try {
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            Log.info("Stream siap untuk " + remote);

            boolean running = true;
            while (running) {
                String command = in.readUTF(); // blocking sampai klien mengirim perintah
                running = dispatch(command);
            }
        } catch (EOFException | SocketException e) {
            Log.info("Klien " + describe() + " terputus");
        } catch (IOException e) {
            Log.error("I/O dengan " + describe(), e);
        } finally {
            server.unregister(this);
            close();
        }
    }

    /** @return false jika koneksi harus diakhiri. */
    private boolean dispatch(String command) throws IOException {
        try {
            if (Protocol.LOGIN.equals(command)) {
                handleLogin();
                return true;
            }
            if (Protocol.LOGOUT.equals(command)) {
                Log.info(describe() + " logout");
                return false;
            }
            if (user == null) {
                sendError("Silakan login terlebih dahulu");
                return false; // perintah lain sebelum login dianggap pelanggaran protokol
            }

            if (Protocol.GET_ROOMS.equals(command)) {
                handleGetRooms();
            } else if (Protocol.GET_SCHEDULE.equals(command)) {
                handleGetSchedule();
            } else if (Protocol.BOOK_REQUEST.equals(command)) {
                handleBookRequest();
            } else if (Protocol.GET_MY_BOOKINGS.equals(command)) {
                handleMyBookings();
            } else if (Protocol.GET_PENDING.equals(command)) {
                handleGetPending();
            } else if (Protocol.ADMIN_DECISION.equals(command)) {
                handleAdminDecision();
            } else {
                // Perintah tak dikenal: tidak tahu berapa field yang harus dibaca, jadi stream tidak bisa dipercaya lagi
                sendError("Perintah tidak dikenal: " + command);
                return false;
            }
        } catch (SQLException e) {
            Log.error("Database saat memproses " + command, e);
            sendError("Terjadi kesalahan database di server: " + e.getMessage());
        }
        return true;
    }

    // ------------------------------------------------------------------ handler tiap perintah
    private void handleLogin() throws IOException, SQLException {
        String username = in.readUTF();
        String password = in.readUTF();
        final UserAccount acc = server.getUserDao().authenticate(username, password);
        if (acc == null) {
            Log.info("Login gagal untuk '" + username + "' dari " + remote);
            send(new StreamWriter() {
                public void write(DataOutputStream o) throws IOException {
                    o.writeUTF(Protocol.LOGIN_RESULT);
                    o.writeBoolean(false);
                    o.writeUTF("Username atau password salah");
                }
            });
            return;
        }
        this.user = acc;
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(Protocol.LOGIN_RESULT);
                o.writeBoolean(true);
                o.writeUTF("Selamat datang, " + acc.getFullName());
                o.writeInt(acc.getId());
                o.writeUTF(acc.getFullName());
                o.writeUTF(acc.getRole());
            }
        });
        Log.info("Login sukses: " + acc.getUsername() + " (" + acc.getRole() + ") dari " + remote);
        server.register(this); // baru dihitung sebagai klien aktif setelah login
    }

    private void handleGetRooms() throws IOException, SQLException {
        final List<Room> rooms = service.getRooms();
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(Protocol.ROOMS);
                o.writeInt(rooms.size());
                for (Room r : rooms) {
                    r.writeTo(o);
                }
            }
        });
    }

    private void handleGetSchedule() throws IOException, SQLException {
        final int roomId = in.readInt();
        final String date = in.readUTF();
        final List<ScheduleItem> items = service.getSchedule(roomId, date);
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(Protocol.SCHEDULE);
                o.writeInt(roomId);
                o.writeUTF(date);
                o.writeInt(items.size());
                for (ScheduleItem it : items) {
                    it.writeTo(o);
                }
            }
        });
    }

    private void handleBookRequest() throws IOException, SQLException {
        // Baca SEMUA field dulu, baru proses, supaya stream tetap sinkron walau validasi gagal
        int roomId = in.readInt();
        String date = in.readUTF();
        String start = in.readUTF();
        String end = in.readUTF();
        String activity = in.readUTF();
        int participants = in.readInt();

        final OperationResult result = service.submitBooking(user, roomId, date, start, end, activity, participants);
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(Protocol.BOOK_RESULT);
                o.writeBoolean(result.isOk());
                o.writeUTF(result.getMessage());
                o.writeInt(result.isOk() ? result.getBooking().getId() : 0);
            }
        });
        if (result.isOk()) {
            server.notifyAdmins(result.getBooking());
        }
    }

    private void handleMyBookings() throws IOException, SQLException {
        sendBookingList(Protocol.MY_BOOKINGS, service.getMyBookings(user));
    }

    private void handleGetPending() throws IOException, SQLException {
        if (!user.isAdmin()) {
            sendError("Akses ditolak: hanya admin");
            return;
        }
        sendBookingList(Protocol.PENDING_LIST, service.getPending());
    }

    private void handleAdminDecision() throws IOException, SQLException {
        final int bookingId = in.readInt();
        String decision = in.readUTF();
        String note = in.readUTF();
        if (!user.isAdmin()) {
            sendError("Akses ditolak: hanya admin yang boleh memberi keputusan");
            return;
        }
        final OperationResult result = service.decide(user, bookingId, decision, note);

        // 1. DECISION_ACK ke admin yang memutuskan
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(Protocol.DECISION_ACK);
                o.writeBoolean(result.isOk());
                o.writeUTF(result.getMessage());
                o.writeInt(bookingId);
            }
        });
        // 2. BROADCAST_DECISION ke seluruh klien aktif
        if (result.isOk()) {
            server.broadcastDecision(result.getBooking());
            for (Booking b : result.getAffected()) {
                server.broadcastDecision(b);
            }
        }
    }

    // ------------------------------------------------------------------ util kirim
    private void sendBookingList(final String type, final List<Booking> list) throws IOException {
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(type);
                o.writeInt(list.size());
                for (Booking b : list) {
                    b.writeTo(o);
                }
            }
        });
    }

    private void sendError(final String message) {
        send(new StreamWriter() {
            public void write(DataOutputStream o) throws IOException {
                o.writeUTF(Protocol.ERROR);
                o.writeUTF(message);
            }
        });
    }

    /**
     * Tulis satu pesan utuh secara thread-safe lalu flush.
     * Dipanggil oleh thread handler ini maupun thread lain saat broadcast.
     * @return false jika gagal menulis (klien kemungkinan sudah putus)
     */
    public boolean send(StreamWriter writer) {
        if (closed) {
            return false;
        }
        synchronized (writeLock) {
            try {
                writer.write(out);
                out.flush();
                return true;
            } catch (IOException e) {
                Log.error("Gagal mengirim ke " + describe(), e);
                return false;
            }
        }
    }

    public void close() {
        closed = true;
        try {
            socket.close(); // menutup socket juga menutup input/output stream-nya
        } catch (IOException ignored) {
            // tidak masalah
        }
    }

    public UserAccount getUser() {
        return user;
    }

    public String describe() {
        return (user != null ? user.getUsername() : "anon") + "@" + remote;
    }
}
