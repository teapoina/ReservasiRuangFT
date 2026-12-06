# Aplikasi Reservasi Ruang Fakultas Teknik
### Java Socket Data Stream + Real-Time Broadcast + Deteksi Bentrok Jadwal

Tugas Besar Pemrograman Internet. Materi yang diimplementasikan:

| Materi | Di mana |
|---|---|
| **Socket** | `ServerSocket` di `BookingStreamServer`, `Socket` di `BookingStreamClient` |
| **Stream** | `DataInputStream` / `DataOutputStream` (dibungkus `BufferedInput/OutputStream`) di kedua sisi. Model (`Room`, `Booking`, `ScheduleItem`) punya `writeTo()` dan `readFrom()` sendiri |
| **Multithreading** | Server: thread pool `ExecutorService`, satu `ClientStreamHandler` per klien. Klien: `ListenerThread` + `SwingWorker` + `SwingUtilities.invokeLater` |
| **Sinkronisasi** | `synchronized(scheduleLock)` untuk cek bentrok lalu simpan, `synchronized(writeLock)` per klien agar pesan broadcast tidak bercampur, `ConcurrentHashMap.newKeySet()` untuk daftar klien aktif |
| **Database** | MySQL via JDBC (`PreparedStatement`, try-with-resources) |

---

## 1. Kebutuhan
- JDK 8 atau lebih baru (sudah diuji dengan JDK 21, source kompatibel Java 8)
- MySQL 8 / MariaDB (XAMPP juga bisa)
- Driver JDBC **sudah disertakan** di `lib/mariadb-java-client-2.7.6.jar`. Driver ini bisa konek ke MySQL maupun MariaDB/XAMPP dengan URL `jdbc:mysql://...` bawaan (sudah diuji).
  Kalau dosen minta driver resmi MySQL, unduh **mysql-connector-j** (https://dev.mysql.com/downloads/connector/j/, pilih *Platform Independent*), taruh di `lib/`, lalu hapus jar MariaDB.

## 2. Cara Menjalankan (Windows)
1. Import database:
   `mysql -u root -p < sql/schema.sql` (atau import lewat phpMyAdmin)
2. Sesuaikan `server.properties` (user/password MySQL)
3. `build.bat` untuk compile
4. `run-server.bat` untuk menyalakan server
5. `run-client.bat` beberapa kali untuk membuka beberapa klien (misal 1 admin + 2 user)
6. (Opsional) `run-demo.bat` untuk demo konsol multithreading

Linux/macOS: `./build-and-run.sh build`, lalu `server`, `client`, `demo`.

Untuk mencoba antar laptop dalam satu jaringan WiFi, isi *Host server* di layar login dengan IP laptop server (cek dengan `ipconfig`) dan pastikan port 5050 diizinkan firewall.

**Akun demo**

| Username | Password | Peran |
|---|---|---|
| admin | admin123 | ADMIN |
| admin2 | admin123 | ADMIN |
| budi | user123 | USER (HMIF) |
| siti | user123 | USER (BEM FT) |
| andi | user123 | USER (UKM Robotik) |

## 3. Struktur Proyek
```
sql/schema.sql                      skema 4 tabel + data awal
src/reservasi/common/               dipakai server & client
  Protocol.java                     daftar perintah + format field
  Room, Booking, ScheduleItem       model + writeTo()/readFrom() Data stream
src/reservasi/server/
  BookingStreamServer.java          ServerSocket, thread pool, daftar klien aktif, broadcast
  ClientStreamHandler.java          1 thread per klien, baca perintah, balas, writeLock
  BookingService.java               logika bisnis + synchronized(scheduleLock)
  ConflictChecker.java              aturan irisan waktu (rutin + APPROVED)
  Database, UserDao, RoomDao,
  BookingDao, RecurringScheduleDao  JDBC
src/reservasi/client/
  BookingStreamClient.java          Socket + DataOutputStream (kirim perintah)
  ListenerThread.java               baca DataInputStream terus-menerus
  ServerEventHandler/Adapter        callback tiap jenis pesan
  ui/LoginFrame, ui/MainFrame       GUI Swing (layar login & jendela utama)
  ui/kit/                           komponen UI buatan sendiri (tanpa library luar):
                                    Theme, RoundedPanel, GradientPanel, ModernButton, Pill,
                                    NavButton, TimelinePanel, DatePicker, Toast, NotificationFeed, dll
src/reservasi/tools/ConcurrencyDemo.java   demo konsol untuk presentasi
```

## 4. Tampilan (GUI)
Murni Java Swing tanpa library tambahan, digambar ulang dengan `Graphics2D` agar bergaya portal akademik modern.
- **Login**: panel hero biru navy bergradasi + form putih.
- **Jadwal & Pengajuan**: form pengajuan + **timeline harian** (07:00 sampai 21:00). Blok biru = kuliah rutin, hijau = disetujui, kuning = menunggu. Jam bisa dipilih dengan **drag** di timeline. Kotak status langsung memberi tahu "Slot tersedia", "ada antrean", atau "Bentrok" sebelum dikirim (validasi final tetap di server).
- **Riwayat Saya**: kartu statistik + tabel dengan pill status berwarna.
- **Panel Admin**: antrean PENDING dengan badge jumlah di navbar, tombol Setujui/Tolak, dan dialog konfirmasi.
- **Notifikasi Live**: feed semua pesan dari `ListenerThread`, dan **toast** di pojok kanan atas setiap kali broadcast masuk.

## 5. Protokol Data Stream
Setiap pesan = `writeUTF(TIPE)` lalu field-field sesuai urutan. Penerima wajib membaca dengan urutan & tipe yang sama.

| Arah | Pesan | Field |
|---|---|---|
| C→S | `LOGIN` | UTF username, UTF password |
| C→S | `GET_ROOMS` | |
| C→S | `GET_SCHEDULE` | int roomId, UTF tanggal |
| C→S | `BOOK_REQUEST` | int roomId, UTF tanggal, UTF mulai, UTF selesai, UTF kegiatan, int peserta |
| C→S | `GET_MY_BOOKINGS` / `GET_PENDING` | |
| C→S | `ADMIN_DECISION` | int bookingId, UTF APPROVED/REJECTED, UTF catatan |
| C→S | `LOGOUT` | |
| S→C | `LOGIN_RESULT` | boolean ok, UTF pesan, [int id, UTF nama, UTF role] |
| S→C | `ROOMS` / `MY_BOOKINGS` / `PENDING_LIST` | int n, objek × n |
| S→C | `SCHEDULE` | int roomId, UTF tanggal, int n, ScheduleItem × n |
| S→C | `BOOK_RESULT` / `DECISION_ACK` | boolean ok, UTF pesan, int bookingId |
| S→C | `NEW_BOOKING_NOTIF` | Booking (ke admin online) |
| S→C | `BROADCAST_DECISION` | Booking (ke **semua** klien aktif) |
| S→C | `ONLINE_COUNT` | int |
| S→C | `ERROR` | UTF pesan |

## 6. Alur Utama
**Pengajuan (`BOOK_REQUEST`)**
1. Klien menulis perintah ke `DataOutputStream`.
2. `ClientStreamHandler` membaca semua field, lalu `BookingService` memvalidasi (tanggal tidak lampau, jam 07:00 sampai 21:00, peserta ≤ kapasitas).
3. Di dalam `synchronized(scheduleLock)`: cek bentrok dengan jadwal rutin dan booking APPROVED. Kalau aman, simpan sebagai `PENDING`.
4. Balas `BOOK_RESULT` ke pemohon, kirim `NEW_BOOKING_NOTIF` ke semua admin online.

**Keputusan admin (`ADMIN_DECISION` → `BROADCAST_DECISION`)**
1. Admin mengirim keputusan.
2. Di dalam `synchronized(scheduleLock)`: pastikan masih PENDING. Jika APPROVED, validasi ulang bentrok, update status, lalu pengajuan PENDING lain di slot yang sama **otomatis REJECTED**.
3. `DECISION_ACK` ke admin, lalu `broadcastDecision()` ke seluruh klien aktif (termasuk booking yang otomatis ditolak).
4. `ListenerThread` di klien menerima, lalu UI diperbarui lewat `SwingUtilities.invokeLater` (tabel jadwal, riwayat, panel admin, popup ke pemohon).

**Aturan bentrok**: `[s1,e1)` dan `[s2,e2)` bentrok jika `s1 < e2 && e1 > s2`. Jadi 10:00-12:00 dan 12:00-13:00 **tidak** bentrok.

## 7. Skenario Demo untuk Video Presentasi
1. Jalankan server, tunjukkan log berisi nama thread.
2. Buka 3 klien: `admin`, `budi`, `siti`.
3. budi memilih **FT-A101, hari Senin, 09:00-11:00**, hasilnya ditolak karena bentrok kuliah *Pemrograman Internet (B)*.
4. budi dan siti mengajukan **Aula, Sabtu, 19:00-21:00**. Keduanya PENDING, admin langsung dapat notifikasi.
5. admin menyetujui milik budi. Semua jendela ter-update tanpa refresh, popup muncul di budi, milik siti otomatis ditolak.
6. Jalankan `run-demo.bat` untuk membuktikan dua admin yang approve bersamaan hanya menghasilkan **1** APPROVED.

## 8. Hasil Uji (sudah dijalankan)
- 3 pengajuan serentak dari 3 thread: semua tersimpan PENDING.
- 2 admin approve serentak di slot yang sama: hanya 1 berhasil, 2 lainnya otomatis REJECTED, kelima klien menerima 3 broadcast.
- Pengajuan yang beririsan dengan jadwal rutin dan booking APPROVED: ditolak dengan pesan yang jelas.
- Jadwal bersebelahan (12:45-13:30 setelah kuliah selesai 12:45): diterima.
- Peserta melebihi kapasitas, tanggal lampau, dan non-admin yang mencoba memberi keputusan: ditolak.

## 9. Usulan Pembagian Kerja (kelompok 7-8 orang)
| No | Bagian | File |
|---|---|---|
| 1 | Ketua, integrasi, protokol | `Protocol.java`, README |
| 2 | Socket server & thread pool | `BookingStreamServer.java` |
| 3 | Client handler & broadcast | `ClientStreamHandler.java` |
| 4 | Deteksi bentrok & synchronized | `BookingService.java`, `ConflictChecker.java` |
| 5 | Database & JDBC | `schema.sql`, semua `*Dao.java` |
| 6 | Socket client & ListenerThread | `BookingStreamClient.java`, `ListenerThread.java` |
| 7 | GUI Swing | `LoginFrame.java`, `MainFrame.java`, folder `ui/kit/` |
| 8 | Pengujian, laporan (use case), video | `ConcurrencyDemo.java`, laporan |
