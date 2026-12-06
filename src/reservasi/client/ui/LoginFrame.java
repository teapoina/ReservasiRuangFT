package reservasi.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import reservasi.client.BookingStreamClient;
import reservasi.client.ui.kit.Avatar;
import reservasi.client.ui.kit.Fields;
import reservasi.client.ui.kit.GradientPanel;
import reservasi.client.ui.kit.HintField;
import reservasi.client.ui.kit.Icons;
import reservasi.client.ui.kit.ModernButton;
import reservasi.client.ui.kit.Pill;
import reservasi.client.ui.kit.Theme;
import reservasi.common.Protocol;

/**
 * Layar login bergaya portal akademik: panel hero navy di kiri, form putih di kanan.
 * Koneksi socket + login dikerjakan di SwingWorker supaya jendela tidak freeze.
 * Alamat server dan port tidak ditampilkan di form; keduanya memakai konstanta di bawah.
 *
 * Jalankan: java -cp bin reservasi.client.ui.LoginFrame
 */
public class LoginFrame extends JFrame {

    private static final Color WHITE_80 = new Color(255, 255, 255, 205);
    private static final Color WHITE_60 = new Color(255, 255, 255, 160);

    /** Server tujuan (tidak lagi diinput lewat form). */
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = Protocol.DEFAULT_PORT; // 5050

    private final HintField userField = new HintField("Masukkan username");
    private final HintField.Password passField = new HintField.Password("Masukkan password");
    private final ModernButton loginButton = new ModernButton("Masuk", Icons.login(Color.WHITE, 16),
            ModernButton.Style.PRIMARY).large();
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame() {
        super("Reservasi Ruang Fakultas Teknik");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 620));
        setSize(1180, 700);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0;
        g.weightx = 1.25;
        root.add(buildHero(), g);
        g.gridx = 1;
        g.weightx = 1;
        root.add(buildFormSide(), g);
        setContentPane(root);

        loginButton.addActionListener(e -> attemptLogin());
        passField.addActionListener(e -> attemptLogin());
        userField.addActionListener(e -> passField.requestFocusInWindow());
    }

    // ================================================================== hero kiri
    private JComponent buildHero() {
        GradientPanel hero = new GradientPanel(new BorderLayout());
        hero.setBorder(BorderFactory.createEmptyBorder(36, 56, 40, 56));

        // brand
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.add(Avatar.logo(44));
        JPanel brandText = new JPanel(new BorderLayout());
        brandText.setOpaque(false);
        JLabel b1 = new JLabel("Reservasi Ruang");
        b1.setFont(Theme.font(Font.BOLD, 16));
        b1.setForeground(Color.WHITE);
        JLabel b2 = new JLabel("Fakultas Teknik");
        b2.setFont(Theme.font(Font.PLAIN, 13));
        b2.setForeground(WHITE_60);
        brandText.add(b1, BorderLayout.NORTH);
        brandText.add(b2, BorderLayout.SOUTH);
        brand.add(brandText);

        // isi tengah
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        Pill semester = new Pill(Theme.semesterLabel(LocalDate.now()), new Color(255, 255, 255, 28), Color.WHITE)
                .withDot(new Color(0x4ADE80)).withLine(new Color(255, 255, 255, 70));
        semester.setFont(Theme.font(Font.BOLD, 13));
        semester.setBorder(BorderFactory.createEmptyBorder(7, 28, 7, 14));

        JLabel t1 = heroTitle("Reservasi Ruang");
        JLabel t2 = heroTitle("Fakultas Teknik");

        JLabel sub = new JLabel("<html><div style='width:430px'>Cek ketersediaan kelas, laboratorium, dan aula "
                + "secara real-time. Ajukan peminjaman lalu terima keputusan admin seketika, tanpa perlu cek ulang "
                + "manual.</div></html>");
        sub.setFont(Theme.font(Font.PLAIN, 16));
        sub.setForeground(WHITE_80);

        center.add(Box.createVerticalGlue());
        center.add(left(semester));
        center.add(Box.createVerticalStrut(22));
        center.add(left(t1));
        center.add(left(t2));
        center.add(Box.createVerticalStrut(16));
        center.add(left(sub));
        center.add(Box.createVerticalStrut(28));
        center.add(left(feature("Deteksi bentrok otomatis dengan jadwal kuliah")));
        center.add(Box.createVerticalStrut(12));
        center.add(left(feature("Notifikasi keputusan admin secara real-time")));
        center.add(Box.createVerticalStrut(12));
        center.add(left(feature("Timeline ketersediaan ruang per hari")));
        center.add(Box.createVerticalGlue());

        // peran
        JPanel roles = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        roles.setOpaque(false);
        roles.add(role(Icons.user(WHITE_80, 16), "Mahasiswa"));
        roles.add(role(Icons.user(WHITE_80, 16), "Ormawa"));
        roles.add(role(Icons.calendar(WHITE_80, 16), "Dosen"));
        roles.add(role(Icons.shield(WHITE_80, 16), "Admin Fakultas"));

        hero.add(brand, BorderLayout.NORTH);
        hero.add(center, BorderLayout.CENTER);
        hero.add(roles, BorderLayout.SOUTH);
        return hero;
    }

    private JLabel heroTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 44));
        l.setForeground(Color.WHITE);
        return l;
    }

    private JComponent feature(String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        JLabel icon = new JLabel(Icons.check(new Color(0x4ADE80), 14)) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = Theme.aa(g);
                g2.setColor(new Color(74, 222, 128, 40));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setPreferredSize(new Dimension(26, 26));
        icon.setHorizontalAlignment(JLabel.CENTER);
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.PLAIN, 15));
        l.setForeground(Color.WHITE);
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        p.add(icon);
        p.add(l);
        return p;
    }

    private JLabel role(Icon icon, String text) {
        JLabel l = new JLabel(text, icon, JLabel.LEFT);
        l.setFont(Theme.font(Font.PLAIN, 14));
        l.setForeground(WHITE_80);
        l.setIconTextGap(8);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 26));
        return l;
    }

    private static JComponent left(JComponent c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(c);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return p;
    }

    // ================================================================== form kanan
    private JComponent buildFormSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setBackground(Theme.SURFACE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(380, 480));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.anchor = GridBagConstraints.NORTHWEST;

        int y = 0;
        g.gridy = y++;
        form.add(Fields.title("Selamat datang", 28), g);
        g.gridy = y++;
        g.insets = new Insets(6, 0, 28, 0);
        form.add(Fields.muted("Masuk untuk mengelola peminjaman ruang.", 14), g);

        g.insets = new Insets(0, 0, 0, 0);
        g.gridy = y++;
        form.add(Fields.label("Username"), g);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 16, 0);
        form.add(userField, g);

        g.insets = new Insets(0, 0, 0, 0);
        g.gridy = y++;
        form.add(Fields.label("Password"), g);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 16, 0);
        form.add(passField, g);

        g.gridy = y++;
        g.insets = new Insets(4, 0, 8, 0);
        errorLabel.setFont(Theme.font(Font.PLAIN, 13));
        errorLabel.setForeground(Theme.DANGER);
        form.add(errorLabel, g);

        g.gridy = y++;
        g.insets = new Insets(0, 0, 22, 0);
        form.add(loginButton, g);

        JPanel demo = new JPanel(new BorderLayout(0, 4));
        demo.setOpaque(false);
        demo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(16, 0, 0, 0)));
        JLabel d1 = Fields.label("AKUN DEMO");
        JLabel d2 = Fields.muted("<html>Admin: <b>admin</b> / admin123<br>Pengguna: <b>budi</b>, <b>siti</b>, "
                + "<b>andi</b> / user123</html>", 13);
        demo.add(d1, BorderLayout.NORTH);
        demo.add(d2, BorderLayout.CENTER);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 0, 0);
        form.add(demo, g);

        g.gridy = y;
        g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);

        side.add(form);
        return side;
    }

    // ================================================================== login
    private void attemptLogin() {
        final String host = SERVER_HOST;
        final int port = SERVER_PORT;
        final String user = userField.getText().trim();
        final String pass = new String(passField.getPassword());
        if (user.isEmpty() || pass.isEmpty()) {
            showError("Username dan password wajib diisi");
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("Menghubungkan...");
        errorLabel.setIcon(null);
        errorLabel.setForeground(Theme.TEXT_MUTED);
        errorLabel.setText("Menghubungkan ke server...");

        new SwingWorker<String, Void>() {
            private BookingStreamClient client;

            @Override
            protected String doInBackground() throws Exception {
                client = new BookingStreamClient();
                client.connect(host, port);
                String err = client.login(user, pass);
                if (err != null) {
                    client.close();
                }
                return err;
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Masuk");
                try {
                    String err = get();
                    if (err != null) {
                        showError(err);
                        return;
                    }
                    MainFrame main = new MainFrame(client);
                    main.setVisible(true);
                    dispose();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    showError(cause instanceof IOException
                            ? "Server tidak dapat dihubungi (" + cause.getMessage() + ")"
                            : "Gagal: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void showError(String msg) {
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setIcon(Icons.cross(Theme.DANGER, 14));
        errorLabel.setText(msg);
    }

    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    /** Dipakai MainFrame saat logout/terputus agar kembali ke layar login. */
    static void showAgain(String message) {
        LoginFrame f = new LoginFrame();
        f.setVisible(true);
        if (message != null) {
            f.showError(message);
        }
    }
}