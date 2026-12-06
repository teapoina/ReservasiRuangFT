package reservasi.client.ui.kit;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import javax.swing.JComponent;

import reservasi.common.ScheduleItem;

/**
 * Tampilan jadwal satu hari (07:00 - 21:00) berbentuk timeline vertikal.
 * - Blok biru = kuliah rutin, hijau = peminjaman disetujui, kuning = menunggu keputusan.
 * - Pengguna bisa menyeret (drag) pada timeline untuk memilih jam, kelipatan 15 menit.
 * - Pilihan pengguna digambar sebagai kotak putus-putus: biru (aman), merah (bentrok), kuning (ada antrean).
 */
public class TimelinePanel extends JComponent {

    public interface SelectionListener {
        void onSelect(LocalTime start, LocalTime end);
    }

    public static final int STATE_FREE = 0;
    public static final int STATE_CONFLICT = 1;
    public static final int STATE_WARNING = 2;

    private static final int START_H = 7;
    private static final int END_H = 21;
    private static final int HOUR = 58;
    private static final int TOP = 16;
    private static final int GUTTER = 66;

    private final List<ScheduleItem> items = new ArrayList<ScheduleItem>();
    private final List<Rectangle> blockRects = new ArrayList<Rectangle>();
    private final List<ScheduleItem> blockItems = new ArrayList<ScheduleItem>();

    private LocalTime selStart;
    private LocalTime selEnd;
    private int selState = STATE_FREE;
    private LocalTime nowLine;
    private SelectionListener listener;
    private LocalTime anchor;

    public TimelinePanel() {
        setPreferredSize(new Dimension(420, TOP * 2 + HOUR * (END_H - START_H)));
        setOpaque(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        setToolTipText("");
        MouseAdapter m = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                anchor = timeAt(e.getY());
                if (!anchor.isBefore(LocalTime.of(END_H, 0))) {
                    anchor = LocalTime.of(END_H, 0).minusMinutes(15);
                }
                selStart = anchor;
                selEnd = anchor.plusMinutes(15);
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (anchor == null) {
                    return;
                }
                LocalTime t = timeAt(e.getY());
                if (t.equals(anchor)) {
                    selStart = anchor;
                    selEnd = anchor.plusMinutes(15);
                } else if (t.isBefore(anchor)) {
                    selStart = t;
                    selEnd = anchor;
                } else {
                    selStart = anchor;
                    selEnd = t;
                }
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (anchor != null && listener != null) {
                    listener.onSelect(selStart, selEnd);
                }
                anchor = null;
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    public void setSelectionListener(SelectionListener l) {
        this.listener = l;
    }

    public void setItems(List<ScheduleItem> list) {
        items.clear();
        items.addAll(list);
        repaint();
    }

    public void setSelection(LocalTime start, LocalTime end, int state) {
        this.selStart = start;
        this.selEnd = end;
        this.selState = state;
        repaint();
    }

    /** Garis merah "sekarang", null untuk menyembunyikan (bila bukan hari ini). */
    public void setNowLine(LocalTime t) {
        this.nowLine = t;
        repaint();
    }

    public int yOf(LocalTime t) {
        int minutes = t.getHour() * 60 + t.getMinute() - START_H * 60;
        return TOP + minutes * HOUR / 60;
    }

    private LocalTime timeAt(int y) {
        int minutes = (y - TOP) * 60 / HOUR;
        minutes = Math.round(minutes / 15f) * 15;
        minutes = Math.max(0, Math.min(minutes, (END_H - START_H) * 60));
        return LocalTime.of(START_H, 0).plusMinutes(minutes);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        for (int i = 0; i < blockRects.size(); i++) {
            if (blockRects.get(i).contains(e.getPoint())) {
                ScheduleItem it = blockItems.get(i);
                return "<html><b>" + it.getTitle() + "</b><br>" + it.getStartTime() + " - " + it.getEndTime()
                        + " &middot; " + Theme.statusLabel(it.getStatus()) + "</html>";
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth();
        g2.setColor(Theme.SURFACE);
        g2.fillRect(0, 0, w, getHeight());

        // ---- grid jam ----
        Font hourFont = Theme.font(Font.PLAIN, 11);
        g2.setFont(hourFont);
        FontMetrics fm = g2.getFontMetrics();
        for (int h = START_H; h <= END_H; h++) {
            int y = yOf(LocalTime.of(h, 0));
            g2.setColor(Theme.BORDER);
            g2.drawLine(GUTTER, y, w - 14, y);
            g2.setColor(Theme.TEXT_SOFT);
            String label = String.format("%02d:00", h);
            g2.drawString(label, GUTTER - 14 - fm.stringWidth(label), y + fm.getAscent() / 2 - 1);
            if (h < END_H) {
                int yh = yOf(LocalTime.of(h, 30));
                g2.setColor(new Color(0xF1F3F7));
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] {4f, 4f}, 0f));
                g2.drawLine(GUTTER, yh, w - 14, yh);
                g2.setStroke(new BasicStroke(1f));
            }
        }

        // ---- blok jadwal (dengan pembagian lajur bila bertumpuk) ----
        blockRects.clear();
        blockItems.clear();
        List<ScheduleItem> sorted = new ArrayList<ScheduleItem>(items);
        Collections.sort(sorted, new Comparator<ScheduleItem>() {
            public int compare(ScheduleItem a, ScheduleItem b) {
                int c = a.getStartTime().compareTo(b.getStartTime());
                return c != 0 ? c : a.getEndTime().compareTo(b.getEndTime());
            }
        });
        int n = sorted.size();
        int[] lane = new int[n];
        int[] laneCount = new int[n];
        int i = 0;
        while (i < n) {
            List<LocalTime> laneEnds = new ArrayList<LocalTime>();
            LocalTime clusterEnd = LocalTime.parse(sorted.get(i).getEndTime());
            int j = i;
            while (j < n && (j == i || LocalTime.parse(sorted.get(j).getStartTime()).isBefore(clusterEnd))) {
                LocalTime s = LocalTime.parse(sorted.get(j).getStartTime());
                LocalTime e = LocalTime.parse(sorted.get(j).getEndTime());
                int k = 0;
                while (k < laneEnds.size() && laneEnds.get(k).isAfter(s)) {
                    k++;
                }
                if (k == laneEnds.size()) {
                    laneEnds.add(e);
                } else {
                    laneEnds.set(k, e);
                }
                lane[j] = k;
                if (e.isAfter(clusterEnd)) {
                    clusterEnd = e;
                }
                j++;
            }
            for (int k = i; k < j; k++) {
                laneCount[k] = laneEnds.size();
            }
            i = j;
        }

        int area = w - GUTTER - 22;
        for (int k = 0; k < n; k++) {
            ScheduleItem it = sorted.get(k);
            int y1 = yOf(LocalTime.parse(it.getStartTime()));
            int y2 = yOf(LocalTime.parse(it.getEndTime()));
            int lw = area / laneCount[k];
            Rectangle r = new Rectangle(GUTTER + 6 + lane[k] * lw, y1 + 2, lw - 6, Math.max(18, y2 - y1 - 4));
            paintBlock(g2, it, r);
            blockRects.add(r);
            blockItems.add(it);
        }

        if (items.isEmpty()) {
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.setColor(Theme.TEXT_SOFT);
            g2.drawString("Belum ada jadwal di ruang ini pada tanggal tersebut", GUTTER + 10, TOP + HOUR / 2 + 4);
        }

        // ---- garis waktu sekarang ----
        if (nowLine != null && !nowLine.isBefore(LocalTime.of(START_H, 0)) && nowLine.isBefore(LocalTime.of(END_H, 0))) {
            int y = yOf(nowLine);
            g2.setColor(Theme.DANGER);
            g2.fillOval(GUTTER - 4, y - 4, 8, 8);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(GUTTER, y, w - 14, y);
            g2.setStroke(new BasicStroke(1f));
        }

        // ---- pilihan pengguna ----
        if (selStart != null && selEnd != null && selStart.isBefore(selEnd)) {
            Color c = selState == STATE_CONFLICT ? Theme.DANGER : selState == STATE_WARNING ? Theme.WARNING : Theme.PRIMARY;
            int y1 = yOf(selStart);
            int y2 = yOf(selEnd);
            int x = GUTTER + 2;
            int sw = area + 6;
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 28));
            g2.fillRoundRect(x, y1, sw, y2 - y1, 10, 10);
            g2.setColor(c);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    new float[] {6f, 4f}, 0f));
            g2.drawRoundRect(x, y1, sw, y2 - y1, 10, 10);
            g2.setStroke(new BasicStroke(1f));

            String tag = "Pilihan Anda  " + selStart + " - " + selEnd;
            g2.setFont(Theme.font(Font.BOLD, 11));
            FontMetrics tf = g2.getFontMetrics();
            int tw = tf.stringWidth(tag) + 16;
            int th = 20;
            int tx = x + sw - tw - 6;
            int ty = y1 - th / 2;
            if (ty < 2) {
                ty = y1 + 4;
            }
            g2.setColor(c);
            g2.fillRoundRect(tx, ty, tw, th, th, th);
            g2.setColor(Color.WHITE);
            g2.drawString(tag, tx + 8, ty + (th - tf.getHeight()) / 2 + tf.getAscent());
        }
        g2.dispose();
    }

    private void paintBlock(Graphics2D g2, ScheduleItem it, Rectangle r) {
        Color[] c = Theme.statusColors(it.getStatus());
        g2.setColor(c[1]);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g2.setColor(c[0]);
        g2.fillRoundRect(r.x, r.y, 5, r.height, 5, 5);

        Shape oldClip = g2.getClip();
        g2.clipRect(r.x + 8, r.y, r.width - 12, r.height);
        g2.setFont(Theme.font(Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int ty = r.y + 6 + fm.getAscent();
        g2.setColor(Theme.TEXT);
        g2.drawString(it.getTitle(), r.x + 12, ty);
        if (r.height >= 38) {
            g2.setFont(Theme.font(Font.PLAIN, 11));
            g2.setColor(c[0].darker());
            String sub = it.getStartTime() + " - " + it.getEndTime() + "  ·  " + Theme.statusLabel(it.getStatus());
            g2.drawString(sub, r.x + 12, ty + 17);
        }
        g2.setClip(oldClip);
    }
}
