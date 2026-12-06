package reservasi.tools;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import reservasi.client.BookingStreamClient;
import reservasi.client.ServerEventAdapter;
import reservasi.common.Booking;
import reservasi.common.Protocol;

/**
 * Demo konsol (tanpa GUI) untuk presentasi: membuktikan multithreading + synchronized + broadcast.
 *
 * Skenario:
 *  1. budi, siti, andi login di 3 koneksi berbeda lalu MENGAJUKAN slot yang sama secara serentak (3 thread).
 *     Ketiganya lolos sebagai PENDING karena belum ada yang APPROVED.
 *  2. Dua admin (admin & admin2) MENYETUJUI dua pengajuan berbeda di slot itu pada detik yang sama (2 thread).
 *     Karena keputusan diproses di dalam synchronized, hanya SATU yang boleh APPROVED.
 *     Sisanya otomatis REJECTED dan semua perubahan di-BROADCAST ke seluruh klien.
 *  3. Pengajuan baru ke slot yang sudah APPROVED langsung ditolak sistem (deteksi bentrok).
 *
 * Jalankan (server harus sudah hidup): java -cp bin reservasi.tools.ConcurrencyDemo [host] [port]
 */
public class ConcurrencyDemo {

    /** Klien headless: semua event dari ListenerThread dimasukkan ke antrean. */
    static class HeadlessClient extends ServerEventAdapter {
        final String name;
        final BookingStreamClient conn = new BookingStreamClient();
        final BlockingQueue<Object[]> bookResults = new LinkedBlockingQueue<Object[]>();
        final BlockingQueue<Object[]> acks = new LinkedBlockingQueue<Object[]>();
        final AtomicInteger broadcastsReceived = new AtomicInteger();

        HeadlessClient(String name) {
            this.name = name;
        }

        void open(String host, int port, String password) throws Exception {
            conn.connect(host, port);
            String err = conn.login(name, password);
            if (err != null) {
                throw new IllegalStateException(name + ": " + err);
            }
            conn.startListening(this, new Executor() {
                public void execute(Runnable r) {
                    r.run(); // langsung di ListenerThread, tidak perlu EDT
                }
            });
        }

        @Override
        public void onBookResult(boolean ok, String message, int bookingId) {
            bookResults.add(new Object[] {ok, message, bookingId});
        }

        @Override
        public void onDecisionAck(boolean ok, String message, int bookingId) {
            acks.add(new Object[] {ok, message, bookingId});
        }

        @Override
        public void onBroadcastDecision(Booking b) {
            broadcastsReceived.incrementAndGet();
            System.out.println("   [" + name + " menerima BROADCAST] " + b);
        }

        @Override
        public void onNewBookingNotif(Booking b) {
            System.out.println("   [" + name + " menerima NOTIF ADMIN] pengajuan baru " + b);
        }
    }

    public static void main(String[] args) throws Exception {
        final String host = args.length > 0 ? args[0] : "localhost";
        final int port = args.length > 1 ? Integer.parseInt(args[1]) : Protocol.DEFAULT_PORT;

        // Sabtu terdekat (tidak ada jadwal rutin), slot 19:00-20:30, Aula (roomId 5)
        LocalDate d = LocalDate.now().plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.SATURDAY) {
            d = d.plusDays(1);
        }
        final String date = d.toString();
        final int roomId = 5;

        final HeadlessClient[] users = {
            new HeadlessClient("budi"), new HeadlessClient("siti"), new HeadlessClient("andi")
        };
        final HeadlessClient[] admins = {new HeadlessClient("admin"), new HeadlessClient("admin2")};
        for (HeadlessClient u : users) {
            u.open(host, port, "user123");
        }
        for (HeadlessClient a : admins) {
            a.open(host, port, "admin123");
        }
        System.out.println("5 klien terhubung. Slot uji: Aula " + date + " 19:00-20:30\n");

        // ---------- Tahap 1: 3 pengajuan serentak ----------
        System.out.println("== TAHAP 1: 3 user mengajukan slot yang sama secara serentak ==");
        final CountDownLatch go = new CountDownLatch(1);
        Thread[] ts = new Thread[users.length];
        for (int i = 0; i < users.length; i++) {
            final HeadlessClient u = users[i];
            ts[i] = new Thread(new Runnable() {
                public void run() {
                    try {
                        go.await();
                        u.conn.submitBooking(roomId, date, "19:00", "20:30", "Acara " + u.name, 50);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }, "submit-" + u.name);
            ts[i].start();
        }
        go.countDown();
        int[] ids = new int[users.length];
        for (int i = 0; i < users.length; i++) {
            Object[] r = users[i].bookResults.poll(5, TimeUnit.SECONDS);
            ids[i] = (Integer) r[2];
            System.out.println(" " + users[i].name + " -> ok=" + r[0] + " | " + r[1]);
        }

        // ---------- Tahap 2: dua admin approve serentak ----------
        System.out.println("\n== TAHAP 2: admin & admin2 menyetujui #" + ids[0] + " dan #" + ids[1] + " pada saat bersamaan ==");
        final CountDownLatch go2 = new CountDownLatch(1);
        final int[] targets = {ids[0], ids[1]};
        for (int i = 0; i < admins.length; i++) {
            final HeadlessClient a = admins[i];
            final int target = targets[i];
            new Thread(new Runnable() {
                public void run() {
                    try {
                        go2.await();
                        a.conn.sendDecision(target, Protocol.STATUS_APPROVED, "Disetujui oleh " + a.name);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }, "approve-" + a.name).start();
        }
        go2.countDown();
        int approvedCount = 0;
        for (HeadlessClient a : admins) {
            Object[] r = a.acks.poll(5, TimeUnit.SECONDS);
            if ((Boolean) r[0]) {
                approvedCount++;
            }
            System.out.println(" " + a.name + " DECISION_ACK -> ok=" + r[0] + " | " + r[1]);
        }
        Thread.sleep(800); // beri waktu broadcast sampai

        // ---------- Tahap 3: pengajuan ke slot yang sudah terisi ----------
        System.out.println("\n== TAHAP 3: budi mengajukan 20:00-21:00 (beririsan dengan slot yang sudah disetujui) ==");
        users[0].conn.submitBooking(roomId, date, "20:00", "21:00", "Rapat susulan", 20);
        Object[] r3 = users[0].bookResults.poll(5, TimeUnit.SECONDS);
        System.out.println(" budi -> ok=" + r3[0] + " | " + r3[1]);

        System.out.println("\n== RINGKASAN ==");
        System.out.println(" Keputusan APPROVED yang berhasil : " + approvedCount + " (harus 1)");
        for (HeadlessClient c : users) {
            System.out.println(" Broadcast diterima " + c.name + " : " + c.broadcastsReceived.get());
        }
        for (HeadlessClient c : admins) {
            System.out.println(" Broadcast diterima " + c.name + " : " + c.broadcastsReceived.get());
        }

        for (HeadlessClient c : users) {
            c.conn.logout();
        }
        for (HeadlessClient c : admins) {
            c.conn.logout();
        }
        System.exit(approvedCount == 1 ? 0 : 2);
    }
}
