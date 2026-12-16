package nutritrack.usermanagement.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.border.EmptyBorder;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;

/** Shared high-contrast styling for every NutriTrack Swing screen. */
public final class Theme {
    public static final Color SIDEBAR = new Color(0x56, 0x31, 0x8D);
    public static final Color SIDEBAR_HOVER = new Color(0x6D, 0x48, 0xA5);
    public static final Color PURPLE = new Color(0x76, 0x50, 0xB5);
    public static final Color BUTTON_PURPLE = new Color(0x76, 0x50, 0xB5);
    public static final Color PURPLE_HOVER = new Color(0x6D, 0x48, 0xA5);
    public static final Color PURPLE_SELECTED = new Color(0x76, 0x50, 0xB5);
    public static final Color SECONDARY_PURPLE = new Color(0x76, 0x50, 0xB5);
    public static final Color SUCCESS = new Color(0x27, 0x9B, 0x72);
    public static final Color WARNING = new Color(0xE6, 0xA2, 0x3C);
    public static final Color DARK = new Color(0x30, 0x24, 0x42);
    public static final Color TEXT = new Color(0x62, 0x5A, 0x70);
    public static final Color BG = new Color(0xF7, 0xF2, 0xFC);
    public static final Color SECONDARY_BACKGROUND = new Color(0xED, 0xE3, 0xFA);
    public static final Color SECONDARY_CARD = SECONDARY_BACKGROUND;
    public static final Color PALE = SECONDARY_BACKGROUND;
    public static final Color CARD = Color.WHITE;
    public static final Color MUTED = new Color(0x77, 0x70, 0x80);
    public static final Color PLACEHOLDER = new Color(0x99, 0x90, 0xA5);
    public static final Color BORDER = new Color(0xE3, 0xD9, 0xEF);
    public static final Color DANGER = new Color(0xD9, 0x53, 0x62);
    public static final Color TABLE_SELECTION = SECONDARY_BACKGROUND;
    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 26);
    public static final Font BODY = new Font("Segoe UI", Font.PLAIN, 15);
    public static final Font BUTTON = new Font("Segoe UI", Font.BOLD, 15);

    private Theme() { }

    /** Apply defaults after setting the Look & Feel and before creating screens. */
    public static void install() {
        UIManager.put("defaultFont", BODY);
        UIManager.put("Panel.background", BG);
        UIManager.put("Label.font", BODY);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Button.font", BUTTON);
        UIManager.put("Button.background", PURPLE);
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Button.disabledText", DARK);
        UIManager.put("Button.disabledForeground", DARK);
        UIManager.put("Button.disabledBackground", SECONDARY_BACKGROUND);
        UIManager.put("TextField.font", BODY);
        UIManager.put("TextField.foreground", DARK);
        UIManager.put("TextField.background", Color.WHITE);
        UIManager.put("TextField.caretForeground", DARK);
        UIManager.put("TextField.inactiveForeground", PLACEHOLDER);
        UIManager.put("TextField.selectionBackground", TABLE_SELECTION);
        UIManager.put("TextField.selectionForeground", DARK);
        UIManager.put("PasswordField.font", BODY);
        UIManager.put("PasswordField.foreground", DARK);
        UIManager.put("PasswordField.background", Color.WHITE);
        UIManager.put("PasswordField.caretForeground", DARK);
        UIManager.put("PasswordField.selectionBackground", TABLE_SELECTION);
        UIManager.put("PasswordField.selectionForeground", DARK);
        UIManager.put("TextArea.font", BODY);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("TextArea.background", Color.WHITE);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("ComboBox.foreground", DARK);
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("ComboBox.selectionBackground", TABLE_SELECTION);
        UIManager.put("ComboBox.selectionForeground", DARK);
        UIManager.put("CheckBox.font", BODY);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("RadioButton.font", BODY);
        UIManager.put("RadioButton.foreground", TEXT);
        UIManager.put("Table.font", BODY);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.background", Color.WHITE);
        UIManager.put("Table.selectionBackground", TABLE_SELECTION);
        UIManager.put("Table.selectionForeground", DARK);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.font", BUTTON);
        UIManager.put("TableHeader.foreground", DARK);
        UIManager.put("TableHeader.background", PALE);
        UIManager.put("List.font", BODY);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.background", Color.WHITE);
        UIManager.put("TabbedPane.font", BODY);
        UIManager.put("TabbedPane.background", BG);
        UIManager.put("TabbedPane.foreground", DARK);
        UIManager.put("TabbedPane.contentAreaColor", BG);
        UIManager.put("TabbedPane.selected", Color.WHITE);
        UIManager.put("TitledBorder.titleColor", DARK);
        UIManager.put("Spinner.font", BODY);
        UIManager.put("Spinner.foreground", DARK);
        UIManager.put("Spinner.background", Color.WHITE);
        UIManager.put("OptionPane.foreground", TEXT);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("ProgressBar.foreground", PURPLE);
        UIManager.put("ProgressBar.background", PALE);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.buttonFont", BUTTON);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.thumb", BORDER);
        UIManager.put("ScrollBar.track", BG);
        UIManager.put("ToolTip.background", DARK);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", BODY);
    }

    /** Recursively styles already-created components, including nested tables and fields. */
    public static void styleTree(Component root) {
        if (root == null) return;
        Color surface = nearestSurface(root);
        if (root instanceof JButton button) {
            styleButton(button);
        } else if (root instanceof javax.swing.AbstractButton button) {
            button.setFont(fontFor(button.getFont(), false));
            button.setForeground(isDark(surface) ? Color.WHITE : TEXT);
            button.setOpaque(false);
            button.setFocusPainted(false);
        } else if (root instanceof JLabel label) {
            label.setFont(fontFor(label.getFont(), false));
            if (isDark(surface)) label.setForeground(Color.WHITE);
            else if (label.getForeground() == null) label.setForeground(TEXT);
        } else if (root instanceof JTextComponent text) {
            styleText(text);
        } else if (root instanceof JTable table) {
            styleTable(table);
        } else if (root instanceof JComboBox<?> combo) {
            styleCombo(combo);
        } else if (root instanceof JList<?> list) {
            list.setFont(fontFor(list.getFont(), false));
            list.setForeground(TEXT);
            list.setBackground(Color.WHITE);
            list.setSelectionBackground(TABLE_SELECTION);
            list.setSelectionForeground(DARK);
        } else if (root instanceof JProgressBar bar) {
            bar.setFont(fontFor(bar.getFont(), false));
            bar.setForeground(PURPLE);
            bar.setBackground(PALE);
            bar.setStringPainted(true);
        } else if (root instanceof JScrollPane scroll) {
            Color viewport = BG;
            Component view = scroll.getViewport().getView();
            if (view instanceof JTable || view instanceof JList<?> || view instanceof JTextComponent) {
                viewport = CARD;
            } else if (view instanceof JComponent component && component.isOpaque() && component.getBackground() != null) {
                viewport = component.getBackground();
            }
            scroll.setBackground(viewport);
            scroll.getViewport().setBackground(viewport);
        } else if (root instanceof JPanel panel && panel.isOpaque()) {
            if (panel.getBackground() == null) panel.setBackground(BG);
        }

        if (root instanceof Container container) {
            for (Component child : container.getComponents()) styleTree(child);
        }
    }

    public static JButton button(String text) {
        JButton button = new JButton(text);
        styleButton(button);
        button.setBorder(new EmptyBorder(11, 17, 11, 17));
        return button;
    }

    public static JButton navButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("nutritrack.variant", "navigation");
        button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        button.setBorder(new EmptyBorder(12, 14, 12, 8));
        styleButton(button);
        installHover(button);
        return button;
    }

    /** A secondary form action using the same high-contrast primary palette. */
    public static JButton whiteButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("nutritrack.variant", "white");
        styleButton(button);
        return button;
    }

    public static JButton successButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("nutritrack.variant", "success");
        styleButton(button);
        return button;
    }

    public static JButton warningButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("nutritrack.variant", "warning");
        styleButton(button);
        return button;
    }

    /** An account form action using the same high-contrast primary palette. */
    public static JButton linkButton(String text) {
        return button(text);
    }

    public static void styleField(JComponent field) {
        field.setFont(BODY);
        field.setForeground(DARK);
        field.setBackground(Color.WHITE);
        if (field instanceof JTextComponent text) {
            text.setCaretColor(DARK);
            text.setSelectionColor(TABLE_SELECTION);
            text.setSelectedTextColor(DARK);
        }
        installFocusBorder(field, new EmptyBorder(8, 10, 8, 10));
    }

    public static JPanel card() {
        JPanel panel = new RoundedPanel(18, CARD);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));
        return panel;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE);
        label.setForeground(DARK);
        return label;
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 19));
        label.setForeground(DARK);
        return label;
    }

    private static void styleButton(JButton button) {
        boolean hasText = button.getText() != null && !button.getText().isBlank();
        if (!hasText) {
            // Combo boxes and other Swing controls own textless arrow buttons.
            // Preserve their icon, UI delegate, and fill behavior during tree styling.
            return;
        }
        // The Windows system delegate can paint a native white button face even
        // when JButton.background is purple. Use Swing painting so the selected
        // foreground/background pair is honored consistently on every platform.
        button.setUI(new RoundedButtonUI());
        boolean navigation = "navigation".equals(button.getClientProperty("nutritrack.variant"));
        boolean selected = Boolean.TRUE.equals(button.getClientProperty("nutritrack.selected"));
        boolean white = "white".equals(button.getClientProperty("nutritrack.variant"));
        boolean success = "success".equals(button.getClientProperty("nutritrack.variant"));
        boolean warning = "warning".equals(button.getClientProperty("nutritrack.variant"));
        boolean danger = button.getText() != null && button.getText().toLowerCase().contains("delete");
        String text = button.getText() == null ? "" : button.getText().trim();
        button.setFont("LOGIN".equalsIgnoreCase(text)
                ? new Font("Segoe UI", Font.BOLD, 16)
                : navigation ? new Font("Segoe UI", Font.BOLD, 14) : BUTTON);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (!button.isEnabled()) {
            button.setForeground(DARK);
            button.setBackground(SECONDARY_BACKGROUND);
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER), new EmptyBorder(9, 13, 9, 13)));
            return;
        }
        button.setForeground(Color.WHITE);
        button.setBackground(navigation && selected ? PURPLE_SELECTED
                : white ? SECONDARY_BACKGROUND : navigation ? SIDEBAR : success ? SUCCESS : warning ? WARNING : danger ? DANGER : BUTTON_PURPLE);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(true);
        if (white) {
            button.setForeground(SIDEBAR);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER), new EmptyBorder(9, 13, 9, 13)));
        }
        if (success || warning || danger) button.setForeground(Color.WHITE);
        if (button.getBorder() == null || button.getBorder() instanceof javax.swing.plaf.UIResource)
            button.setBorder(new EmptyBorder(10, 14, 10, 14));
        installHover(button);
    }

    private static void installHover(JButton button) {
        if (Boolean.TRUE.equals(button.getClientProperty("nutritrack.hoverInstalled"))) return;
        button.putClientProperty("nutritrack.hoverInstalled", Boolean.TRUE);
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) {
                if (button.isEnabled()) {
                    button.setBackground(hoverColor(button));
                    button.setForeground(hoverForeground(button));
                }
            }
            @Override public void mouseExited(MouseEvent event) {
                if (button.isEnabled()) {
                    button.setBackground(baseButtonColor(button));
                    button.setForeground(baseButtonForeground(button));
                }
            }
        });
    }

    private static Color hoverForeground(JButton button) {
        if ("white".equals(button.getClientProperty("nutritrack.variant"))) return SIDEBAR;
        return Color.WHITE;
    }

    private static Color baseButtonForeground(JButton button) {
        if ("navigation".equals(button.getClientProperty("nutritrack.variant"))) return Color.WHITE;
        if ("white".equals(button.getClientProperty("nutritrack.variant"))) return SIDEBAR;
        return Color.WHITE;
    }

    private static Color hoverColor(JButton button) {
        if ("navigation".equals(button.getClientProperty("nutritrack.variant"))) return SIDEBAR_HOVER;
        if ("white".equals(button.getClientProperty("nutritrack.variant"))) return SIDEBAR_HOVER;
        if ("success".equals(button.getClientProperty("nutritrack.variant"))) return SUCCESS;
        if ("warning".equals(button.getClientProperty("nutritrack.variant"))) return WARNING;
        if (button.getText() != null && button.getText().toLowerCase().contains("delete")) return DANGER;
        return SIDEBAR_HOVER;
    }

    private static Color baseButtonColor(JButton button) {
        if ("navigation".equals(button.getClientProperty("nutritrack.variant")))
            return Boolean.TRUE.equals(button.getClientProperty("nutritrack.selected")) ? PURPLE_SELECTED : SIDEBAR;
        if ("white".equals(button.getClientProperty("nutritrack.variant"))) return SECONDARY_BACKGROUND;
        if ("success".equals(button.getClientProperty("nutritrack.variant"))) return SUCCESS;
        if ("warning".equals(button.getClientProperty("nutritrack.variant"))) return WARNING;
        if (button.getText() != null && button.getText().toLowerCase().contains("delete")) return DANGER;
        return PURPLE;
    }

    private static void styleText(JTextComponent text) {
        text.setFont(fontFor(text.getFont(), false));
        text.setForeground(DARK);
        text.setCaretColor(DARK);
        text.setSelectionColor(TABLE_SELECTION);
        text.setSelectedTextColor(DARK);
        text.setBackground(text.isEditable() ? Color.WHITE : SECONDARY_BACKGROUND);
        if (text instanceof javax.swing.JTextField || text instanceof javax.swing.JPasswordField)
            installFocusBorder(text, new EmptyBorder(7, 9, 7, 9));
        if (text instanceof javax.swing.JTextField field) field.setDisabledTextColor(TEXT);
    }

    private static void installFocusBorder(JComponent field, Border padding) {
        if (Boolean.TRUE.equals(field.getClientProperty("nutritrack.focusBorderInstalled"))) return;
        Border normal = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), padding);
        Border focused = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BUTTON_PURPLE), padding);
        field.setBorder(normal);
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) { field.setBorder(focused); }
            @Override public void focusLost(FocusEvent event) { field.setBorder(normal); }
        });
        field.putClientProperty("nutritrack.focusBorderInstalled", Boolean.TRUE);
    }

    private static void styleTable(JTable table) {
        table.setFont(fontFor(table.getFont(), false));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(TABLE_SELECTION);
        table.setSelectionForeground(DARK);
        table.setGridColor(BORDER);
        table.setFillsViewportHeight(true);
        table.setRowHeight(Math.max(table.getRowHeight(), 30));
        javax.swing.table.DefaultTableCellRenderer striped = new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focus, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focus, row, column);
                setBackground(selected ? source.getSelectionBackground() : (row % 2 == 0 ? Color.WHITE : BG));
                setForeground(selected ? source.getSelectionForeground() : TEXT);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, striped);
        table.setDefaultRenderer(Number.class, striped);
        table.setDefaultRenderer(Double.class, striped);
        table.setDefaultRenderer(Integer.class, striped);
        if (table.getTableHeader() != null) {
            table.getTableHeader().setFont(fontFor(table.getTableHeader().getFont(), true));
            table.getTableHeader().setForeground(DARK);
            table.getTableHeader().setBackground(PALE);
            table.getTableHeader().setOpaque(true);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void styleCombo(JComboBox<?> combo) {
        combo.setFont(fontFor(combo.getFont(), false));
        combo.setForeground(DARK);
        combo.setBackground(Color.WHITE);
        installFocusBorder(combo, new EmptyBorder(5, 8, 5, 8));
        if (!Boolean.TRUE.equals(combo.getClientProperty("nutritrack.rendererStyled"))) {
            ListCellRenderer original = combo.getRenderer();
            combo.setRenderer(new ListCellRenderer() {
                @Override public Component getListCellRendererComponent(JList list, Object value, int index,
                        boolean selected, boolean focus) {
                    Component rendered = original.getListCellRendererComponent(list, value, index, selected, focus);
                    rendered.setFont(fontFor(rendered.getFont(), false));
                    if (rendered instanceof JComponent component) {
                        component.setForeground(DARK);
                        component.setBackground(selected ? TABLE_SELECTION : Color.WHITE);
                        component.setOpaque(true);
                    }
                    return rendered;
                }
            });
            combo.putClientProperty("nutritrack.rendererStyled", Boolean.TRUE);
        }
    }

    private static Font fontFor(Font current, boolean bold) {
        int style = bold ? Font.BOLD : current == null ? Font.PLAIN : current.getStyle();
        float size = current == null ? BODY.getSize2D() : Math.max(14f, current.getSize2D());
        return new Font("Segoe UI", style, Math.round(size));
    }

    private static Color nearestSurface(Component component) {
        Container parent = component.getParent();
        while (parent != null) {
            if (parent.isOpaque() && parent.getBackground() != null) return parent.getBackground();
            parent = parent.getParent();
        }
        return BG;
    }

    private static boolean isDark(Color color) {
        double luminance = (0.2126 * color.getRed() + 0.7152 * color.getGreen() + 0.0722 * color.getBlue()) / 255.0;
        return luminance < 0.43;
    }

    private static final class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fill;
        RoundedPanel(int radius, Color fill) { this.radius = radius; this.fill = fill; setOpaque(false); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x76, 0x50, 0xB5, 13));
            g.fillRoundRect(1, 3, getWidth() - 3, getHeight() - 4, radius, radius);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 2, radius, radius);
            g.setColor(BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 3, radius, radius);
            g.setColor(new Color(0x76, 0x50, 0xB5, 115));
            g.fillRoundRect(1, 15, 4, Math.max(0, getHeight() - 32), 4, 4);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedButtonUI extends BasicButtonUI {
        @Override public void update(Graphics graphics, JComponent component) { paint(graphics, component); }
        @Override public void paint(Graphics graphics, JComponent component) {
            JButton button = (JButton) component;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = button.isEnabled() ? button.getBackground() : PALE;
            if (button.isEnabled() && button.getModel().isPressed()) fill = hoverColor(button);
            g.setColor(fill);
            g.fillRoundRect(0, 0, button.getWidth(), button.getHeight(), 12, 12);
            g.dispose();
            super.paint(graphics, component);
        }
    }
}
