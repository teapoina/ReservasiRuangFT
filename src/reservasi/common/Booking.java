package reservasi.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Data pengajuan peminjaman ruang. Dipakai server (dari JDBC) dan client (dari stream). */
public class Booking {

    private int id;
    private int userId;
    private String requesterName;
    private int roomId;
    private String roomCode;
    private String roomName;
    private String date;        // yyyy-MM-dd
    private String startTime;   // HH:mm
    private String endTime;     // HH:mm
    private String activity;
    private int participants;
    private String status;      // PENDING / APPROVED / REJECTED
    private String adminNote;

    public void writeTo(DataOutputStream out) throws IOException {
        out.writeInt(id);
        out.writeInt(userId);
        out.writeUTF(Protocol.nz(requesterName));
        out.writeInt(roomId);
        out.writeUTF(Protocol.nz(roomCode));
        out.writeUTF(Protocol.nz(roomName));
        out.writeUTF(Protocol.nz(date));
        out.writeUTF(Protocol.nz(startTime));
        out.writeUTF(Protocol.nz(endTime));
        out.writeUTF(Protocol.nz(activity));
        out.writeInt(participants);
        out.writeUTF(Protocol.nz(status));
        out.writeUTF(Protocol.nz(adminNote));
    }

    public static Booking readFrom(DataInputStream in) throws IOException {
        Booking b = new Booking();
        b.id = in.readInt();
        b.userId = in.readInt();
        b.requesterName = in.readUTF();
        b.roomId = in.readInt();
        b.roomCode = in.readUTF();
        b.roomName = in.readUTF();
        b.date = in.readUTF();
        b.startTime = in.readUTF();
        b.endTime = in.readUTF();
        b.activity = in.readUTF();
        b.participants = in.readInt();
        b.status = in.readUTF();
        b.adminNote = in.readUTF();
        return b;
    }

    public String timeRange() {
        return startTime + "-" + endTime;
    }

    @Override
    public String toString() {
        return "#" + id + " " + roomCode + " " + date + " " + timeRange() + " [" + status + "] " + activity;
    }

    // ---- getter & setter ----
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public String getActivity() { return activity; }
    public void setActivity(String activity) { this.activity = activity; }
    public int getParticipants() { return participants; }
    public void setParticipants(int participants) { this.participants = participants; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
}
