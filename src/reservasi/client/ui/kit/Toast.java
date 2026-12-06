package reservasi.client.ui.kit;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Notifikasi "toast" di pojok kanan atas jendela, hilang otomatis.
 * Digambar di JLayeredPane milik frame, jadi tidak butuh jendela OS tambahan.
 */
public class Toast {

    public enum Kind { SUCCESS, ERROR, WARNING, INFO }

    private static final int WIDTH = 360;
    private static final int TOP = 84;
    private static final int GAP = 10;

    private final JFrame frame;
    private final List<JComponent> stack = new ArrayList<JComponent>();

    public Toast(JFrame frame) {
        this.frame = frame;
        frame.getRootPane().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layout();
            }
        });
    }

    public void show(Kind kind, String title, String message) {
        final Color accent;
        final Color soft;
        Icon icon;
        switch (kind) {
            case SUCCESS: accent = Theme.SUCCESS; soft = Theme.SUCCESS_SOFT; icon = Icons.check(accent, 16); break;
            case ERROR: accent = Theme.DANGER; soft = Theme.DANGER_SOFT; icon = Icons.cross(accent, 16); break;
            case WARNING: accent = Theme.WARNING; soft = Theme.WARNING_SOFT; icon = Icons.bell(accent, 16); break;
            default: accent = Theme.PRIMARY; soft = Theme.INFO_SOFT; icon = Icons.bell(accent, 16); break;
        }

        final RoundedPanel card = new RoundedPanel(new BorderLayout(12, 0), Color.WHITE, 14).withShadow();
        card.withBorder(Theme.BORDER);
        card.padding(14, 16, 14, 16);

        JLabel iconBox = new JLabel(icon) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(soft);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        iconBox.setHorizontalAlignment(JLabel.CENTER);
        iconBox.setPreferredSize(new Dimension(34, 34));
        JPanel iconWrap = new JPanel(new BorderLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(iconBox, BorderLayout.NORTH);

        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.BOLD, 14));
        t.setForeground(Theme.TEXT);
        JLabel m = new JLabel("<html><div style='width:205px'>" + escape(message) + "</div></html>");
        m.setFont(Theme.font(Font.PLAIN, 13));
        m.setForeground(Theme.TEXT_MUTED);
        m.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
        JPanel text = new JPanel(new BorderLayout());
        text.setOpaque(false);
        text.add(t, BorderLayout.NORTH);
        text.add(m, BorderLayout.CENTER);

        card.add(iconWrap, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);

        t.setForeground(accent.darker());

        final JPanel holder = new JPanel(new BorderLayout(0, 0));
        holder.setOpaque(false);
        holder.add(card, BorderLayout.CENTER);

        holder.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                remove(holder);
            }
        });
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                remove(holder);
            }
        });

        stack.add(0, holder);
        frame.getLayeredPane().add(holder, JLayeredPane.POPUP_LAYER);
        while (stack.size() > 4) {
            remove(stack.get(stack.size() - 1));
        }
        layout();

        Timer timer = new Timer(kind == Kind.ERROR || kind == Kind.WARNING ? 7000 : 5000, null);
        timer.addActionListener(e -> {
            remove(holder);
            ((Timer) e.getSource()).stop();
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void remove(JComponent c) {
        if (stack.remove(c)) {
            frame.getLayeredPane().remove(c);
            layout();
        }
    }

    private void layout() {
        JLayeredPane lp = frame.getLayeredPane();
        int y = TOP;
        for (JComponent c : stack) {
            Dimension d = c.getPreferredSize();
            int h = d.height;
            c.setBounds(lp.getWidth() - WIDTH - 20, y, WIDTH, h);
            y += h + GAP;
        }
        lp.revalidate();
        lp.repaint();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
