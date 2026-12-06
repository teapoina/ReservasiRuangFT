package reservasi.client.ui.kit;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

/** Palet warna, font, dan pengaturan global tampilan (gaya portal akademik modern). */
public final class Theme {

    private Theme() {
    }

    // ---- Warna utama ----
    public static final Color NAVY_900 = new Color(0x0F1E46);
    public static final Color NAVY_700 = new Color(0x1C3473);
    public static final Color NAVY_500 = new Color(0x3A5A9E);
    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_HOVER = new Color(0x1D4ED8);
    public static final Color PRIMARY_SOFT = new Color(0xEAF1FF);

    public static final Color BG = new Color(0xF3F5F9);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SURFACE_ALT = new Color(0xF8FAFC);
    public static final Color BORDER = new Color(0xE4E8EF);
    public static final Color BORDER_STRONG = new Color(0xCDD4DF);

    public static final Color TEXT = new Color(0x111827);
    public static final Color TEXT_MUTED = new Color(0x667085);
    public static final Color TEXT_SOFT = new Color(0x98A2B3);

    public static final Color SUCCESS = new Color(0x16A34A);
    public static final Color SUCCESS_SOFT = new Color(0xDCFCE7);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color WARNING_SOFT = new Color(0xFEF3C7);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color DANGER_SOFT = new Color(0xFEE2E2);
    public static final Color INFO = new Color(0x2563EB);
    public static final Color INFO_SOFT = new Color(0xDBEAFE);

    public static final String FAMILY = pickFamily();

    private static String pickFamily() {
        Set<String> available = new HashSet<String>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] candidates = {"Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Roboto",
            "Noto Sans", "Fira Sans", "DejaVu Sans"};
        for (String c : candidates) {
            if (available.contains(c)) {
                return c;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, float size) {
        return new Font(FAMILY, style, Math.round(size));
    }

    /** Graphics2D dengan antialiasing aktif. Jangan lupa dispose(). */
    public static Graphics2D aa(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g2;
    }

    /** Warna status booking/jadwal: [warna utama, warna lembut]. */
    public static Color[] statusColors(String status) {
        if ("APPROVED".equals(status)) {
            return new Color[] {SUCCESS, SUCCESS_SOFT};
        }
        if ("PENDING".equals(status)) {
            return new Color[] {WARNING, WARNING_SOFT};
        }
        if ("REJECTED".equals(status)) {
            return new Color[] {DANGER, DANGER_SOFT};
        }
        return new Color[] {INFO, INFO_SOFT};
    }

    public static String statusLabel(String status) {
        if ("APPROVED".equals(status)) {
            return "Disetujui";
        }
        if ("PENDING".equals(status)) {
            return "Menunggu";
        }
        if ("REJECTED".equals(status)) {
            return "Ditolak";
        }
        if ("KULIAH".equals(status)) {
            return "Kuliah";
        }
        return status;
    }

    /** Contoh: "Semester Ganjil 2026/2027" (Agustus-Januari = Ganjil, Februari-Juli = Genap). */
    public static String semesterLabel(java.time.LocalDate d) {
        int m = d.getMonthValue();
        int y = d.getYear();
        if (m >= 8) {
            return "Semester Ganjil " + y + "/" + (y + 1);
        }
        if (m == 1) {
            return "Semester Ganjil " + (y - 1) + "/" + y;
        }
        return "Semester Genap " + (y - 1) + "/" + y;
    }

    /** Panggil sekali sebelum membuat komponen Swing. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.put("swing.boldMetal", Boolean.FALSE);
            MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception ignored) {
            // tetap jalan dengan default
        }
        FontUIResource base = new FontUIResource(font(Font.PLAIN, 13));
        String[] fontKeys = {"Label.font", "Button.font", "ToggleButton.font", "TextField.font",
            "PasswordField.font", "TextArea.font", "ComboBox.font", "List.font", "Table.font",
            "TableHeader.font", "ToolTip.font", "OptionPane.messageFont", "OptionPane.buttonFont",
            "Spinner.font", "FormattedTextField.font", "PopupMenu.font", "MenuItem.font", "TitledBorder.font"};
        for (String k : fontKeys) {
            UIManager.put(k, base);
        }
        UIManager.put("Panel.background", new ColorUIResource(BG));
        UIManager.put("OptionPane.background", new ColorUIResource(SURFACE));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(TEXT));
        UIManager.put("Table.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("List.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("ComboBox.background", new ColorUIResource(SURFACE));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(INFO_SOFT));
        UIManager.put("PasswordField.selectionBackground", new ColorUIResource(INFO_SOFT));
        UIManager.put("ToolTip.background", new ColorUIResource(NAVY_900));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("ScrollPane.background", new ColorUIResource(SURFACE));
        UIManager.put("Viewport.background", new ColorUIResource(SURFACE));
    }
}
