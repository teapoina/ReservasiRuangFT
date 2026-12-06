package reservasi.common;

/**
 * Kontrak komunikasi antara client dan server.
 *
 * Setiap pesan dikirim lewat DataOutputStream dengan format:
 *   writeUTF(TIPE_PESAN) lalu diikuti field-field sesuai tipe (writeUTF / writeInt / writeBoolean).
 * Penerima WAJIB membaca field dengan urutan dan tipe yang sama persis.
 *
 * ===================== CLIENT -> SERVER =====================
 * LOGIN            : UTF username, UTF password
 * GET_ROOMS        : (tanpa field)
 * GET_SCHEDULE     : int roomId, UTF tanggal(yyyy-MM-dd)
 * BOOK_REQUEST     : int roomId, UTF tanggal, UTF jamMulai(HH:mm), UTF jamSelesai(HH:mm), UTF kegiatan, int peserta
 * GET_MY_BOOKINGS  : (tanpa field)
 * GET_PENDING      : (tanpa field, khusus ADMIN)
 * ADMIN_DECISION   : int bookingId, UTF keputusan(APPROVED/REJECTED), UTF catatan
 * LOGOUT           : (tanpa field)
 *
 * ===================== SERVER -> CLIENT =====================
 * LOGIN_RESULT       : boolean ok, UTF pesan, [jika ok: int userId, UTF namaLengkap, UTF role]
 * ROOMS              : int n, Room x n
 * SCHEDULE           : int roomId, UTF tanggal, int n, ScheduleItem x n
 * BOOK_RESULT        : boolean ok, UTF pesan, int bookingId (0 jika gagal)
 * MY_BOOKINGS        : int n, Booking x n
 * PENDING_LIST       : int n, Booking x n
 * DECISION_ACK       : boolean ok, UTF pesan, int bookingId
 * NEW_BOOKING_NOTIF  : Booking            (dikirim ke semua ADMIN yang online)
 * BROADCAST_DECISION : Booking            (dikirim ke SELURUH klien aktif)
 * ONLINE_COUNT       : int jumlahKlienAktif (broadcast saat ada yang masuk/keluar)
 * ERROR              : UTF pesan
 */
public final class Protocol {

    private Protocol() {
    }

    public static final int DEFAULT_PORT = 5050;

    // ---- Client -> Server ----
    public static final String LOGIN = "LOGIN";
    public static final String GET_ROOMS = "GET_ROOMS";
    public static final String GET_SCHEDULE = "GET_SCHEDULE";
    public static final String BOOK_REQUEST = "BOOK_REQUEST";
    public static final String GET_MY_BOOKINGS = "GET_MY_BOOKINGS";
    public static final String GET_PENDING = "GET_PENDING";
    public static final String ADMIN_DECISION = "ADMIN_DECISION";
    public static final String LOGOUT = "LOGOUT";

    // ---- Server -> Client ----
    public static final String LOGIN_RESULT = "LOGIN_RESULT";
    public static final String ROOMS = "ROOMS";
    public static final String SCHEDULE = "SCHEDULE";
    public static final String BOOK_RESULT = "BOOK_RESULT";
    public static final String MY_BOOKINGS = "MY_BOOKINGS";
    public static final String PENDING_LIST = "PENDING_LIST";
    public static final String DECISION_ACK = "DECISION_ACK";
    public static final String NEW_BOOKING_NOTIF = "NEW_BOOKING_NOTIF";
    public static final String BROADCAST_DECISION = "BROADCAST_DECISION";
    public static final String ONLINE_COUNT = "ONLINE_COUNT";
    public static final String ERROR = "ERROR";

    // ---- Role & status ----
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";

    /** writeUTF tidak menerima null, jadi semua string dilewatkan ke sini dulu. */
    public static String nz(String s) {
        return s == null ? "" : s;
    }
}
