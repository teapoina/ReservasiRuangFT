package reservasi.client.ui.kit;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.JPanel;
import javax.swing.JTextField;

/** Input angka dengan tombol - dan +. */
public class NumberStepper extends JPanel {

    private final JTextField field = new JTextField();
    private int value;
    private final int min;
    private int max;

    public NumberStepper(int initial, int min, int max) {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        this.min = min;
        this.max = max;
        this.value = initial;

        ModernButton minus = new ModernButton("-", ModernButton.Style.OUTLINE);
        ModernButton plus = new ModernButton("+", ModernButton.Style.OUTLINE);
        minus.setFont(Theme.font(Font.BOLD, 16));
        plus.setFont(Theme.font(Font.BOLD, 16));
        minus.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        plus.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        minus.setPreferredSize(new Dimension(44, 42));
        plus.setPreferredSize(new Dimension(44, 42));
        minus.addActionListener(e -> setValue(value - 1));
        plus.addActionListener(e -> setValue(value + 1));

        Fields.styleField(field);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                commit();
            }
        });
        field.addActionListener(e -> commit());

        add(minus, BorderLayout.WEST);
        add(field, BorderLayout.CENTER);
        add(plus, BorderLayout.EAST);
        setValue(initial);
    }

    private void commit() {
        try {
            setValue(Integer.parseInt(field.getText().trim()));
        } catch (NumberFormatException ex) {
            setValue(value);
        }
    }

    public void setValue(int v) {
        value = Math.max(min, Math.min(max, v));
        field.setText(String.valueOf(value));
    }

    public int getValue() {
        commit();
        return value;
    }

    public void setMax(int max) {
        this.max = max;
        setValue(value);
    }
}
