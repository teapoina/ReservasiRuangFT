package reservasi.client.ui.kit;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Panel kartu dengan sudut membulat, garis tepi tipis, dan bayangan halus opsional. */
public class RoundedPanel extends JPanel {

    private static final int SHADOW = 6;

    private Color fill;
    private Color borderColor;
    private final int radius;
    private boolean shadow;

    public RoundedPanel(LayoutManager layout, Color fill, int radius) {
        super(layout);
        this.fill = fill;
        this.radius = radius;
        setOpaque(false);
    }

    public RoundedPanel withBorder(Color c) {
        this.borderColor = c;
        repaint();
        return this;
    }

    public RoundedPanel withShadow() {
        this.shadow = true;
        return this;
    }

    /** Padding isi kartu, sudah termasuk ruang untuk bayangan. */
    public RoundedPanel padding(int top, int left, int bottom, int right) {
        int s = shadow ? SHADOW : 0;
        setBorder(BorderFactory.createEmptyBorder(top + (s / 3), left + s / 2, bottom + s, right + s / 2));
        return this;
    }

    public void setFill(Color c) {
        this.fill = c;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth();
        int h = getHeight();
        int x = 0;
        int y = 0;
        if (shadow) {
            x = SHADOW / 2;
            y = SHADOW / 3;
            w -= SHADOW;
            h -= SHADOW;
            for (int i = SHADOW; i >= 1; i--) {
                g2.setColor(new Color(15, 30, 70, 5 + (SHADOW - i)));
                g2.fillRoundRect(x - i / 2, y + i / 2, w + i, h + i / 2, radius + i, radius + i);
            }
        }
        g2.setColor(fill);
        g2.fillRoundRect(x, y, w - 1, h - 1, radius, radius);
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(x, y, w - 1, h - 1, radius, radius);
        }
        g2.dispose();
    }
}
