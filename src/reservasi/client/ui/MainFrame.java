package reservasi.client.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import reservasi.client.BookingStreamClient;
import reservasi.client.ServerEventHandler;
import reservasi.client.ui.kit.Avatar;
import reservasi.client.ui.kit.DatePicker;
import reservasi.client.ui.kit.Fields;
import reservasi.client.ui.kit.GradientPanel;
import reservasi.client.ui.kit.HintField;
import reservasi.client.ui.kit.Icons;
import reservasi.client.ui.kit.ModernButton;
import reservasi.client.ui.kit.NavButton;
import reservasi.client.ui.kit.NotificationFeed;
import reservasi.client.ui.kit.NumberStepper;
import reservasi.client.ui.kit.Pill;
import reservasi.client.ui.kit.RoundedPanel;
import reservasi.client.ui.kit.ScrollablePanel;
import reservasi.client.ui.kit.Theme;
import reservasi.client.ui.kit.TimelinePanel;
import reservasi.client.ui.kit.Toast;
import reservasi.common.Booking;
import reservasi.common.Protocol;
import reservasi.common.Room;
import reservasi.common.ScheduleItem;

/**
 * Jendela utama setelah login.
 * Semua method onXxx() dipanggil ListenerThread lewat SwingUtilities.invokeLater,
 * jadi aman mengubah komponen Swing di dalamnya.
 */
public class MainFrame extends JFrame implements ServerEventHandler {

    private static final String PAGE_JADWAL = "jadwal";
    private static final String PAGE_RIWAYAT = "riwayat";
    private static final String PAGE_ADMIN = "admin";
    private static final String PAGE_NOTIF = "notif";

    private final BookingStreamClient client;
    private final Toast toast;

    // navigasi
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final NavButton navJadwal = new NavButton("Jadwal & Pengajuan");
    private final NavButton navRiwayat = new NavButton("Riwayat Saya");
    private final NavButton navAdmin = new NavButton("Panel Admin");
    private final NavButton navNotif = new NavButton("Notifikasi");
    private final JLabel onlineLabel = new JLabel("0 online");
    private String currentPage = PAGE_JADWAL;
    private int unread = 0;

    // halaman jadwal
    private final JComboBox<Room> roomCombo = Fields.styleCombo(new JComboBox<Room>());
    private final DatePicker datePicker = new DatePicker();
    private final JComboBox<String> startCombo = Fields.styleCombo(new JComboBox<String>(timeSlots()));
    private final JComboBox<String> endCombo = Fields.styleCombo(new JComboBox<String>(timeSlots()));
    private final HintField activityField = new HintField("Contoh: Rapat kerja HMIF");
    private final NumberStepper participants = new NumberStepper(10, 1, 500);
    private final JLabel capacityHint = Fields.muted("", 12);
    private final ModernButton submitButton = new ModernButton("Ajukan Peminjaman",
            Icons.login(Color.WHITE, 16), ModernButton.Style.PRIMARY).large();
    private final RoundedPanel conflictBox = new RoundedPanel(new BorderLayout(12, 0), Theme.INFO_SOFT, 12);
    private final JLabel conflictIcon = new JLabel();
    private final JLabel conflictText = new JLabel();
    private final JLabel roomTitle = Fields.title("Pilih ruang", 18);
    private final JLabel roomSub = Fields.muted(" ", 13);
    private final TimelinePanel timeline = new TimelinePanel();
    private JScrollPane timelineScroll;
    private List<ScheduleItem> currentItems = new ArrayList<ScheduleItem>();
    private boolean syncing = false;

    // ringkasan
    private final StatRow sumPending = new StatRow("Menunggu keputusan", Theme.WARNING, Theme.WARNING_SOFT,
            Icons.clock(Theme.WARNING, 18));
    private final StatRow sumApproved = new StatRow("Disetujui", Theme.SUCCESS, Theme.SUCCESS_SOFT,
            Icons.check(Theme.SUCCESS, 18));
    private final StatRow sumRejected = new StatRow("Ditolak", Theme.DANGER, Theme.DANGER_SOFT,
            Icons.cross(Theme.DANGER, 18));
    private final JLabel[] statNumbers = new JLabel[4];
    private final JLabel adminPendingBig = new JLabel("0");

    // tabel
    private final DefaultTableModel myModel =
            readOnlyModel("ID", "Ruang", "Tanggal", "Jam", "Kegiatan", "Peserta", "Status", "Catatan Admin");
    private final JTable myTable = new JTable(myModel);
    private final CardLayout myCards = new CardLayout();
    private final JPanel myHolder = new JPanel(myCards);

    private final DefaultTableModel pendingModel =
            readOnlyModel("ID", "Pemohon", "Ruang", "Tanggal", "Jam", "Kegiatan", "Peserta");
    private final JTable pendingTable = new JTable(pendingModel);
    private final CardLayout pendingCards = new CardLayout();
    private final JPanel pendingHolder = new JPanel(pendingCards);
    private final HintField noteField = new HintField("Catatan untuk pemohon (opsional)");

    private final NotificationFeed feed = new NotificationFeed();

    private boolean closing = false;

    public MainFrame(BookingStreamClient client) {
        super("Reservasi Ruang FT - " + client.getFullName());
        this.client = client;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1400, screen.width), Math.min(900, screen.height));
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        toast = new Toast(this);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(buildNavbar(), BorderLayout.NORTH);
        pages.add(buildJadwalPage(), PAGE_JADWAL);
        pages.add(buildRiwayatPage(), PAGE_RIWAYAT);
        if (client.isAdmin()) {
            pages.add(buildAdminPage(), PAGE_ADMIN);
        }
        pages.add(buildNotifPage(), PAGE_NOTIF);
        root.add(pages, BorderLayout.CENTER);
        setContentPane(root);
        showPage(PAGE_JADWAL);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closing = true;
                MainFrame.this.client.logout();
                dispose();
                System.exit(0);
            }
        });

        wireJadwalEvents();

        // Mulai thread pendengar. Semua callback dijalankan di Event Dispatch Thread.
        client.startListening(this, r -> SwingUtilities.invokeLater(r));
        feed.add(Toast.Kind.INFO, "Terhubung ke server", "Masuk sebagai " + client.getFullName()
                + " (" + client.getRole() + ")");

        send(() -> {
            client.requestRooms();
            client.requestMyBookings();
            if (client.isAdmin()) {
                client.requestPending();
            }
        });
    }

    // ================================================================== NAVBAR
    private JComponent buildNavbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 32, 12, 32)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.add(Avatar.logo(40));
        JPanel bt = new JPanel(new GridLayout(2, 1));
        bt.setOpaque(false);
        JLabel b1 = Fields.title("Reservasi Ruang", 15);
        JLabel b2 = Fields.muted("Fakultas Teknik", 12);
        bt.add(b1);
        bt.add(b2);
        brand.add(bt);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        nav.setOpaque(false);
        nav.setBorder(BorderFactory.createEmptyBorder(0, 36, 0, 0));
        nav.add(navJadwal);
        nav.add(navRiwayat);
        if (client.isAdmin()) {
            nav.add(navAdmin);
        }
        nav.add(navNotif);
        navJadwal.addActionListener(e -> showPage(PAGE_JADWAL));
        navRiwayat.addActionListener(e -> showPage(PAGE_RIWAYAT));
        navAdmin.addActionListener(e -> showPage(PAGE_ADMIN));
        navNotif.addActionListener(e -> showPage(PAGE_NOTIF));

        JPanel west = new JPanel(new BorderLayout());
        west.setOpaque(false);
        west.add(brand, BorderLayout.WEST);
        west.add(nav, BorderLayout.CENTER);

        // kanan: online, profil, keluar
        onlineLabel.setIcon(Icons.dot(Theme.SUCCESS, 8));
        onlineLabel.setIconTextGap(8);
        onlineLabel.setFont(Theme.font(Font.PLAIN, 13));
        onlineLabel.setForeground(Theme.TEXT_MUTED);
        onlineLabel.setToolTipText("Jumlah klien yang sedang terhubung ke server");

        JPanel profile = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        profile.setOpaque(false);
        profile.add(new Avatar(client.getFullName(), 36));
        JPanel pt = new JPanel(new GridLayout(2, 1));
        pt.setOpaque(false);
        JLabel name = Fields.title(shortName(client.getFullName()), 13);
        JLabel role = Fields.muted(client.isAdmin() ? "Administrator" : "Pemohon", 12);
        pt.add(name);
        pt.add(role);
        profile.add(pt);

        ModernButton logout = new ModernButton("Keluar", ModernButton.Style.OUTLINE).compact();
        logout.addActionListener(e -> {
            closing = true;
            client.logout();
            dispose();
            LoginFrame.showAgain(null);
        });

        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        east.setOpaque(false);
        east.add(onlineLabel);
        east.add(divider());
        east.add(profile);
        east.add(logout);

        bar.add(west, BorderLayout.WEST);
        bar.add(east, BorderLayout.EAST);
        return bar;
    }

    private void showPage(String page) {
        currentPage = page;
        cards.show(pages, page);
        navJadwal.setActive(PAGE_JADWAL.equals(page));
        navRiwayat.setActive(PAGE_RIWAYAT.equals(page));
        navAdmin.setActive(PAGE_ADMIN.equals(page));
        navNotif.setActive(PAGE_NOTIF.equals(page));
        if (PAGE_NOTIF.equals(page)) {
            unread = 0;
            navNotif.setBadge(0);
        }
    }

    // ================================================================== kerangka halaman
    /** Halaman = hero navy (judul + komponen kanan) + isi abu-abu, semuanya bisa di-scroll. */
    private JComponent page(String title, String subtitle, JComponent heroRight, JComponent body) {
        GradientPanel hero = new GradientPanel(new BorderLayout(40, 0));
        hero.setBorder(BorderFactory.createEmptyBorder(30, 48, 30, 48));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        Pill sem = new Pill(Theme.semesterLabel(LocalDate.now()), new Color(255, 255, 255, 28), Color.WHITE)
                .withDot(new Color(0x4ADE80)).withLine(new Color(255, 255, 255, 70));
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.BOLD, 32));
        t.setForeground(Color.WHITE);
        JLabel s = new JLabel("<html><div style='width:560px'>" + subtitle + "</div></html>");
        s.setFont(Theme.font(Font.PLAIN, 15));
        s.setForeground(new Color(255, 255, 255, 205));
        text.add(Box.createVerticalGlue());
        text.add(leftAlign(sem));
        text.add(Box.createVerticalStrut(14));
        text.add(leftAlign(t));
        text.add(Box.createVerticalStrut(8));
        text.add(leftAlign(s));
        text.add(Box.createVerticalGlue());
        hero.add(text, BorderLayout.CENTER);
        if (heroRight != null) {
            JPanel wrap = new JPanel(new GridBagLayout());
            wrap.setOpaque(false);
            wrap.add(heroRight);
            hero.add(wrap, BorderLayout.EAST);
        }

        JPanel bodyWrap = new JPanel(new BorderLayout());
        bodyWrap.setBackground(Theme.BG);
        bodyWrap.setBorder(BorderFactory.createEmptyBorder(24, 40, 32, 40));
        bodyWrap.add(body, BorderLayout.CENTER);

        ScrollablePanel content = new ScrollablePanel(new BorderLayout());
        content.setBackground(Theme.BG);
        content.add(hero, BorderLayout.NORTH);
        content.add(bodyWrap, BorderLayout.CENTER);
        JScrollPane sp = Fields.scroll(content);
        sp.getViewport().setBackground(Theme.BG);
        return sp;
    }

    private RoundedPanel card() {
        RoundedPanel c = new RoundedPanel(new BorderLayout(), Theme.SURFACE, 18).withShadow();
        c.withBorder(Theme.BORDER);
        return c;
    }

    private JComponent cardHeader(String title, String subtitle, JComponent right) {
        JPanel h = new JPanel(new BorderLayout(16, 0));
        h.setOpaque(false);
        h.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        JPanel t = new JPanel(new GridLayout(subtitle == null ? 1 : 2, 1, 0, 2));
        t.setOpaque(false);
        t.add(Fields.title(title, 18));
        if (subtitle != null) {
            t.add(Fields.muted(subtitle, 13));
        }
        h.add(t, BorderLayout.CENTER);
        if (right != null) {
            h.add(right, BorderLayout.EAST);
        }
        return h;
    }

    // ================================================================== HALAMAN JADWAL
    private JComponent buildJadwalPage() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0;
        g.weightx = 0;
        g.insets = new Insets(0, 0, 0, 20);
        body.add(buildFormCard(), g);
        g.gridx = 1;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 0, 0);
        body.add(buildTimelineCard(), g);

        return page("Jadwal & Peminjaman Ruang",
                "Cek ketersediaan ruang secara real-time lalu ajukan peminjaman. Jadwal kuliah rutin dan peminjaman "
                        + "yang sudah disetujui otomatis dicek agar tidak terjadi bentrok.",
                buildSummaryCard(), body);
    }

    private JComponent buildSummaryCard() {
        RoundedPanel c = new RoundedPanel(new BorderLayout(), Theme.SURFACE, 20).withShadow();
        c.padding(20, 24, 18, 24);
        c.setPreferredSize(new Dimension(400, 238));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        head.add(Fields.title("Pengajuan Anda", 16), BorderLayout.WEST);
        head.add(Fields.muted(DatePicker.format(LocalDate.now()), 13), BorderLayout.EAST);
        JPanel rows = new JPanel(new GridLayout(3, 1));
        rows.setOpaque(false);
        rows.add(sumPending);
        rows.add(sumApproved);
        rows.add(sumRejected);
        c.add(head, BorderLayout.NORTH);
        c.add(rows, BorderLayout.CENTER);
        return c;
    }

    private JComponent buildFormCard() {
        RoundedPanel c = card();
        c.padding(24, 26, 24, 26);
        c.setPreferredSize(new Dimension(410, 640));

        JPanel f = new JPanel(new GridBagLayout());
        f.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridwidth = 2;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTH;
        int y = 0;

        g.gridy = y++;
        f.add(cardHeader("Ajukan Peminjaman", "Isi detail kegiatan, lalu kirim ke admin.", null), g);

        g.gridy = y++;
        f.add(Fields.label("Ruang"), g);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 14, 0);
        f.add(roomCombo, g);

        g.insets = new Insets(0, 0, 0, 0);
        g.gridy = y++;
        f.add(Fields.label("Tanggal"), g);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 14, 0);
        f.add(datePicker, g);

        g.insets = new Insets(0, 0, 0, 0);
        g.gridwidth = 1;
        g.gridy = y++;
        g.gridx = 0;
        f.add(Fields.label("Jam mulai"), g);
        g.gridx = 1;
        JLabel endLbl = Fields.label("Jam selesai");
        endLbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 0));
        f.add(endLbl, g);
        g.gridy = y++;
        g.gridx = 0;
        g.insets = new Insets(0, 0, 14, 6);
        f.add(startCombo, g);
        g.gridx = 1;
        g.insets = new Insets(0, 6, 14, 0);
        f.add(endCombo, g);

        g.gridx = 0;
        g.gridwidth = 2;
        g.insets = new Insets(0, 0, 0, 0);
        g.gridy = y++;
        f.add(Fields.label("Nama kegiatan"), g);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 14, 0);
        f.add(activityField, g);

        g.insets = new Insets(0, 0, 0, 0);
        g.gridy = y++;
        JPanel pl = new JPanel(new BorderLayout());
        pl.setOpaque(false);
        pl.add(Fields.label("Jumlah peserta"), BorderLayout.WEST);
        capacityHint.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        pl.add(capacityHint, BorderLayout.EAST);
        f.add(pl, g);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 18, 0);
        f.add(participants, g);

        conflictBox.padding(12, 14, 12, 14);
        conflictIcon.setVerticalAlignment(SwingConstants.TOP);
        conflictIcon.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        conflictText.setFont(Theme.font(Font.PLAIN, 13));
        conflictBox.add(conflictIcon, BorderLayout.WEST);
        conflictBox.add(conflictText, BorderLayout.CENTER);
        g.gridy = y++;
        g.insets = new Insets(0, 0, 18, 0);
        f.add(conflictBox, g);

        g.gridy = y++;
        g.insets = new Insets(0, 0, 0, 0);
        f.add(submitButton, g);

        g.gridy = y;
        g.weighty = 1;
        f.add(Box.createVerticalGlue(), g);

        c.add(f, BorderLayout.CENTER);
        return c;
    }

    private JComponent buildTimelineCard() {
        RoundedPanel c = card();
        c.padding(24, 26, 20, 26);
        c.setPreferredSize(new Dimension(560, 640));

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        legend.setOpaque(false);
        legend.add(new Pill("Kuliah", Theme.INFO_SOFT, Theme.INFO).withDot(Theme.INFO));
        legend.add(new Pill("Disetujui", Theme.SUCCESS_SOFT, Theme.SUCCESS).withDot(Theme.SUCCESS));
        legend.add(new Pill("Menunggu", Theme.WARNING_SOFT, Theme.WARNING).withDot(Theme.WARNING));
        ModernButton refresh = new ModernButton("", Icons.refresh(Theme.TEXT_MUTED, 16), ModernButton.Style.GHOST)
                .compact();
        refresh.setToolTipText("Muat ulang jadwal dari server");
        refresh.addActionListener(e -> requestCurrentSchedule());
        legend.add(refresh);

        JPanel head = new JPanel(new BorderLayout(16, 0));
        head.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(roomTitle);
        titles.add(roomSub);
        head.add(titles, BorderLayout.CENTER);
        head.add(legend, BorderLayout.EAST);

        JLabel hint = Fields.muted("Tip: seret (drag) pada timeline untuk memilih jam dengan cepat.", 12);
        hint.setIcon(Icons.clock(Theme.TEXT_SOFT, 14));
        hint.setIconTextGap(6);
        hint.setBorder(BorderFactory.createEmptyBorder(10, 0, 12, 0));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(hint, BorderLayout.SOUTH);

        timelineScroll = Fields.scroll(timeline);
        timelineScroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));

        c.add(top, BorderLayout.NORTH);
        c.add(timelineScroll, BorderLayout.CENTER);
        return c;
    }

    private void wireJadwalEvents() {
        startCombo.setSelectedItem("08:00");
        endCombo.setSelectedItem("10:00");
        roomCombo.addActionListener(e -> {
            Room r = (Room) roomCombo.getSelectedItem();
            if (r != null) {
                participants.setMax(r.getCapacity());
                capacityHint.setText("Kapasitas " + r.getCapacity() + " orang");
            }
            requestCurrentSchedule();
        });
        datePicker.setOnChange(this::requestCurrentSchedule);
        startCombo.addActionListener(e -> {
            if (!syncing) {
                updateSelection(true);
            }
        });
        endCombo.addActionListener(e -> {
            if (!syncing) {
                updateSelection(true);
            }
        });
        timeline.setSelectionListener((s, e) -> {
            syncing = true;
            startCombo.setSelectedItem(s.toString());
            endCombo.setSelectedItem(e.toString());
            syncing = false;
            updateSelection(false);
        });
        submitButton.addActionListener(e -> submitBooking());
        updateSelection(false);
    }

    // ================================================================== HALAMAN RIWAYAT
    private JComponent buildRiwayatPage() {
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        String[] labels = {"Total", "Menunggu", "Disetujui", "Ditolak"};
        Color[] colors = {Theme.TEXT, Theme.WARNING, Theme.SUCCESS, Theme.DANGER};
        for (int i = 0; i < 4; i++) {
            statNumbers[i] = new JLabel("0");
            stats.add(miniStat(labels[i], statNumbers[i], colors[i]));
        }

        RoundedPanel c = card();
        c.padding(22, 24, 16, 24);
        c.setPreferredSize(new Dimension(600, 480));
        ModernButton refresh = new ModernButton("Muat ulang", Icons.refresh(Theme.PRIMARY, 14),
                ModernButton.Style.GHOST).compact();
        refresh.addActionListener(e -> send(client::requestMyBookings));
        c.add(cardHeader("Semua pengajuan", "Status diperbarui otomatis saat admin memberi keputusan.", refresh),
                BorderLayout.NORTH);

        Fields.styleTable(myTable);
        myTable.getColumnModel().getColumn(6).setCellRenderer(new Fields.StatusCellRenderer());
        setWidths(myTable, 70, 100, 150, 120, 260, 80, 140, 260);
        JScrollPane sp = Fields.scroll(myTable);
        sp.setColumnHeaderView(myTable.getTableHeader());
        myHolder.setOpaque(false);
        myHolder.add(sp, "table");
        myHolder.add(emptyState("Belum ada pengajuan", "Ajukan peminjaman dari halaman Jadwal & Pengajuan."), "empty");
        myCards.show(myHolder, "empty");
        c.add(myHolder, BorderLayout.CENTER);

        return page("Riwayat Pengajuan",
                "Pantau semua pengajuan peminjaman ruang beserta catatan dari admin.", stats, c);
    }

    private JComponent miniStat(String label, JLabel number, Color color) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(0, 4), Theme.SURFACE, 16).withShadow();
        p.padding(14, 18, 12, 18);
        p.setPreferredSize(new Dimension(130, 96));
        JLabel l = Fields.muted(label, 13);
        number.setFont(Theme.font(Font.BOLD, 30));
        number.setForeground(color);
        p.add(l, BorderLayout.NORTH);
        p.add(number, BorderLayout.CENTER);
        return p;
    }

    // ================================================================== HALAMAN ADMIN
    private JComponent buildAdminPage() {
        RoundedPanel big = new RoundedPanel(new BorderLayout(16, 0), Theme.SURFACE, 18).withShadow();
        big.padding(16, 20, 14, 24);
        big.setPreferredSize(new Dimension(300, 100));
        JLabel icon = new JLabel(Icons.clock(Theme.WARNING, 22)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Theme.WARNING_SOFT);
                g2.fillRoundRect(0, (getHeight() - 52) / 2, 52, 52, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setPreferredSize(new Dimension(52, 52));
        adminPendingBig.setFont(Theme.font(Font.BOLD, 30));
        adminPendingBig.setForeground(Theme.TEXT);
        JPanel t = new JPanel(new BorderLayout());
        t.setOpaque(false);
        t.add(Fields.muted("Menunggu keputusan", 13), BorderLayout.NORTH);
        t.add(adminPendingBig, BorderLayout.CENTER);
        big.add(icon, BorderLayout.WEST);
        big.add(t, BorderLayout.CENTER);

        RoundedPanel c = card();
        c.padding(22, 24, 18, 24);
        c.setPreferredSize(new Dimension(600, 500));
        ModernButton refresh = new ModernButton("Muat ulang", Icons.refresh(Theme.PRIMARY, 14),
                ModernButton.Style.GHOST).compact();
        refresh.addActionListener(e -> send(client::requestPending));
        c.add(cardHeader("Antrean pengajuan", "Pilih satu baris, beri catatan bila perlu, lalu putuskan.", refresh),
                BorderLayout.NORTH);

        Fields.styleTable(pendingTable);
        pendingTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setWidths(pendingTable, 70, 200, 100, 150, 120, 280, 80);
        JScrollPane sp = Fields.scroll(pendingTable);
        sp.setColumnHeaderView(pendingTable.getTableHeader());
        pendingHolder.setOpaque(false);
        pendingHolder.add(sp, "table");
        pendingHolder.add(emptyState("Semua beres", "Tidak ada pengajuan yang menunggu keputusan."), "empty");
        pendingCards.show(pendingHolder, "empty");
        c.add(pendingHolder, BorderLayout.CENTER);

        ModernButton reject = new ModernButton("Tolak", Icons.cross(Theme.DANGER, 14), ModernButton.Style.DANGER_OUTLINE);
        ModernButton approve = new ModernButton("Setujui", Icons.check(Color.WHITE, 14), ModernButton.Style.SUCCESS);
        reject.addActionListener(e -> decide(Protocol.STATUS_REJECTED));
        approve.addActionListener(e -> decide(Protocol.STATUS_APPROVED));
        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(16, 0, 0, 0)));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.add(reject);
        btns.add(approve);
        actions.add(noteField, BorderLayout.CENTER);
        actions.add(btns, BorderLayout.EAST);
        c.add(actions, BorderLayout.SOUTH);

        return page("Panel Persetujuan",
                "Tinjau pengajuan yang masuk. Setiap keputusan langsung disiarkan (broadcast) ke seluruh klien "
                        + "yang sedang online.", big, c);
    }

    // ================================================================== HALAMAN NOTIFIKASI
    private JComponent buildNotifPage() {
        RoundedPanel c = card();
        c.padding(22, 8, 12, 8);
        c.setPreferredSize(new Dimension(600, 520));
        JComponent header = cardHeader("Aktivitas terbaru", "Pesan yang diterima ListenerThread dari server, "
                + "terbaru di atas.", null);
        ((JComponent) header).setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));
        c.add(header, BorderLayout.NORTH);
        JScrollPane sp = Fields.scroll(feed);
        sp.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        c.add(sp, BorderLayout.CENTER);
        return page("Notifikasi Live",
                "Semua broadcast keputusan, pengajuan baru, dan pesan sistem tercatat di sini secara real-time.",
                null, c);
    }

    // ================================================================== aksi pengguna
    private void requestCurrentSchedule() {
        final Room room = (Room) roomCombo.getSelectedItem();
        final LocalDate date = datePicker.getDate();
        timeline.setNowLine(date.equals(LocalDate.now()) ? LocalTime.now() : null);
        if (room == null) {
            return;
        }
        roomTitle.setText(room.getCode() + "  ·  " + room.getName());
        roomSub.setText(room.getBuilding() + "  ·  Kapasitas " + room.getCapacity() + " orang  ·  "
                + DatePicker.format(date));
        send(() -> client.requestSchedule(room.getId(), date.toString()));
        updateSelection(false);
    }

    /** Hitung status pilihan jam (aman/bentrok/antrean) dari jadwal yang sedang tampil. */
    private void updateSelection(boolean scroll) {
        LocalTime s = LocalTime.parse((String) startCombo.getSelectedItem());
        LocalTime e = LocalTime.parse((String) endCombo.getSelectedItem());

        int state;
        String title;
        String detail;
        if (!s.isBefore(e)) {
            state = TimelinePanel.STATE_CONFLICT;
            title = "Jam tidak valid";
            detail = "Jam selesai harus setelah jam mulai.";
        } else if (datePicker.getDate().isBefore(LocalDate.now())) {
            state = TimelinePanel.STATE_CONFLICT;
            title = "Tanggal sudah lewat";
            detail = "Pilih tanggal hari ini atau setelahnya.";
        } else {
            ScheduleItem hard = null;
            int pending = 0;
            for (ScheduleItem it : currentItems) {
                LocalTime is = LocalTime.parse(it.getStartTime());
                LocalTime ie = LocalTime.parse(it.getEndTime());
                if (s.isBefore(ie) && e.isAfter(is)) {
                    if (Protocol.STATUS_PENDING.equals(it.getStatus())) {
                        pending++;
                    } else if (hard == null) {
                        hard = it;
                    }
                }
            }
            if (hard != null) {
                state = TimelinePanel.STATE_CONFLICT;
                title = "Bentrok jadwal";
                detail = hard.getTitle() + " (" + hard.getStartTime() + " - " + hard.getEndTime() + ")";
            } else if (pending > 0) {
                state = TimelinePanel.STATE_WARNING;
                title = "Slot tersedia, tetapi ada antrean";
                detail = pending + " pengajuan lain menunggu di jam ini. Admin akan memilih salah satu.";
            } else {
                state = TimelinePanel.STATE_FREE;
                title = "Slot tersedia";
                detail = s + " - " + e + " kosong pada jadwal saat ini.";
            }
        }

        Color fg;
        Color bg;
        Icon icon;
        if (state == TimelinePanel.STATE_CONFLICT) {
            fg = Theme.DANGER;
            bg = Theme.DANGER_SOFT;
            icon = Icons.cross(fg, 18);
        } else if (state == TimelinePanel.STATE_WARNING) {
            fg = Theme.WARNING;
            bg = Theme.WARNING_SOFT;
            icon = Icons.bell(fg, 18);
        } else {
            fg = Theme.SUCCESS;
            bg = Theme.SUCCESS_SOFT;
            icon = Icons.check(fg, 18);
        }
        conflictBox.setFill(bg);
        conflictIcon.setIcon(icon);
        conflictText.setText("<html><div style='width:215px'><b style='color:" + hex(fg.darker()) + "'>" + title
                + "</b><br><span style='color:" + hex(Theme.TEXT_MUTED) + "'>" + esc(detail) + "</span></div></html>");
        timeline.setSelection(s, e, state);
        if (scroll && s.isBefore(e)) {
            int y1 = timeline.yOf(s);
            int y2 = timeline.yOf(e);
            timeline.scrollRectToVisible(new Rectangle(0, Math.max(0, y1 - 40), 10, y2 - y1 + 80));
        }
    }

    private void submitBooking() {
        final Room room = (Room) roomCombo.getSelectedItem();
        if (room == null) {
            return;
        }
        final String date = datePicker.getDate().toString();
        final String start = (String) startCombo.getSelectedItem();
        final String end = (String) endCombo.getSelectedItem();
        final String activity = activityField.getText().trim();
        final int count = participants.getValue();

        // Validasi ringan di klien, validasi utama (bentrok, kapasitas) tetap di server
        if (activity.isEmpty()) {
            toast.show(Toast.Kind.WARNING, "Nama kegiatan kosong", "Isi nama kegiatan terlebih dahulu.");
            activityField.requestFocusInWindow();
            return;
        }
        if (!LocalTime.parse(start).isBefore(LocalTime.parse(end))) {
            toast.show(Toast.Kind.WARNING, "Jam tidak valid", "Jam selesai harus setelah jam mulai.");
            return;
        }
        submitButton.setEnabled(false);
        submitButton.setText("Mengirim...");
        send(() -> client.submitBooking(room.getId(), date, start, end, activity, count));
    }

    private void decide(final String decision) {
        int row = pendingTable.getSelectedRow();
        if (row < 0) {
            toast.show(Toast.Kind.WARNING, "Belum ada yang dipilih", "Klik salah satu baris pengajuan dulu.");
            return;
        }
        final int bookingId = parseId(pendingModel.getValueAt(row, 0));
        final String note = noteField.getText().trim();
        boolean approve = Protocol.STATUS_APPROVED.equals(decision);
        String desc = pendingModel.getValueAt(row, 5) + " oleh " + pendingModel.getValueAt(row, 1)
                + "\n" + pendingModel.getValueAt(row, 2) + ", " + pendingModel.getValueAt(row, 3) + ", "
                + pendingModel.getValueAt(row, 4);
        boolean ok = confirm(approve ? "Setujui pengajuan #" + bookingId + "?" : "Tolak pengajuan #" + bookingId + "?",
                desc + (approve ? "\n\nPengajuan lain yang bentrok di slot ini akan otomatis ditolak." : ""),
                approve ? "Ya, setujui" : "Ya, tolak",
                approve ? ModernButton.Style.SUCCESS : ModernButton.Style.DANGER);
        if (ok) {
            send(() -> client.sendDecision(bookingId, decision, note));
        }
    }

    // ================================================================== callback dari ListenerThread
    @Override
    public void onRooms(List<Room> rooms) {
        roomCombo.removeAllItems();
        for (Room r : rooms) {
            roomCombo.addItem(r);
        }
        requestCurrentSchedule();
    }

    @Override
    public void onSchedule(int roomId, String date, List<ScheduleItem> items) {
        Room current = (Room) roomCombo.getSelectedItem();
        if (current == null || current.getId() != roomId || !date.equals(datePicker.getDate().toString())) {
            return; // balasan untuk pilihan lama, abaikan
        }
        currentItems = items;
        timeline.setItems(items);
        updateSelection(false);
    }

    @Override
    public void onBookResult(boolean ok, String message, int bookingId) {
        submitButton.setEnabled(true);
        submitButton.setText("Ajukan Peminjaman");
        if (ok) {
            toast.show(Toast.Kind.SUCCESS, "Pengajuan terkirim", message);
            feed.add(Toast.Kind.SUCCESS, "Pengajuan #" + bookingId + " terkirim", message);
            activityField.setText("");
            requestCurrentSchedule();
            send(client::requestMyBookings);
        } else {
            toast.show(Toast.Kind.ERROR, "Pengajuan ditolak sistem", message);
            feed.add(Toast.Kind.ERROR, "Pengajuan ditolak sistem", message);
        }
        bumpUnread();
    }

    @Override
    public void onMyBookings(List<Booking> bookings) {
        myModel.setRowCount(0);
        int pending = 0;
        int approved = 0;
        int rejected = 0;
        for (Booking b : bookings) {
            myModel.addRow(new Object[] {"#" + b.getId(), b.getRoomCode(), shortDate(b.getDate()), b.timeRange(),
                b.getActivity(), b.getParticipants(), b.getStatus(), b.getAdminNote()});
            if (Protocol.STATUS_PENDING.equals(b.getStatus())) {
                pending++;
            } else if (Protocol.STATUS_APPROVED.equals(b.getStatus())) {
                approved++;
            } else {
                rejected++;
            }
        }
        int total = bookings.size();
        sumPending.set(pending, total);
        sumApproved.set(approved, total);
        sumRejected.set(rejected, total);
        statNumbers[0].setText(String.valueOf(total));
        statNumbers[1].setText(String.valueOf(pending));
        statNumbers[2].setText(String.valueOf(approved));
        statNumbers[3].setText(String.valueOf(rejected));
        myCards.show(myHolder, bookings.isEmpty() ? "empty" : "table");
    }

    @Override
    public void onPendingList(List<Booking> bookings) {
        pendingModel.setRowCount(0);
        for (Booking b : bookings) {
            pendingModel.addRow(new Object[] {"#" + b.getId(), b.getRequesterName(), b.getRoomCode(),
                shortDate(b.getDate()), b.timeRange(), b.getActivity(), b.getParticipants()});
        }
        navAdmin.setBadge(bookings.size());
        adminPendingBig.setText(String.valueOf(bookings.size()));
        pendingCards.show(pendingHolder, bookings.isEmpty() ? "empty" : "table");
    }

    @Override
    public void onDecisionAck(boolean ok, String message, int bookingId) {
        if (ok) {
            toast.show(Toast.Kind.SUCCESS, "Keputusan tersimpan", message);
            noteField.setText("");
        } else {
            toast.show(Toast.Kind.ERROR, "Keputusan gagal", message);
        }
        feed.add(ok ? Toast.Kind.SUCCESS : Toast.Kind.ERROR, "Konfirmasi keputusan #" + bookingId, message);
        send(client::requestPending);
    }

    @Override
    public void onNewBookingNotif(Booking b) {
        toast.show(Toast.Kind.INFO, "Pengajuan baru masuk",
                b.getRequesterName() + " mengajukan " + b.getRoomCode() + ", " + shortDate(b.getDate()) + " "
                        + b.timeRange());
        feed.add(Toast.Kind.INFO, "Pengajuan baru #" + b.getId(), describe(b) + " oleh " + b.getRequesterName());
        bumpUnread();
        send(client::requestPending);
        refreshScheduleIfShowing(b);
    }

    @Override
    public void onBroadcastDecision(Booking b) {
        boolean approved = Protocol.STATUS_APPROVED.equals(b.getStatus());
        String note = b.getAdminNote().isEmpty() ? "" : " Catatan: " + b.getAdminNote();
        feed.add(approved ? Toast.Kind.SUCCESS : Toast.Kind.ERROR,
                "#" + b.getId() + " " + (approved ? "disetujui" : "ditolak") + " (broadcast)",
                describe(b) + " oleh " + b.getRequesterName() + "." + note);
        bumpUnread();
        refreshScheduleIfShowing(b);

        if (b.getUserId() == client.getUserId()) {
            send(client::requestMyBookings);
            toast.show(approved ? Toast.Kind.SUCCESS : Toast.Kind.ERROR,
                    approved ? "Pengajuan Anda disetujui" : "Pengajuan Anda ditolak",
                    describe(b) + "." + note);
        } else if (approved && !client.isAdmin()) {
            toast.show(Toast.Kind.INFO, "Jadwal ruang diperbarui",
                    b.getRoomCode() + " pada " + shortDate(b.getDate()) + " " + b.timeRange() + " kini terisi.");
        }
        if (client.isAdmin()) {
            send(client::requestPending);
        }
    }

    @Override
    public void onOnlineCount(int count) {
        onlineLabel.setText(count + " online");
    }

    @Override
    public void onError(String message) {
        submitButton.setEnabled(true);
        submitButton.setText("Ajukan Peminjaman");
        toast.show(Toast.Kind.ERROR, "Pesan dari server", message);
        feed.add(Toast.Kind.ERROR, "Error dari server", message);
    }

    @Override
    public void onDisconnected(String reason) {
        if (closing) {
            return;
        }
        closing = true;
        client.close();
        dispose();
        LoginFrame.showAgain(reason + ". Silakan login kembali.");
    }

    // ================================================================== util
    private interface IoAction {
        void run() throws IOException;
    }

    /** Menulis ke DataOutputStream. Bila gagal berarti koneksi putus. */
    private void send(IoAction action) {
        try {
            action.run();
        } catch (IOException e) {
            onDisconnected("Gagal mengirim ke server: " + e.getMessage());
        }
    }

    private void bumpUnread() {
        if (!PAGE_NOTIF.equals(currentPage)) {
            unread++;
            navNotif.setBadge(unread);
        }
    }

    private void refreshScheduleIfShowing(Booking b) {
        Room current = (Room) roomCombo.getSelectedItem();
        if (current != null && current.getId() == b.getRoomId() && b.getDate().equals(datePicker.getDate().toString())) {
            requestCurrentSchedule();
        }
    }

    /** Dialog konfirmasi bergaya kartu. */
    private boolean confirm(String title, String message, String okText, ModernButton.Style style) {
        final JDialog d = new JDialog(this, true);
        d.setUndecorated(true);
        final boolean[] result = {false};
        RoundedPanel p = new RoundedPanel(new BorderLayout(0, 12), Theme.SURFACE, 18).withBorder(Theme.BORDER_STRONG);
        p.padding(24, 26, 22, 26);
        JLabel t = Fields.title(title, 18);
        JLabel m = new JLabel("<html><div style='width:360px'>" + esc(message).replace("\n", "<br>") + "</div></html>");
        m.setFont(Theme.font(Font.PLAIN, 14));
        m.setForeground(Theme.TEXT_MUTED);
        ModernButton cancel = new ModernButton("Batal", ModernButton.Style.OUTLINE);
        ModernButton ok = new ModernButton(okText, style);
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> {
            result[0] = true;
            d.dispose();
        });
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        btns.add(cancel);
        btns.add(ok);
        p.add(t, BorderLayout.NORTH);
        p.add(m, BorderLayout.CENTER);
        p.add(btns, BorderLayout.SOUTH);
        d.setContentPane(p);
        try {
            d.setBackground(new Color(0, 0, 0, 0)); // sudut membulat transparan bila didukung OS
        } catch (UnsupportedOperationException ex) {
            p.withBorder(Theme.BORDER_STRONG);
        }
        d.pack();
        d.setLocationRelativeTo(this);
        d.getRootPane().setDefaultButton(ok);
        d.setVisible(true);
        return result[0];
    }

    private JComponent emptyState(String title, String sub) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.SURFACE);
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(Icons.door(Theme.PRIMARY, 26)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Theme.PRIMARY_SOFT);
                g2.fillOval((getWidth() - 64) / 2, 0, 64, 64);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setPreferredSize(new Dimension(64, 64));
        icon.setMaximumSize(new Dimension(64, 64));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        icon.setAlignmentX(0.5f);
        JLabel t = Fields.title(title, 16);
        t.setAlignmentX(0.5f);
        t.setBorder(BorderFactory.createEmptyBorder(14, 0, 4, 0));
        JLabel s = Fields.muted(sub, 13);
        s.setAlignmentX(0.5f);
        inner.add(icon);
        inner.add(t);
        inner.add(s);
        p.add(inner);
        return p;
    }

    private static JComponent leftAlign(JComponent c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(c);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return p;
    }

    private static JComponent divider() {
        JPanel d = new JPanel();
        d.setBackground(Theme.BORDER);
        d.setPreferredSize(new Dimension(1, 28));
        return d;
    }

    private static void setWidths(JTable t, int... widths) {
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private static int parseId(Object v) {
        return Integer.parseInt(v.toString().replace("#", "").trim());
    }

    private String describe(Booking b) {
        return "\"" + b.getActivity() + "\" di " + b.getRoomCode() + ", " + shortDate(b.getDate()) + " " + b.timeRange();
    }

    private static String shortDate(String iso) {
        LocalDate d = LocalDate.parse(iso);
        return DatePicker.cap(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, DatePicker.ID)) + ", "
                + d.getDayOfMonth() + " " + DatePicker.cap(d.getMonth().getDisplayName(TextStyle.SHORT, DatePicker.ID))
                + " " + d.getYear();
    }

    private static String shortName(String full) {
        String s = full.replaceAll("\\(.*?\\)", "").trim();
        return s.length() > 24 ? s.substring(0, 24) + "..." : s;
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String[] timeSlots() {
        String[] slots = new String[57]; // 07:00 sampai 21:00 per 15 menit
        LocalTime t = LocalTime.of(7, 0);
        for (int i = 0; i < slots.length; i++) {
            slots[i] = t.toString();
            t = t.plusMinutes(15);
        }
        return slots;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    /** Baris ringkasan di kartu hero: ikon, label, angka, dan bar proporsi. */
    private static class StatRow extends JPanel {
        private final Color color;
        private final JLabel count = new JLabel("0");
        private float ratio;

        StatRow(String label, Color color, final Color soft, Icon icon) {
            super(new BorderLayout(14, 0));
            this.color = color;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 0, 16, 0));
            JLabel ic = new JLabel(icon) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Theme.aa(g);
                    g2.setColor(soft);
                    g2.fillRoundRect(0, (getHeight() - 38) / 2, 38, 38, 12, 12);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            ic.setPreferredSize(new Dimension(38, 38));
            JLabel l = new JLabel(label);
            l.setFont(Theme.font(Font.PLAIN, 14));
            l.setForeground(Theme.TEXT);
            count.setFont(Theme.font(Font.BOLD, 18));
            count.setForeground(Theme.TEXT);
            add(ic, BorderLayout.WEST);
            add(l, BorderLayout.CENTER);
            add(count, BorderLayout.EAST);
        }

        void set(int n, int total) {
            count.setText(String.valueOf(n));
            ratio = total == 0 ? 0f : (float) n / total;
            repaint();
        }

        @Override
        protected void paintChildren(Graphics g) {
            super.paintChildren(g);
            Graphics2D g2 = Theme.aa(g);
            int x = 52;
            int y = getHeight() - 9;
            int w = getWidth() - x;
            g2.setColor(new Color(0xEEF1F5));
            g2.fillRoundRect(x, y, w, 5, 5, 5);
            g2.setColor(color);
            g2.fillRoundRect(x, y, Math.max(ratio > 0 ? 6 : 0, (int) (w * ratio)), 5, 5, 5);
            g2.dispose();
        }
    }

}
