package reservasi.server;

import reservasi.common.Protocol;

/** Akun yang sedang login pada sebuah koneksi. */
public class UserAccount {

    private final int id;
    private final String username;
    private final String fullName;
    private final String role;

    public UserAccount(int id, String username, String fullName, String role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }

    public boolean isAdmin() {
        return Protocol.ROLE_ADMIN.equals(role);
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
}
