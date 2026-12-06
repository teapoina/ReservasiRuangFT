package reservasi.client.ui.kit;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

/** Label berbentuk kapsul, opsional dengan titik warna di kiri (seperti badge "Tahun Akademik"). */
public class Pill extends JLabel {

    private Color fill;
    private Color dot;
    private Color line;

    public Pill(String text, Color fill, Color fg) {
        super(text);
        this.fill = fill;
        setForeground(fg);
        setFont(Theme.font(Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        setOpaque(false);
    }

    public Pill withDot(Color c) {
        this.dot = c;
        setBorder(BorderFactory.createEmptyBorder(5, 26, 5, 12));
        return this;
    }

    public Pill withLine(Color c) {
        this.line = c;
        return this;
    }

    public void setColors(Color fill, Color fg, Color dot) {
        this.fill = fill;
        this.dot = dot;
        setForeground(fg);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int h = getHeight();
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, h - 1, h, h);
        if (line != null) {
            g2.setColor(line);
            g2.drawRoundRect(0, 0, getWidth() - 1, h - 1, h, h);
        }
        if (dot != null) {
            g2.setColor(dot);
            g2.fillOval(12, h / 2 - 4, 8, 8);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    /** Pill khusus status booking. */
    public static Pill status(String status) {
        Color[] c = Theme.statusColors(status);
        return new Pill(Theme.statusLabel(status), c[1], c[0]).withDot(c[0]);
    }
}
