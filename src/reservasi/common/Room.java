package reservasi.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Data ruang. Bisa menulis/membaca dirinya sendiri dari Data stream. */
public class Room {

    private final int id;
    private final String code;
    private final String name;
    private final String building;
    private final int capacity;

    public Room(int id, String code, String name, String building, int capacity) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.building = building;
        this.capacity = capacity;
    }

    public void writeTo(DataOutputStream out) throws IOException {
        out.writeInt(id);
        out.writeUTF(Protocol.nz(code));
        out.writeUTF(Protocol.nz(name));
        out.writeUTF(Protocol.nz(building));
        out.writeInt(capacity);
    }

    public static Room readFrom(DataInputStream in) throws IOException {
        int id = in.readInt();
        String code = in.readUTF();
        String name = in.readUTF();
        String building = in.readUTF();
        int capacity = in.readInt();
        return new Room(id, code, name, building, capacity);
    }

    public int getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getBuilding() { return building; }
    public int getCapacity() { return capacity; }

    @Override
    public String toString() {
        return code + " - " + name + " (kap. " + capacity + ")";
    }
}
