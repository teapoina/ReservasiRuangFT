package reservasi.client.ui.kit;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Input teks dengan placeholder abu-abu ketika kosong. */
public class HintField extends JTextField {

    private final String hint;

    public HintField(String hint) {
        this.hint = hint;
        Fields.styleField(this);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        paintHint(this, g, hint);
    }

    static void paintHint(JTextField f, Graphics g, String hint) {
        if (hint == null || f.getDocument().getLength() > 0) {
            return;
        }
        Graphics2D g2 = Theme.aa(g);
        Insets in = f.getInsets();
        g2.setFont(Theme.font(Font.PLAIN, 14));
        g2.setColor(Theme.TEXT_SOFT);
        int y = (f.getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
        g2.drawString(hint, in.left, y);
        g2.dispose();
    }

    /** Versi password. */
    public static class Password extends JPasswordField {
        private final String hint;

        public Password(String hint) {
            this.hint = hint;
            Fields.styleField(this);
            setEchoChar('•');
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(this, g, hint);
        }
    }
}
