package reservasi.client.ui.kit;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;

/** Daftar notifikasi live bergaya feed (terbaru di atas). */
public class NotificationFeed extends JList<NotificationFeed.Item> {

    public static class Item {
        final Toast.Kind kind;
        final String title;
        final String message;
        final String time;

        Item(Toast.Kind kind, String title, String message) {
            this.kind = kind;
            this.title = title;
            this.message = message;
            this.time = new SimpleDateFormat("HH:mm:ss").format(new Date());
        }
    }

    private final DefaultListModel<Item> model;

    public NotificationFeed() {
        super(new DefaultListModel<Item>());
        model = (DefaultListModel<Item>) getModel();
        setCellRenderer(new Renderer());
        setFixedCellHeight(76);
        setBackground(Theme.SURFACE);
        setSelectionBackground(Theme.SURFACE);
    }

    public void add(Toast.Kind kind, String title, String message) {
        model.add(0, new Item(kind, title, message));
        if (model.size() > 300) {
            model.remove(model.size() - 1);
        }
    }

    private static class Renderer implements ListCellRenderer<Item> {
        @Override
        public Component getListCellRendererComponent(JList<? extends Item> list, Item item, int index,
                                                      boolean selected, boolean focus) {
            final Color[] c;
            Icon icon;
            switch (item.kind) {
                case SUCCESS: c = new Color[] {Theme.SUCCESS, Theme.SUCCESS_SOFT}; icon = Icons.check(c[0], 16); break;
                case ERROR: c = new Color[] {Theme.DANGER, Theme.DANGER_SOFT}; icon = Icons.cross(c[0], 16); break;
                case WARNING: c = new Color[] {Theme.WARNING, Theme.WARNING_SOFT}; icon = Icons.bell(c[0], 16); break;
                default: c = new Color[] {Theme.PRIMARY, Theme.INFO_SOFT}; icon = Icons.bell(c[0], 16); break;
            }
            JPanel row = new JPanel(new BorderLayout(14, 0));
            row.setBackground(Theme.SURFACE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    BorderFactory.createEmptyBorder(12, 18, 12, 18)));

            JLabel iconBox = new JLabel(icon, SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Theme.aa(g);
                    g2.setColor(c[1]);
                    g2.fillOval(0, (getHeight() - 38) / 2, 38, 38);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            iconBox.setPreferredSize(new Dimension(38, 38));

            JLabel title = new JLabel(item.title);
            title.setFont(Theme.font(Font.BOLD, 14));
            title.setForeground(Theme.TEXT);
            JLabel msg = new JLabel(item.message);
            msg.setFont(Theme.font(Font.PLAIN, 13));
            msg.setForeground(Theme.TEXT_MUTED);
            JPanel text = new JPanel(new BorderLayout(0, 3));
            text.setOpaque(false);
            text.add(title, BorderLayout.NORTH);
            text.add(msg, BorderLayout.CENTER);

            JLabel time = new JLabel(item.time);
            time.setFont(Theme.font(Font.PLAIN, 12));
            time.setForeground(Theme.TEXT_SOFT);

            row.add(iconBox, BorderLayout.WEST);
            row.add(text, BorderLayout.CENTER);
            row.add(time, BorderLayout.EAST);
            return row;
        }
    }
}
