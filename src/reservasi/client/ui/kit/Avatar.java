package reservasi.client.ui.kit;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;

/** Lingkaran inisial nama pengguna, atau logomark aplikasi bila mode logo. */
public class Avatar extends JComponent {

    private final String text;
    private final Color bg;
    private final Color fg;
    private final boolean square;

    public Avatar(String name, int size) {
        this(initials(name), size, Theme.PRIMARY_SOFT, Theme.PRIMARY, false);
    }

    public Avatar(String text, int size, Color bg, Color fg, boolean square) {
        this.text = text;
        this.bg = bg;
        this.fg = fg;
        this.square = square;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    /** Logomark "FT" kotak membulat bergradasi. */
    public static Avatar logo(int size) {
        return new Avatar("FT", size, Theme.PRIMARY, Color.WHITE, true);
    }

    static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "?";
        }
        String clean = name.replaceAll("\\(.*?\\)", "").trim();
        String[] parts = clean.split("\\s+");
        String s = parts[0].substring(0, 1);
        if (parts.length > 1) {
            s += parts[1].substring(0, 1);
        }
        return s.toUpperCase();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int s = Math.min(getWidth(), getHeight());
        if (square) {
            g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.PRIMARY, s, s, Theme.NAVY_700));
            g2.fillRoundRect(0, 0, s, s, s / 3, s / 3);
            g2.setColor(new Color(255, 255, 255, 60));
            g2.drawRoundRect(2, 2, s - 5, s - 5, s / 3 - 2, s / 3 - 2);
        } else {
            g2.setColor(bg);
            g2.fillOval(0, 0, s, s);
        }
        g2.setColor(fg);
        g2.setFont(Theme.font(Font.BOLD, s * 0.38f));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (s - fm.stringWidth(text)) / 2;
        int ty = (s - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, tx, ty);
        g2.dispose();
    }
}
