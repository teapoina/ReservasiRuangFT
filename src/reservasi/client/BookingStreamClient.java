package reservasi.client;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.Executor;

import reservasi.common.Protocol;

/**
 * Lapisan jaringan di sisi klien.
 * Semua permintaan ditulis ke DataOutputStream. Semua balasan dibaca oleh ListenerThread,
 * kecuali balasan LOGIN yang dibaca langsung (sinkron) sebelum ListenerThread dijalankan.
 */
public class BookingStreamClient {

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private final Object writeLock = new Object();
    private ListenerThread listener;

    private int userId;
    private String fullName;
    private String role;

    public void connect(String host, int port) throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        socket.setTcpNoDelay(true);
        in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    /** @return null jika login sukses, atau pesan kesalahan jika gagal. */
    public String login(String username, String password) throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.LOGIN);
            out.writeUTF(username);
            out.writeUTF(password);
            out.flush();
        }
        String type = in.readUTF();
        if (!Protocol.LOGIN_RESULT.equals(type)) {
            throw new IOException("Balasan login tidak dikenal: " + type);
        }
        boolean ok = in.readBoolean();
        String message = in.readUTF();
        if (!ok) {
            return message;
        }
        userId = in.readInt();
        fullName = in.readUTF();
        role = in.readUTF();
        return null;
    }

    /** Mulai ListenerThread. dispatcher menentukan di thread mana handler dipanggil. */
    public void startListening(ServerEventHandler handler, Executor dispatcher) {
        listener = new ListenerThread(in, handler, dispatcher);
        listener.start();
    }

    // ------------------------------------------------------------------ permintaan
    public void requestRooms() throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.GET_ROOMS);
            out.flush();
        }
    }

    public void requestSchedule(int roomId, String date) throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.GET_SCHEDULE);
            out.writeInt(roomId);
            out.writeUTF(date);
            out.flush();
        }
    }

    public void submitBooking(int roomId, String date, String start, String end, String activity, int participants)
            throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.BOOK_REQUEST);
            out.writeInt(roomId);
            out.writeUTF(date);
            out.writeUTF(start);
            out.writeUTF(end);
            out.writeUTF(Protocol.nz(activity));
            out.writeInt(participants);
            out.flush();
        }
    }

    public void requestMyBookings() throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.GET_MY_BOOKINGS);
            out.flush();
        }
    }

    public void requestPending() throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.GET_PENDING);
            out.flush();
        }
    }

    public void sendDecision(int bookingId, String decision, String note) throws IOException {
        synchronized (writeLock) {
            out.writeUTF(Protocol.ADMIN_DECISION);
            out.writeInt(bookingId);
            out.writeUTF(decision);
            out.writeUTF(Protocol.nz(note));
            out.flush();
        }
    }

    public void logout() {
        try {
            synchronized (writeLock) {
                out.writeUTF(Protocol.LOGOUT);
                out.flush();
            }
        } catch (IOException ignored) {
            // server mungkin sudah mati
        }
        close();
    }

    public void close() {
        if (listener != null) {
            listener.stopListening();
        }
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
            // abaikan
        }
    }

    public boolean isAdmin() {
        return Protocol.ROLE_ADMIN.equals(role);
    }

    public int getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
}
