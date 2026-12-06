package reservasi.client.ui.kit;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

import javax.swing.Icon;

/** Ikon vektor sederhana (digambar sendiri, tidak bergantung pada font emoji). */
public final class Icons {

    private Icons() {
    }

    private abstract static class Base implements Icon {
        final int size;
        final Color color;

        Base(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = Theme.aa(g);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.6f, size / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g2, size);
            g2.dispose();
        }

        abstract void draw(Graphics2D g, int s);
    }

    public static Icon dot(final Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.fillOval(0, 0, s, s);
            }
        };
    }

    public static Icon check(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.18, s * 0.52);
                p.lineTo(s * 0.42, s * 0.75);
                p.lineTo(s * 0.84, s * 0.28);
                g.draw(p);
            }
        };
    }

    public static Icon cross(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawLine((int) (s * 0.25), (int) (s * 0.25), (int) (s * 0.75), (int) (s * 0.75));
                g.drawLine((int) (s * 0.75), (int) (s * 0.25), (int) (s * 0.25), (int) (s * 0.75));
            }
        };
    }

    public static Icon chevron(Color c, int size, final int direction) {
        // direction: 0 kiri, 1 kanan, 2 bawah
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                Path2D p = new Path2D.Float();
                if (direction == 0) {
                    p.moveTo(s * 0.62, s * 0.2); p.lineTo(s * 0.35, s * 0.5); p.lineTo(s * 0.62, s * 0.8);
                } else if (direction == 1) {
                    p.moveTo(s * 0.38, s * 0.2); p.lineTo(s * 0.65, s * 0.5); p.lineTo(s * 0.38, s * 0.8);
                } else {
                    p.moveTo(s * 0.22, s * 0.38); p.lineTo(s * 0.5, s * 0.65); p.lineTo(s * 0.78, s * 0.38);
                }
                g.draw(p);
            }
        };
    }

    public static Icon calendar(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawRoundRect((int) (s * 0.12), (int) (s * 0.2), (int) (s * 0.76), (int) (s * 0.68), 4, 4);
                g.drawLine((int) (s * 0.12), (int) (s * 0.42), (int) (s * 0.88), (int) (s * 0.42));
                g.drawLine((int) (s * 0.32), (int) (s * 0.08), (int) (s * 0.32), (int) (s * 0.28));
                g.drawLine((int) (s * 0.68), (int) (s * 0.08), (int) (s * 0.68), (int) (s * 0.28));
            }
        };
    }

    public static Icon clock(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawOval((int) (s * 0.1), (int) (s * 0.1), (int) (s * 0.8), (int) (s * 0.8));
                g.drawLine(s / 2, s / 2, s / 2, (int) (s * 0.28));
                g.drawLine(s / 2, s / 2, (int) (s * 0.68), (int) (s * 0.6));
            }
        };
    }

    public static Icon login(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawLine((int) (s * 0.1), s / 2, (int) (s * 0.6), s / 2);
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.42, s * 0.3); p.lineTo(s * 0.62, s * 0.5); p.lineTo(s * 0.42, s * 0.7);
                g.draw(p);
                Path2D d = new Path2D.Float();
                d.moveTo(s * 0.55, s * 0.12); d.lineTo(s * 0.88, s * 0.12); d.lineTo(s * 0.88, s * 0.88);
                d.lineTo(s * 0.55, s * 0.88);
                g.draw(d);
            }
        };
    }

    public static Icon refresh(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawArc((int) (s * 0.15), (int) (s * 0.15), (int) (s * 0.7), (int) (s * 0.7), 40, 280);
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.62, s * 0.12); p.lineTo(s * 0.82, s * 0.2); p.lineTo(s * 0.76, s * 0.42);
                g.draw(p);
            }
        };
    }

    public static Icon bell(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.2, s * 0.72);
                p.lineTo(s * 0.8, s * 0.72);
                p.curveTo(s * 0.7, s * 0.6, s * 0.72, s * 0.5, s * 0.72, s * 0.42);
                p.curveTo(s * 0.72, s * 0.2, s * 0.28, s * 0.2, s * 0.28, s * 0.42);
                p.curveTo(s * 0.28, s * 0.5, s * 0.3, s * 0.6, s * 0.2, s * 0.72);
                g.draw(p);
                g.drawLine((int) (s * 0.42), (int) (s * 0.86), (int) (s * 0.58), (int) (s * 0.86));
            }
        };
    }

    public static Icon door(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawRoundRect((int) (s * 0.22), (int) (s * 0.1), (int) (s * 0.56), (int) (s * 0.8), 3, 3);
                g.fillOval((int) (s * 0.58), (int) (s * 0.48), Math.max(2, s / 9), Math.max(2, s / 9));
            }
        };
    }

    public static Icon user(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                g.drawOval((int) (s * 0.32), (int) (s * 0.1), (int) (s * 0.36), (int) (s * 0.36));
                g.drawArc((int) (s * 0.14), (int) (s * 0.55), (int) (s * 0.72), (int) (s * 0.6), 0, 180);
            }
        };
    }

    public static Icon shield(Color c, int size) {
        return new Base(size, c) {
            void draw(Graphics2D g, int s) {
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.5, s * 0.08);
                p.lineTo(s * 0.85, s * 0.22);
                p.curveTo(s * 0.85, s * 0.6, s * 0.7, s * 0.8, s * 0.5, s * 0.92);
                p.curveTo(s * 0.3, s * 0.8, s * 0.15, s * 0.6, s * 0.15, s * 0.22);
                p.closePath();
                g.draw(p);
            }
        };
    }
}
