package reservasi.client.ui.kit;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;

/** Tombol datar membulat dengan beberapa gaya. */
public class ModernButton extends JButton {

    public enum Style { PRIMARY, SUCCESS, DANGER, OUTLINE, DANGER_OUTLINE, GHOST, LIGHT }

    private final Style style;
    private int radius = 10;

    public ModernButton(String text, Style style) {
        this(text, null, style);
    }

    public ModernButton(String text, Icon icon, Style style) {
        super(text, icon);
        this.style = style;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setIconTextGap(8);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.font(Font.BOLD, 13));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        setForeground(textColor());
    }

    public ModernButton compact() {
        setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        setFont(Theme.font(Font.BOLD, 12));
        return this;
    }

    public ModernButton large() {
        setBorder(BorderFactory.createEmptyBorder(13, 22, 13, 22));
        setFont(Theme.font(Font.BOLD, 14));
        radius = 12;
        return this;
    }

    private Color textColor() {
        switch (style) {
            case OUTLINE: return Theme.TEXT;
            case DANGER_OUTLINE: return Theme.DANGER;
            case GHOST: return Theme.PRIMARY;
            case LIGHT: return Theme.NAVY_900;
            default: return Color.WHITE;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        ButtonModel m = getModel();
        boolean hover = m.isRollover() && isEnabled();
        boolean press = m.isPressed();
        if (!isEnabled()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        }
        Color bg = null;
        Color line = null;
        switch (style) {
            case PRIMARY:
                bg = press ? Theme.NAVY_700 : hover ? Theme.PRIMARY_HOVER : Theme.PRIMARY;
                break;
            case SUCCESS:
                bg = press ? new Color(0x126B33) : hover ? new Color(0x15803D) : Theme.SUCCESS;
                break;
            case DANGER:
                bg = press ? new Color(0x991B1B) : hover ? new Color(0xB91C1C) : Theme.DANGER;
                break;
            case OUTLINE:
                bg = hover ? Theme.SURFACE_ALT : Theme.SURFACE;
                line = Theme.BORDER_STRONG;
                break;
            case DANGER_OUTLINE:
                bg = hover ? Theme.DANGER_SOFT : Theme.SURFACE;
                line = new Color(0xF5B5B5);
                break;
            case GHOST:
                bg = hover ? Theme.PRIMARY_SOFT : null;
                break;
            case LIGHT:
                bg = hover ? new Color(0xEEF2FA) : Color.WHITE;
                break;
            default:
                break;
        }
        if (bg != null) {
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
        if (line != null) {
            g2.setColor(line);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
