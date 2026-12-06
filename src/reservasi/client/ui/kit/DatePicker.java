package reservasi.client.ui.kit;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;

/** Pemilih tanggal: tombol hari sebelum/berikut + kalender popup bulanan. */
public class DatePicker extends JPanel {

    public static final Locale ID = new Locale("id", "ID");

    private LocalDate date = LocalDate.now();
    private final JLabel text = new JLabel();
    private Runnable onChange;
    private YearMonth shownMonth;

    public DatePicker() {
        super(new BorderLayout(4, 0));
        setBackground(Theme.SURFACE);
        setBorder(new Fields.RoundedLineBorder(Theme.BORDER_STRONG, 10, new Insets(3, 4, 3, 4)));

        ModernButton prev = new ModernButton("", Icons.chevron(Theme.TEXT_MUTED, 16, 0), ModernButton.Style.GHOST).compact();
        ModernButton next = new ModernButton("", Icons.chevron(Theme.TEXT_MUTED, 16, 1), ModernButton.Style.GHOST).compact();
        prev.setToolTipText("Hari sebelumnya");
        next.setToolTipText("Hari berikutnya");
        prev.addActionListener(e -> setDate(date.minusDays(1)));
        next.addActionListener(e -> setDate(date.plusDays(1)));

        text.setIcon(Icons.calendar(Theme.PRIMARY, 16));
        text.setIconTextGap(10);
        text.setFont(Theme.font(Font.PLAIN, 14));
        text.setForeground(Theme.TEXT);
        text.setHorizontalAlignment(SwingConstants.CENTER);
        text.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        text.setToolTipText("Klik untuk membuka kalender");
        text.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openCalendar();
            }
        });

        add(prev, BorderLayout.WEST);
        add(text, BorderLayout.CENTER);
        add(next, BorderLayout.EAST);
        refreshText();
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate d) {
        if (d.equals(date)) {
            return;
        }
        date = d;
        refreshText();
        if (onChange != null) {
            onChange.run();
        }
    }

    public void setOnChange(Runnable r) {
        this.onChange = r;
    }

    private void refreshText() {
        text.setText(format(date));
    }

    public static String format(LocalDate d) {
        String day = d.getDayOfWeek().getDisplayName(TextStyle.FULL, ID);
        String mon = d.getMonth().getDisplayName(TextStyle.SHORT, ID);
        return cap(day) + ", " + d.getDayOfMonth() + " " + cap(mon) + " " + d.getYear();
    }

    public static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------------ popup kalender
    private void openCalendar() {
        shownMonth = YearMonth.from(date);
        final JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER_STRONG));
        final JPanel holder = new JPanel(new BorderLayout());
        holder.setBackground(Theme.SURFACE);
        holder.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        rebuild(holder, popup);
        popup.add(holder);
        popup.show(this, 0, getHeight() + 4);
    }

    private void rebuild(final JPanel holder, final JPopupMenu popup) {
        holder.removeAll();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        ModernButton p = new ModernButton("", Icons.chevron(Theme.TEXT, 14, 0), ModernButton.Style.GHOST).compact();
        ModernButton n = new ModernButton("", Icons.chevron(Theme.TEXT, 14, 1), ModernButton.Style.GHOST).compact();
        JLabel title = new JLabel(cap(shownMonth.getMonth().getDisplayName(TextStyle.FULL, ID)) + " " + shownMonth.getYear(),
                SwingConstants.CENTER);
        title.setFont(Theme.font(Font.BOLD, 14));
        p.addActionListener(e -> {
            shownMonth = shownMonth.minusMonths(1);
            rebuild(holder, popup);
        });
        n.addActionListener(e -> {
            shownMonth = shownMonth.plusMonths(1);
            rebuild(holder, popup);
        });
        header.add(p, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(n, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(0, 7, 4, 4));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        String[] names = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
        for (String s : names) {
            JLabel l = new JLabel(s, SwingConstants.CENTER);
            l.setFont(Theme.font(Font.BOLD, 11));
            l.setForeground(Theme.TEXT_SOFT);
            grid.add(l);
        }
        LocalDate first = shownMonth.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1;
        for (int i = 0; i < offset; i++) {
            grid.add(new JLabel());
        }
        LocalDate today = LocalDate.now();
        for (int d = 1; d <= shownMonth.lengthOfMonth(); d++) {
            final LocalDate day = shownMonth.atDay(d);
            DayButton b = new DayButton(day, day.equals(date), day.equals(today));
            b.setEnabled(!day.isBefore(today));
            b.addActionListener(e -> {
                popup.setVisible(false);
                setDate(day);
            });
            grid.add(b);
        }

        ModernButton todayBtn = new ModernButton("Hari ini", ModernButton.Style.GHOST).compact();
        todayBtn.addActionListener(e -> {
            popup.setVisible(false);
            setDate(LocalDate.now());
        });
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        south.add(todayBtn, BorderLayout.EAST);

        holder.add(header, BorderLayout.NORTH);
        holder.add(grid, BorderLayout.CENTER);
        holder.add(south, BorderLayout.SOUTH);
        holder.revalidate();
        holder.repaint();
        popup.pack();
    }

    private static class DayButton extends JButton {
        private final boolean selected;
        private final boolean today;

        DayButton(LocalDate d, boolean selected, boolean today) {
            super(String.valueOf(d.getDayOfMonth()));
            this.selected = selected;
            this.today = today;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setPreferredSize(new Dimension(36, 32));
            setFont(Theme.font(selected || today ? Font.BOLD : Font.PLAIN, 13));
            setForeground(selected ? Color.WHITE : today ? Theme.PRIMARY : Theme.TEXT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            if (selected) {
                g2.setColor(Theme.PRIMARY);
                g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            } else if (getModel().isRollover() && isEnabled()) {
                g2.setColor(Theme.PRIMARY_SOFT);
                g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            } else if (today) {
                g2.setColor(Theme.PRIMARY);
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
