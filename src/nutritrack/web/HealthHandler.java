package nutritrack.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nutritrack.database.WeightHistoryDAO;
import nutritrack.model.WeightHistory;
import nutritrack.service.BMIService;
import nutritrack.usermanagement.model.User;
import nutritrack.utils.SimpleJsonParser;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Authenticated health endpoints backed by the shared BMI service and MySQL DAO. */
public final class HealthHandler implements HttpHandler {
    private final BMIService bmiService = new BMIService();
    private final WeightHistoryDAO weightDAO = new WeightHistoryDAO();

    @Override public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        try {
            if ("/api/health/bmi".equals(path) && "GET".equals(exchange.getRequestMethod())) {
                calculateBmi(exchange);
            } else if ("/api/health/weight-history".equals(path)) {
                weightHistory(exchange);
            } else if ("/api/health/bmi-history".equals(path) && "GET".equals(exchange.getRequestMethod())) {
                bmiHistory(exchange);
            } else if (path.startsWith("/api/health/weight-history/")
                    && "DELETE".equals(exchange.getRequestMethod())) {
                deleteWeight(exchange, path.substring("/api/health/weight-history/".length()));
            } else if (path.startsWith("/api/health/weight-history/")
                    && "PUT".equals(exchange.getRequestMethod())) {
                updateWeight(exchange, path.substring("/api/health/weight-history/".length()));
            } else {
                respond(exchange, 405, "{\"error\":\"Unsupported health request.\"}");
            }
        } catch (IllegalArgumentException e) {
            respond(exchange, 400, "{\"error\":" + quote(e.getMessage()) + "}");
        } catch (Exception e) {
            System.err.println("[Health API] Request failed: " + e.getMessage());
            respond(exchange, 503, "{\"error\":\"Health data is unavailable. Check the database connection.\"}");
        }
    }

    private void calculateBmi(HttpExchange exchange) throws IOException {
        Map<String, String> query = parameters(exchange.getRequestURI().getRawQuery());
        double height = decimal(query, "height");
        double weight = decimal(query, "weight");
        int age = integer(query, "age");
        double bmi = bmiService.calculate(weight, height);
        String range = "";
        double[] bounds = bmiService.adultReferenceRange(height, age);
        if (bounds != null) {
            range = String.format(java.util.Locale.ROOT,
                    " Approximate adult BMI 18.5–24.9 reference range: %.1f–%.1f kg (informational only).",
                    bounds[0], bounds[1]);
        }
        String body = String.format(java.util.Locale.ROOT,
                "{\"bmi\":%.1f,\"explanation\":%s,\"range\":%s}", bmi,
                quote(bmiService.explanation(bmi, age)), quote(range));
        respond(exchange, 200, body);
    }

    private void weightHistory(HttpExchange exchange) throws IOException {
        int userId = signedInUserId(exchange);
        if ("GET".equals(exchange.getRequestMethod())) {
            List<WeightHistory> entries = weightDAO.findByUser(userId);
            StringBuilder json = new StringBuilder("{\"items\":[");
            for (int i = 0; i < entries.size(); i++) {
                WeightHistory entry = entries.get(i);
                if (i > 0) json.append(',');
                json.append("{\"id\":").append(entry.getWeightId())
                        .append(",\"weight\":").append(entry.getWeightKg())
                        .append(",\"heightCm\":").append(entry.getHeightCm() == null ? "null" : entry.getHeightCm())
                        .append(",\"bmi\":").append(entry.getBmi() == null ? "null" : entry.getBmi())
                        .append(",\"date\":").append(quote(entry.getRecordedDate().toString())).append('}');
            }
            respond(exchange, 200, json.append("]}").toString());
            return;
        }
        if ("POST".equals(exchange.getRequestMethod())) {
            Map<?, ?> body = requestBody(exchange);
            double weight = jsonDecimal(body, "weight");
            double height = jsonDecimal(body, "heightCm");
            LocalDate date = jsonDate(body);
            if (!weightDAO.insert(userId, weight, height, date)) throw new IllegalStateException("Measurement was not saved.");
            respond(exchange, 201, "{\"saved\":true,\"bmi\":" + String.format(java.util.Locale.ROOT,"%.2f",weight/Math.pow(height/100.0,2)) + "}");
            return;
        }
        respond(exchange, 405, "{\"error\":\"Method not allowed.\"}");
    }

    private void bmiHistory(HttpExchange exchange) throws IOException {
        int userId = signedInUserId(exchange);
        String period = parameters(exchange.getRequestURI().getRawQuery()).getOrDefault("period", "all");
        LocalDate from = switch (period) {
            case "all" -> null;
            case "weekly" -> LocalDate.now().minusWeeks(1);
            case "monthly" -> LocalDate.now().minusMonths(1);
            case "yearly" -> LocalDate.now().minusYears(1);
            default -> throw new IllegalArgumentException("Choose a weekly, monthly, yearly, or all-time BMI range.");
        };
        List<WeightHistory> entries = weightDAO.findByUser(userId);
        StringBuilder json = new StringBuilder("{\"items\":[");
        boolean first = true;
        for (WeightHistory entry : entries) {
            if (entry.getBmi() == null || entry.getHeightCm() == null || (from != null && entry.getRecordedDate().isBefore(from))) continue;
            if (!first) json.append(',');
            first = false;
            json.append("{\"id\":").append(entry.getWeightId())
                    .append(",\"weight\":").append(entry.getWeightKg())
                    .append(",\"heightCm\":").append(entry.getHeightCm())
                    .append(",\"bmi\":").append(entry.getBmi())
                    .append(",\"date\":").append(quote(entry.getRecordedDate().toString())).append('}');
        }
        respond(exchange, 200, json.append("],\"period\":").append(quote(period)).append('}').toString());
    }

    private void updateWeight(HttpExchange exchange, String idText) throws IOException {
        int userId = signedInUserId(exchange);
        int id;
        try { id = Integer.parseInt(idText); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Select a valid measurement."); }
        Map<?, ?> body = requestBody(exchange);
        double weight = jsonDecimal(body, "weight");
        double height = jsonDecimal(body, "heightCm");
        LocalDate date = jsonDate(body);
        if (!weightDAO.update(userId, id, weight, height, date)) {
            respond(exchange, 404, "{\"error\":\"Measurement not found.\"}");
            return;
        }
        respond(exchange, 200, "{\"updated\":true,\"bmi\":" + String.format(java.util.Locale.ROOT,"%.2f",weight/Math.pow(height/100.0,2)) + "}");
    }

    private static Map<?, ?> requestBody(HttpExchange exchange) throws IOException {
        byte[] raw = exchange.getRequestBody().readNBytes(8193);
        if (raw.length > 8192) throw new IllegalArgumentException("Request body is too large.");
        Object parsed = SimpleJsonParser.parse(new String(raw, StandardCharsets.UTF_8));
        if (!(parsed instanceof Map<?, ?> body)) throw new IllegalArgumentException("Request body must be a JSON object.");
        return body;
    }

    private static LocalDate jsonDate(Map<?, ?> body) {
        try { return LocalDate.parse(jsonString(body, "date")); }
        catch (RuntimeException e) { throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format."); }
    }

    private void deleteWeight(HttpExchange exchange, String idText) throws IOException {
        int userId = signedInUserId(exchange);
        int id;
        try { id = Integer.parseInt(idText); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Select a valid weight record."); }
        if (!weightDAO.delete(userId, id)) {
            respond(exchange, 404, "{\"error\":\"Weight record not found.\"}");
            return;
        }
        respond(exchange, 200, "{\"deleted\":true}");
    }

    private static int signedInUserId(HttpExchange exchange) {
        User user = WebSessions.get(exchange);
        if (user == null || !user.isActive()) throw new IllegalArgumentException("Sign in to use health tracking.");
        return user.getUserId();
    }

    private static Map<String, String> parameters(String raw) {
        Map<String, String> result = new HashMap<>();
        if (raw == null) return result;
        for (String part : raw.split("&")) {
            String[] pair = part.split("=", 2);
            String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
            String value = pair.length > 1 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
            result.put(key, value);
        }
        return result;
    }

    private static double decimal(Map<String, String> values, String key) {
        try {
            double result = Double.parseDouble(values.getOrDefault(key, ""));
            if (!Double.isFinite(result)) throw new NumberFormatException();
            return result;
        } catch (NumberFormatException e) { throw new IllegalArgumentException("Enter a valid " + key + "."); }
    }

    private static int integer(Map<String, String> values, String key) {
        try { return Integer.parseInt(values.getOrDefault(key, "")); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Enter a valid " + key + "."); }
    }

    private static double jsonDecimal(Map<?, ?> values, String key) {
        Object value = values.get(key);
        if (!(value instanceof Number number) || !Double.isFinite(number.doubleValue()))
            throw new IllegalArgumentException("Enter a valid " + ("heightCm".equals(key) ? "height" : "weight") + ".");
        return number.doubleValue();
    }

    private static String jsonString(Map<?, ?> values, String key) {
        Object value = values.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw new IllegalArgumentException("Enter a valid date.");
        return text;
    }

    private static String quote(String text) {
        if (text == null) return "\"\"";
        StringBuilder result = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> { if (c < 0x20) result.append(String.format("\\u%04x", (int)c)); else result.append(c); }
            }
        }
        return result.append('"').toString();
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) { out.write(bytes); }
    }
}
