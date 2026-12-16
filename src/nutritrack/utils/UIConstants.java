package nutritrack.utils;

import java.awt.Color;
import java.awt.Font;
import nutritrack.usermanagement.ui.Theme;

/**
 * Common color palette, typography, and styling constants for Java Swing UI components.
 */
public class UIConstants {

    private UIConstants() { }

    // Color Palette
    public static final Color PRIMARY_COLOR = Theme.BUTTON_PURPLE;
    public static final Color PRIMARY_DARK = Theme.DARK;
    public static final Color ACCENT_COLOR = Theme.SUCCESS;
    public static final Color DANGER_COLOR = Theme.DANGER;
    public static final Color BACKGROUND_COLOR = Theme.BG;
    public static final Color PANEL_BACKGROUND = Color.WHITE;
    public static final Color TEXT_PRIMARY = Theme.TEXT;
    public static final Color TEXT_MUTED = Theme.MUTED;
    public static final Color BORDER_COLOR = Theme.BORDER;

    // Typography
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 27);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 15);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_METRIC_VALUE = new Font("Segoe UI", Font.BOLD, 27);
    public static final Font FONT_METRIC_LABEL = new Font("Segoe UI", Font.PLAIN, 16);
}
