package nutritrack;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import nutritrack.usermanagement.ui.LoginFrame;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.UIConstants;

public class NutriTrackApp {

    public static void main(String[] args) {
        if (!Boolean.getBoolean("nutritrack.skipWebStartup")) {
            startWebApplication();
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception e) {
                System.err.println("Could not set system look and feel: "
                        + e.getMessage());
            }

            Theme.install();

            UIManager.put("defaultFont", UIConstants.FONT_BODY);
            UIManager.put("Label.font", UIConstants.FONT_BODY);
            UIManager.put("Button.font", UIConstants.FONT_BOLD);
            UIManager.put("TextField.font", UIConstants.FONT_BODY);
            UIManager.put("ComboBox.font", UIConstants.FONT_BODY);
            UIManager.put("CheckBox.font", UIConstants.FONT_BODY);
            UIManager.put("Table.font", UIConstants.FONT_BODY);
            UIManager.put("TableHeader.font", UIConstants.FONT_BOLD);
            UIManager.put("TabbedPane.font", UIConstants.FONT_BODY);

            new LoginFrame().setVisible(true);
        });
    }

    /** Run Java in VS Code starts both interfaces; run-all.bat manages the server itself. */
    private static void startWebApplication() {
        int port = Integer.getInteger("nutritrack.web.port", 8081);
        URI page = URI.create("http://localhost:" + port + "/");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        try {
            Path projectRoot = findProjectRoot();
            if (!isWebReady(client, page)) {
                String javaName = System.getProperty("os.name", "").startsWith("Windows")
                        ? "java.exe" : "java";
                Path javaExecutable = Path.of(System.getProperty("java.home"), "bin", javaName);
                ProcessBuilder server = new ProcessBuilder(
                        javaExecutable.toString(),
                        "-Dnutritrack.web.port=" + port,
                        "-cp", System.getProperty("java.class.path"),
                        "nutritrack.NutriTrackServer");
                server.directory(projectRoot.toFile()).inheritIO().start();

                boolean ready = false;
                for (int attempt = 0; attempt < 40; attempt++) {
                    if (isWebReady(client, page)) {
                        ready = true;
                        break;
                    }
                    Thread.sleep(500);
                }
                if (!ready) {
                    System.err.println("NutriTrack web server did not become ready. "
                            + "Check that port " + port + " is available.");
                    return;
                }
            }

            System.out.println("NutriTrack web URL: " + page);
            System.out.flush();
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(page);
            } else {
                System.out.println("Open this URL in your browser: " + page);
            }
        } catch (IOException e) {
            System.err.println("Could not start NutriTrack web application: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Interrupted while waiting for the NutriTrack web server.");
        }
    }

    private static boolean isWebReady(HttpClient client, URI page) {
        try {
            HttpRequest request = HttpRequest.newBuilder(page)
                    .timeout(Duration.ofSeconds(2)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 400
                    && response.body().contains("NutriTrack");
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return false;
        }
    }

    private static Path findProjectRoot() throws IOException {
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("web/index.html"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IOException("Could not find the project web/index.html from "
                + System.getProperty("user.dir"));
    }
}
