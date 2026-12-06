package reservasi.server;

import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import reservasi.common.Booking;
import reservasi.common.Protocol;

/**
 * Server utama.
 * - ServerSocket menerima koneksi (thread "main").
 * - Setiap koneksi diserahkan ke thread pool (ExecutorService) sebagai ClientStreamHandler.
 * - Klien yang sudah login disimpan di Set thread-safe (ConcurrentHashMap.newKeySet()) untuk broadcast.
 *
 * Jalankan: java -cp "bin:lib/*" reservasi.server.BookingStreamServer [server.properties]
 */
public class BookingStreamServer {

    private final int port;
    private final ExecutorService pool;
    private final Set<ClientStreamHandler> activeClients = ConcurrentHashMap.newKeySet();

    private final UserDao userDao;
    private final BookingService bookingService;
    private volatile boolean running = true;
    private ServerSocket serverSocket;

    public BookingStreamServer(int port, int maxClients, Database db) {
        this.port = port;
        this.pool = Executors.newFixedThreadPool(maxClients, new java.util.concurrent.ThreadFactory() {
            private final AtomicInteger n = new AtomicInteger(1);
            public Thread newThread(Runnable r) {
                return new Thread(r, "pool-worker-" + n.getAndIncrement());
            }
        });
        this.userDao = new UserDao(db);
        this.bookingService = new BookingService(new RoomDao(db), new BookingDao(db), new RecurringScheduleDao(db));
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        Log.info("BookingStreamServer berjalan di port " + port + ", menunggu klien...");
        while (running) {
            try {
                Socket socket = serverSocket.accept(); // blocking
                socket.setTcpNoDelay(true);
                Log.info("Koneksi masuk dari " + socket.getRemoteSocketAddress());
                pool.execute(new ClientStreamHandler(socket, this, bookingService));
            } catch (IOException e) {
                if (running) {
                    Log.error("Gagal menerima koneksi", e);
                }
            }
        }
    }

    public void shutdown() {
        running = false;
        Log.info("Mematikan server...");
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // abaikan
        }
        for (ClientStreamHandler c : activeClients) {
            c.close();
        }
        pool.shutdown();
        try {
            pool.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------ registrasi klien aktif
    public void register(ClientStreamHandler handler) {
        activeClients.add(handler);
        Log.info("Klien aktif sekarang: " + activeClients.size());
        broadcastOnlineCount();
    }

    public void unregister(ClientStreamHandler handler) {
        if (activeClients.remove(handler)) {
            Log.info("Klien aktif sekarang: " + activeClients.size());
            broadcastOnlineCount();
        }
    }

    // ------------------------------------------------------------------ broadcast
    /** Kirim keputusan admin ke SELURUH klien aktif secara real-time. */
    public void broadcastDecision(final Booking booking) {
        Log.info("BROADCAST_DECISION " + booking + " ke " + activeClients.size() + " klien");
        broadcast(new ClientStreamHandler.StreamWriter() {
            public void write(DataOutputStream out) throws IOException {
                out.writeUTF(Protocol.BROADCAST_DECISION);
                booking.writeTo(out);
            }
        }, false);
    }

    /** Beri tahu admin yang sedang online bahwa ada pengajuan baru. */
    public void notifyAdmins(final Booking booking) {
        broadcast(new ClientStreamHandler.StreamWriter() {
            public void write(DataOutputStream out) throws IOException {
                out.writeUTF(Protocol.NEW_BOOKING_NOTIF);
                booking.writeTo(out);
            }
        }, true);
    }

    private void broadcastOnlineCount() {
        final int count = activeClients.size();
        broadcast(new ClientStreamHandler.StreamWriter() {
            public void write(DataOutputStream out) throws IOException {
                out.writeUTF(Protocol.ONLINE_COUNT);
                out.writeInt(count);
            }
        }, false);
    }

    private void broadcast(ClientStreamHandler.StreamWriter writer, boolean adminOnly) {
        for (ClientStreamHandler c : activeClients) {
            if (adminOnly && (c.getUser() == null || !c.getUser().isAdmin())) {
                continue;
            }
            if (!c.send(writer)) {
                // klien sudah mati, keluarkan dari daftar
                activeClients.remove(c);
                c.close();
            }
        }
    }

    public UserDao getUserDao() {
        return userDao;
    }

    // ------------------------------------------------------------------ main
    public static void main(String[] args) {
        Properties cfg = new Properties();
        String cfgFile = args.length > 0 ? args[0] : "server.properties";
        try (InputStream is = new FileInputStream(cfgFile)) {
            cfg.load(is);
            Log.info("Konfigurasi dibaca dari " + cfgFile);
        } catch (IOException e) {
            Log.info("File " + cfgFile + " tidak ada, memakai konfigurasi default");
        }

        int port = Integer.parseInt(cfg.getProperty("server.port", String.valueOf(Protocol.DEFAULT_PORT)));
        int maxClients = Integer.parseInt(cfg.getProperty("server.maxClients", "50"));
        String url = cfg.getProperty("db.url",
                "jdbc:mysql://localhost:3306/reservasi_ft?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta");
        String dbUser = cfg.getProperty("db.user", "root");
        String dbPass = cfg.getProperty("db.password", "");

        Database db = new Database(url, dbUser, dbPass);
        try {
            db.testConnection();
            Log.info("Terhubung ke database: " + url);
        } catch (SQLException e) {
            Log.error("Tidak bisa terhubung ke database. Cek MySQL, URL, user, password, dan driver JDBC di folder lib/", e);
            System.exit(1);
        }

        final BookingStreamServer server = new BookingStreamServer(port, maxClients, db);
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            public void run() {
                server.shutdown();
            }
        }, "shutdown-hook"));

        try {
            server.start();
        } catch (IOException e) {
            Log.error("Server gagal berjalan di port " + port, e);
            System.exit(1);
        }
    }
}
