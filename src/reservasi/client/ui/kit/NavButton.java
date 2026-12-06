package reservasi.client.ui.kit;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;

/** Item menu navbar berbentuk pill, dengan badge angka opsional. */
public class NavButton extends JButton {

    private boolean active;
    private int badge;

    public NavButton(String text) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Theme.font(Font.PLAIN, 14));
        setForeground(Theme.TEXT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        updateBorder();
    }

    public void setActive(boolean active) {
        this.active = active;
        setForeground(active ? Theme.PRIMARY : Theme.TEXT);
        setFont(Theme.font(active ? Font.BOLD : Font.PLAIN, 14));
        repaint();
    }

    public void setBadge(int badge) {
        this.badge = badge;
        updateBorder();
        revalidate();
        repaint();
    }

    private void updateBorder() {
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, badge > 0 ? 40 : 16));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        if (active) {
            g2.setColor(Theme.PRIMARY_SOFT);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        } else if (getModel().isRollover()) {
            g2.setColor(Theme.SURFACE_ALT);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        g2.dispose();
        super.paintComponent(g);

        if (badge > 0) {
            Graphics2D b = Theme.aa(g);
            String t = badge > 99 ? "99+" : String.valueOf(badge);
            b.setFont(Theme.font(Font.BOLD, 11));
            FontMetrics fm = b.getFontMetrics();
            int w = Math.max(20, fm.stringWidth(t) + 10);
            int h = 20;
            int x = getWidth() - w - 12;
            int y = (getHeight() - h) / 2;
            b.setColor(active ? Theme.PRIMARY : Theme.DANGER);
            b.fillRoundRect(x, y, w, h, h, h);
            b.setColor(java.awt.Color.WHITE);
            b.drawString(t, x + (w - fm.stringWidth(t)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            b.dispose();
        }
    }
}
