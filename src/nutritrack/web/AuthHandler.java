package nutritrack.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.service.AuthService;
import nutritrack.utils.SimpleJsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Same-origin login, registration, session inspection, and logout API. */
public final class AuthHandler implements HttpHandler {
    private final AuthService auth = new AuthService();

    @Override public void handle(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        try {
            if ("GET".equals(method) && path.endsWith("/session")) {
                User user = WebSessions.get(exchange);
                if (user == null) respond(exchange, 401, "{\"authenticated\":false}");
                else respond(exchange, 200, userJson(user));
                return;
            }
            if ("POST".equals(method) && path.endsWith("/logout")) {
                WebSessions.clear(exchange);
                respond(exchange, 200, "{\"success\":true}");
                return;
            }
            if (!"POST".equals(method)) {
                respond(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            Map<?, ?> input = object(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            if (path.endsWith("/register")) {
                String password = string(input, "password");
                String confirmation = string(input, "confirmPassword");
                if (!password.equals(confirmation)) throw new IllegalArgumentException("Passwords do not match.");
                auth.register(string(input, "fullName"), string(input, "email"), password.toCharArray());
                respond(exchange, 201, "{\"success\":true}");
                return;
            }
            if (path.endsWith("/login")) {
                User user = auth.login(string(input, "email"), string(input, "password").toCharArray());
                boolean remember = Boolean.TRUE.equals(input.get("remember"));
                String token = WebSessions.create(user, remember);
                WebSessions.setCookie(exchange, token, remember);
                respond(exchange, 200, userJson(user));
                return;
            }
            respond(exchange, 404, "{\"error\":\"Unknown authentication action\"}");
        } catch (IllegalArgumentException e) {
            int code = path.endsWith("/login") ? 401 : 400;
            respond(exchange, code, "{\"error\":" + quote(e.getMessage()) + "}");
        } catch (Exception e) {
            System.err.println("[Auth API] " + e.getMessage());
            respond(exchange, 503, "{\"error\":\"Authentication service is unavailable. Check the database connection.\"}");
        }
    }

    private static Map<?, ?> object(String json) {
        Object parsed = SimpleJsonParser.parse(json);
        if (!(parsed instanceof Map)) throw new IllegalArgumentException("Request body must be a JSON object.");
        return (Map<?, ?>) parsed;
    }
    private static String string(Map<?, ?> values, String key) {
        Object value = values.get(key);
        return value instanceof String ? (String) value : "";
    }
    private static String userJson(User user) {
        return "{\"authenticated\":true,\"user\":{\"id\":" + user.getUserId()
                + ",\"fullName\":" + quote(user.getFullName()) + ",\"email\":" + quote(user.getEmail())
                + ",\"role\":" + quote(user.getRole()) + "}}";
    }
    private static String quote(String value) {
        if (value == null) return "\"\"";
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default: if (c < 0x20) out.append(String.format("\\u%04x", (int)c)); else out.append(c);
            }
        }
        return out.append('"').toString();
    }
    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var stream = exchange.getResponseBody()) { stream.write(bytes); }
    }
}
