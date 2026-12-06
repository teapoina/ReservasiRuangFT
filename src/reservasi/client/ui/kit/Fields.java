package reservasi.client.ui.kit;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** Kumpulan helper untuk menata input, combo, tabel, dan scroll agar seragam. */
public final class Fields {

    private Fields() {
    }

    /** Garis tepi membulat dengan padding dalam. */
    public static class RoundedLineBorder extends AbstractBorder {
        private Color color;
        private final int radius;
        private final Insets pad;

        public RoundedLineBorder(Color color, int radius, Insets pad) {
            this.color = color;
            this.radius = radius;
            this.pad = pad;
        }

        public void setColor(Color c) {
            this.color = c;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = Theme.aa(g);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, radius, radius);
            if (color.equals(Theme.PRIMARY)) {
                g2.setColor(new Color(37, 99, 235, 40));
                g2.drawRoundRect(x + 1, y + 1, w - 3, h - 3, radius - 2, radius - 2);
            }
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(pad.top, pad.left, pad.bottom, pad.right);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(pad.top, pad.left, pad.bottom, pad.right);
            return insets;
        }
    }

    /** Label kecil di atas input. */
    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 12));
        l.setForeground(Theme.TEXT_MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 0));
        return l;
    }

    public static JLabel title(String text, float size) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, size));
        l.setForeground(Theme.TEXT);
        return l;
    }

    public static JLabel muted(String text, float size) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.PLAIN, size));
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    /** Input teks: tepi membulat, biru saat fokus. */
    public static <T extends JTextField> T styleField(final T f) {
        final RoundedLineBorder border = new RoundedLineBorder(Theme.BORDER_STRONG, 10, new Insets(10, 12, 10, 12));
        f.setBorder(border);
        f.setBackground(Theme.SURFACE);
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.PRIMARY);
        f.setFont(Theme.font(Font.PLAIN, 14));
        f.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                border.setColor(Theme.PRIMARY);
                f.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                border.setColor(Theme.BORDER_STRONG);
                f.repaint();
            }
        });
        return f;
    }

    /** Combo box datar dengan panah chevron. */
    public static <T> JComboBox<T> styleCombo(JComboBox<T> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton b = new JButton(Icons.chevron(Theme.TEXT_MUTED, 14, 2));
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusPainted(false);
                b.setOpaque(false);
                return b;
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup p = new BasicComboPopup(comboBox);
                p.setBorder(BorderFactory.createLineBorder(Theme.BORDER_STRONG));
                return p;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(Theme.SURFACE);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        combo.setBorder(new RoundedLineBorder(Theme.BORDER_STRONG, 10, new Insets(4, 4, 4, 6)));
        combo.setBackground(Theme.SURFACE);
        combo.setForeground(Theme.TEXT);
        combo.setFont(Theme.font(Font.PLAIN, 14));
        combo.setRenderer(new DefaultTableCellRendererList());
        combo.setMaximumRowCount(10);
        return combo;
    }

    /** Renderer item combo dengan padding. */
    private static class DefaultTableCellRendererList extends javax.swing.DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
            l.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            if (!selected) {
                l.setBackground(Theme.SURFACE);
            }
            return l;
        }
    }

    /** JScrollPane tanpa bingkai, scrollbar tipis membulat. */
    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Theme.SURFACE);
        sp.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new ThinScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 10));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(10, 10));
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.getVerticalScrollBar().setOpaque(false);
        return sp;
    }

    public static class ThinScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0xC7CED9);
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int o) {
            return zero();
        }

        @Override
        protected JButton createIncreaseButton(int o) {
            return zero();
        }

        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            // transparan
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) {
                return;
            }
            Graphics2D g2 = Theme.aa(g);
            g2.setColor(isThumbRollover() ? new Color(0xA9B3C2) : thumbColor);
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            if (vertical) {
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            } else {
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            }
            g2.dispose();
        }
    }

    /** Tabel bergaya modern: baris tinggi, tanpa grid, header abu-abu. */
    public static void styleTable(JTable t) {
        t.setRowHeight(44);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setBackground(Theme.SURFACE);
        t.setSelectionBackground(Theme.PRIMARY_SOFT);
        t.setSelectionForeground(Theme.TEXT);
        t.setFont(Theme.font(Font.PLAIN, 13));
        t.setFocusable(true);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 40));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean s, boolean f,
                                                           int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, s, f, row, col);
                l.setText(value == null ? "" : value.toString().toUpperCase());
                l.setFont(Theme.font(Font.BOLD, 11));
                l.setForeground(Theme.TEXT_MUTED);
                l.setBackground(Theme.SURFACE_ALT);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                        BorderFactory.createEmptyBorder(0, 14, 0, 8)));
                return l;
            }
        });
        CellRenderer cell = new CellRenderer();
        for (int i = 0; i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setCellRenderer(cell);
        }
    }

    /** Renderer sel standar: padding + garis pemisah antarbaris. */
    public static class CellRenderer extends DefaultTableCellRenderer {
        static final Border PAD = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 14, 0, 8));

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean s, boolean f,
                                                       int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, s, false, row, col);
            l.setBorder(PAD);
            l.setHorizontalAlignment(LEFT);
            l.setForeground(col == 0 ? Theme.TEXT_MUTED : Theme.TEXT);
            if (!s) {
                l.setBackground(Theme.SURFACE);
            }
            return l;
        }
    }

    /** Renderer kolom status: menggambar pill berwarna. */
    public static class StatusCellRenderer extends DefaultTableCellRenderer {
        private String status = "";
        private boolean selected;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean s, boolean f,
                                                       int row, int col) {
            status = value == null ? "" : value.toString();
            selected = s;
            setText("");
            setBorder(CellRenderer.PAD);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            g2.setColor(selected ? Theme.PRIMARY_SOFT : Theme.SURFACE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Theme.BORDER);
            g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            Color[] c = Theme.statusColors(status);
            String text = Theme.statusLabel(status);
            g2.setFont(Theme.font(Font.BOLD, 12));
            int tw = g2.getFontMetrics().stringWidth(text);
            int h = 24;
            int w = tw + 32;
            int x = 14;
            int y = (getHeight() - h) / 2;
            g2.setColor(c[1]);
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(c[0]);
            g2.fillOval(x + 10, y + h / 2 - 3, 7, 7);
            g2.drawString(text, x + 22, y + (h - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent());
            g2.dispose();
        }
    }
}
