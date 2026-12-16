package nutritrack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import nutritrack.web.FoodHandler;
import nutritrack.web.MealHandler;
import nutritrack.web.HistoryHandler;
import nutritrack.web.NutritionHandler;
import nutritrack.web.AuthHandler;
import nutritrack.web.WebSessions;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.net.InetSocketAddress;
import java.net.BindException;
import java.util.concurrent.Executors;

/**
 * Built-in Lightweight Java Web Server for NutriTrack.
 * Serves static HTML/CSS/JS files and mounts REST API endpoints.
 * Requires ZERO third-party web frameworks or Tomcat installation.
 *
 * Owned and maintained by: Member 4 (Integration) & Team
 */
public class NutriTrackServer {

    private static final int PORT = Integer.getInteger("nutritrack.web.port", 8081);
    private static final String WEB_ROOT = "web";

    /** Starts only the browser application; the Swing UI has its own entry point. */
    public static void main(String[] args) {
        try {
            startServer();
        } catch (IOException e) {
            System.err.println("Could not start the NutriTrack web server: " + e.getMessage());
        }
    }

    /** Starts the web server for the unified desktop-and-browser launcher. */
    public static void startServer() throws IOException {
        // Keep this stable: the UI calls its API on the same origin, and the
        // startup instructions advertise this port to the browser.
        HttpServer server;
        try {
            server = HttpServer.create(new InetSocketAddress(PORT), 0);
        } catch (BindException e) {
            System.out.println("NutriTrackServer is already running or port " + PORT + " is occupied.");
            System.out.println("Use the existing server at http://localhost:" + PORT + "/, or stop it before restarting.");
            return;
        }

        // Mount API Endpoints
        server.createContext("/api/auth/", new AuthHandler());
        server.createContext("/api/foods", requireLoginOrCatalogRead(new FoodHandler()));
        server.createContext("/api/meals", requireLogin(new MealHandler()));
        server.createContext("/api/history", requireLogin(new HistoryHandler()));
        server.createContext("/api/nutrition", requireLogin(new NutritionHandler()));
        server.createContext("/api/planner", requireLogin(new nutritrack.web.PlannerHandler()));
        server.createContext("/api/health/", requireLoginOrBmiRead(new nutritrack.web.HealthHandler()));

        // Mount Static File Handler for HTML, CSS, JavaScript
        server.createContext("/", new StaticFileHandler());

        // Use multi-threaded executor for handling concurrent browser requests
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();
        System.out.println("Server started at: http://localhost:" + server.getAddress().getPort());

        System.out.println("====================================================================");
        System.out.println("  NUTRITRACK WEB APPLICATION IS RUNNING!                            ");
        System.out.println("  Open your browser and visit: http://localhost:" + PORT + "/             ");
        System.out.println("====================================================================");
    }

    private static HttpHandler requireLogin(HttpHandler next) {
        return exchange -> {
            if (WebSessions.get(exchange) == null) {
                byte[] body = "{\"error\":\"Sign in to continue.\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                exchange.sendResponseHeaders(401, body.length);
                try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
                return;
            }
            next.handle(exchange);
        };
    }

    /** Allow browsing the public food catalog; keep every write and personal endpoint authenticated. */
    private static HttpHandler requireLoginOrCatalogRead(HttpHandler next) {
        return exchange -> {
            String path = exchange.getRequestURI().getPath();
            boolean publicRead = "GET".equals(exchange.getRequestMethod())
                    && ("/api/foods".equals(path) || "/api/foods/categories".equals(path)
                    || "/api/foods/barcode".equals(path));
            if (!publicRead && WebSessions.get(exchange) == null) {
                requireLogin(next).handle(exchange);
                return;
            }
            next.handle(exchange);
        };
    }

    /** BMI calculation is stateless; weight history remains private to signed-in accounts. */
    private static HttpHandler requireLoginOrBmiRead(HttpHandler next) {
        return exchange -> {
            boolean publicBmi = "GET".equals(exchange.getRequestMethod())
                    && "/api/health/bmi".equals(exchange.getRequestURI().getPath());
            if (!publicBmi && WebSessions.get(exchange) == null) {
                requireLogin(next).handle(exchange);
                return;
            }
            next.handle(exchange);
        };
    }

    /**
     * Serves static HTML, CSS, and JS files from the 'web/' directory.
     */
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty() || "/index.html".equals(path)) {
                redirect(exchange, WebSessions.get(exchange) == null ? "/login.html" : "/dashboard.html");
                return;
            }

            boolean publicPage = "/login.html".equals(path) || "/register.html".equals(path);
            if (path.endsWith(".html") && !publicPage && WebSessions.get(exchange) == null) {
                String requested = path;
                String query = exchange.getRequestURI().getRawQuery();
                if (query != null && !query.isBlank()) requested += "?" + query;
                redirect(exchange, "/login.html?next="
                        + java.net.URLEncoder.encode(requested, StandardCharsets.UTF_8));
                return;
            }
            Path root = Path.of(WEB_ROOT).toAbsolutePath().normalize();
            Path resolved = root.resolve(path.substring(1)).normalize();
            if (!resolved.startsWith(root)) {
                sendText(exchange, 403, "Forbidden");
                return;
            }
            File file = resolved.toFile();

            if (!file.exists() || file.isDirectory()) {
                String response = "404 (Not Found): The requested resource does not exist.";
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }

            String contentType = getMimeType(file.getName());
            exchange.getResponseHeaders().set("Content-Type", contentType);
            if (file.getName().endsWith(".html")) {
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
            }
            exchange.sendResponseHeaders(200, file.length());

            try (FileInputStream fis = new FileInputStream(file);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }
        }

        private static void redirect(HttpExchange exchange, String destination) throws IOException {
            exchange.getResponseHeaders().set("Location", destination);
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        }

        private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
            byte[] body = text.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
        }

        private String getMimeType(String filename) {
            if (filename.endsWith(".html")) return "text/html; charset=UTF-8";
            if (filename.endsWith(".css")) return "text/css; charset=UTF-8";
            if (filename.endsWith(".js")) return "application/javascript; charset=UTF-8";
            if (filename.endsWith(".json")) return "application/json; charset=UTF-8";
            if (filename.endsWith(".png")) return "image/png";
            if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) return "image/jpeg";
            if (filename.endsWith(".svg")) return "image/svg+xml";
            return "text/plain";
        }
    }
}

