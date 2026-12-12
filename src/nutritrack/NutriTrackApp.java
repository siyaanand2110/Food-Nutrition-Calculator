
package nutritrack;

import java.io.IOException;
import java.awt.Desktop;
import java.net.URI;

public class NutriTrackApp {

    public static void main(String[] args) {

        try {
            // Start the web server
            NutriTrackServer.startServer();

            System.out.println("======================================");
            System.out.println("   NUTRITRACK WEBSITE IS RUNNING!");
            System.out.println("======================================");
            System.out.println("Open: http://localhost:8081/");

            // Open website in the default browser
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(
                    new URI("http://localhost:8081/")
                );
            }

        } catch (IOException e) {
            System.err.println(
                "Could not start NutriTrack web server: " + e.getMessage()
            );
        } catch (Exception e) {
            System.err.println(
                "Could not open website: " + e.getMessage()
            );
        }
    }
}