package reservasi.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Satu baris jadwal pada sebuah ruang di tanggal tertentu.
 * source = "RUTIN" (jadwal kuliah) atau "PEMINJAMAN" (booking APPROVED/PENDING).
 */
public class ScheduleItem {

    public static final String SOURCE_RUTIN = "RUTIN";
    public static final String SOURCE_BOOKING = "PEMINJAMAN";

    private final String source;
    private final String startTime;
    private final String endTime;
    private final String title;
    private final String status;

    public ScheduleItem(String source, String startTime, String endTime, String title, String status) {
        this.source = source;
        this.startTime = startTime;
        this.endTime = endTime;
        this.title = title;
        this.status = status;
    }

    public void writeTo(DataOutputStream out) throws IOException {
        out.writeUTF(Protocol.nz(source));
        out.writeUTF(Protocol.nz(startTime));
        out.writeUTF(Protocol.nz(endTime));
        out.writeUTF(Protocol.nz(title));
        out.writeUTF(Protocol.nz(status));
    }

    public static ScheduleItem readFrom(DataInputStream in) throws IOException {
        return new ScheduleItem(in.readUTF(), in.readUTF(), in.readUTF(), in.readUTF(), in.readUTF());
    }

    public String getSource() { return source; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }
}
