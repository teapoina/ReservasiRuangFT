package reservasi.client.ui.kit;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

import javax.swing.JPanel;

/** Latar "hero" biru navy bergradasi dengan ornamen lingkaran transparan. */
public class GradientPanel extends JPanel {

    public GradientPanel(LayoutManager layout) {
        super(layout);
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, Theme.NAVY_900, w, h, Theme.NAVY_500));
        g2.fillRect(0, 0, w, h);

        // ornamen
        g2.setColor(new Color(255, 255, 255, 14));
        int r1 = Math.max(h, 260) * 2;
        g2.fillOval(w - r1 / 2, -r1 / 3, r1, r1);
        g2.setColor(new Color(255, 255, 255, 10));
        int r2 = Math.max(h, 200);
        g2.fillOval(w - r1 / 2 - r2 / 2, h - r2 / 3, r2, r2);

        // pola titik halus
        g2.setColor(new Color(255, 255, 255, 18));
        for (int x = 24; x < w * 0.45; x += 22) {
            for (int y = 18; y < h; y += 22) {
                g2.fillOval(x, y, 2, 2);
            }
        }
        g2.dispose();
    }
}
