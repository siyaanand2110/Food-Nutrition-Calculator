package nutritrack;

import java.io.IOException;
import java.awt.Desktop;
import java.net.URI;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import nutritrack.ui.MainFrame;
import nutritrack.utils.UIConstants;

public class NutriTrackApp {

    public static void main(String[] args) {
        try {
            NutriTrackServer.startServer();
        } catch (IOException e) {
            System.err.println("Could not start the NutriTrack web server: " + e.getMessage());
        }

        openBrowserApp();

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception e) {
                System.err.println("Could not set system look and feel: "
                        + e.getMessage());
            }

            UIManager.put("defaultFont", UIConstants.FONT_BODY);
            UIManager.put("Label.font", UIConstants.FONT_BODY);
            UIManager.put("Button.font", UIConstants.FONT_BOLD);
            UIManager.put("TextField.font", UIConstants.FONT_BODY);
            UIManager.put("ComboBox.font", UIConstants.FONT_BODY);
            UIManager.put("CheckBox.font", UIConstants.FONT_BODY);
            UIManager.put("Table.font", UIConstants.FONT_BODY);
            UIManager.put("TableHeader.font", UIConstants.FONT_BOLD);
            UIManager.put("TabbedPane.font", UIConstants.FONT_BODY);

            new MainFrame().setVisible(true);
        });
    }

    private static void openBrowserApp() {
        String url = "http://localhost:8081/";
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            } else {
                System.out.println("Open the NutriTrack web app at " + url);
            }
        } catch (Exception e) {
            System.out.println("Open the NutriTrack web app at " + url);
            System.err.println("Could not open the browser automatically: " + e.getMessage());
        }
    }
}
