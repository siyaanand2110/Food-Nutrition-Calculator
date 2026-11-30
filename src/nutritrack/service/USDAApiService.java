package nutritrack.service;

import nutritrack.model.FoodSearchResult;
import nutritrack.utils.SimpleJsonParser;

import java.io.IOException;
import java.io.BufferedReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Server-side client for the USDA FoodData Central API. */
public class USDAApiService {
    private static final URI USDA_BASE_URI = URI.create("https://api.nal.usda.gov/fdc/v1");
    private static final int RESULT_LIMIT = 10;
    private final HttpClient httpClient;
    private final URI baseUri;
    private final String apiKey;

    public USDAApiService() {
        this(USDA_BASE_URI, loadConfiguredApiKey(), HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8)).build());
    }

    /** Prefer the environment; fall back to the ignored developer-local config for IDE runs. */
    private static String loadConfiguredApiKey() {
        String environmentKey = System.getenv("USDA_API_KEY");
        if (environmentKey != null && !environmentKey.trim().isEmpty()) return environmentKey.trim();

        Path localConfig = Paths.get("USDA_API_KEY.local");
        if (!Files.isRegularFile(localConfig)) return "";
        try (BufferedReader reader = Files.newBufferedReader(localConfig, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.replace("\uFEFF", "").trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int separator = line.indexOf('=');
                if (separator < 0 || !"USDA_API_KEY".equalsIgnoreCase(line.substring(0, separator).trim())) continue;
                String value = line.substring(separator + 1).trim();
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1).trim();
                }
                return "PASTE_FRESH_KEY_HERE".equals(value) ? "" : value;
            }
        } catch (IOException ignored) {
            // Keep manual catalog entry available when the optional local key file cannot be read.
        }
        return "";
    }

    /** Injectable constructor used by local service verification with a mock HTTP server. */
    public USDAApiService(URI baseUri, String apiKey, HttpClient httpClient) {
        this.baseUri = baseUri;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.httpClient = httpClient;
    }

    public List<FoodSearchResult> searchFoods(String query) throws IOException, InterruptedException {
        String cleanQuery = query == null ? "" : query.trim();
        if (cleanQuery.isEmpty()) throw new IllegalArgumentException("Enter a food name to search.");
        String body = "{\"query\":\"" + escapeJson(cleanQuery) + "\",\"pageSize\":" + RESULT_LIMIT + "}";
        Object response = send("/foods/search", "POST", body);
        Map<String, Object> root = object(response);
        List<Object> foods = array(root.get("foods"));
        List<FoodSearchResult> matches = new ArrayList<>();
        for (Object value : foods) {
            Map<String, Object> food = object(value);
            String id = string(food.get("fdcId"));
            String name = string(food.get("description"));
            if (id == null || !id.matches("\\d+") || name == null || name.trim().isEmpty()) continue;
            matches.add(new FoodSearchResult(id, name, string(food.get("dataType")),
                    firstString(food, "brandOwner", "brandName"), null, null,
                    null, null, null, null));
            if (matches.size() == RESULT_LIMIT) break;
        }
        return matches;
    }

    public FoodSearchResult getFoodDetails(String fdcId) throws IOException, InterruptedException {
        if (fdcId == null || !fdcId.trim().matches("\\d+")) {
            throw new IllegalArgumentException("Choose a valid USDA food result.");
        }
        Map<String, Object> food = object(send("/food/" + fdcId.trim(), "GET", null));
        String description = string(food.get("description"));
        if (description == null || description.trim().isEmpty()) {
            throw new IOException("USDA returned a food record without a name.");
        }

        Map<String, Object> labelNutrients = objectOrEmpty(food.get("labelNutrients"));
        boolean hasLabelProfile = !labelNutrients.isEmpty();
        Double servingSize = number(food.get("servingSize"));
        String servingUnit = string(food.get("servingSizeUnit"));
        if (hasLabelProfile) {
            if (servingSize == null || servingSize <= 0) servingSize = 1.0;
            if (servingUnit == null || servingUnit.trim().isEmpty()) servingUnit = "serving";
            servingUnit = normalizeUnit(servingUnit);
        } else {
            // FDC nutrient totals for non-branded records are expressed per 100 g.
            servingSize = 100.0;
            servingUnit = "grams";
        }

        Double calories;
        Double protein;
        Double carbs;
        Double fats;
        if (hasLabelProfile) {
            calories = labelValue(labelNutrients, "calories");
            protein = labelValue(labelNutrients, "protein");
            carbs = labelValue(labelNutrients, "carbohydrates");
            fats = labelValue(labelNutrients, "fat");
        } else {
            List<Object> nutrients = array(food.get("foodNutrients"));
            calories = nutrientValue(nutrients, new String[]{"1008", "2048", "2047"},
                    new String[]{"energy"}, "KCAL");
            if (calories == null) {
                Double kilojoules = nutrientValue(nutrients, new String[]{"1062"},
                        new String[]{"energy"}, "KJ");
                if (kilojoules != null) calories = kilojoules / 4.184;
            }
            protein = nutrientValue(nutrients, new String[]{"1003"},
                    new String[]{"protein"}, null);
            carbs = nutrientValue(nutrients, new String[]{"1005"},
                    new String[]{"carbohydrate, by difference", "carbohydrate"}, null);
            fats = nutrientValue(nutrients, new String[]{"1004"},
                    new String[]{"total lipid (fat)", "total fat"}, null);
        }

        return new FoodSearchResult(string(food.get("fdcId")), description,
                string(food.get("dataType")), firstString(food, "brandOwner", "brandName"),
                servingSize, servingUnit, calories, protein, carbs, fats);
    }

    private Object send(String path, String method, String body) throws IOException, InterruptedException {
        if (apiKey.isEmpty()) {
            throw new IOException("USDA_API_KEY is not configured. Set the environment variable and restart NutriTrack.");
        }
        String separator = path.contains("?") ? "&" : "?";
        URI uri = URI.create(baseUri.toString().replaceAll("/$", "") + path + separator
                + "api_key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8));
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");
        if ("POST".equals(method)) {
            builder.header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else {
            builder.GET();
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.net.http.HttpTimeoutException e) {
            throw new IOException("USDA search timed out. Try again.");
        } catch (IOException e) {
            throw new IOException("Could not reach USDA FoodData Central. Check your internet connection and try again.");
        }
        int status = response.statusCode();
        if (status == 401 || status == 403) throw new IOException("USDA rejected the API key. Check USDA_API_KEY.");
        if (status == 404) throw new IOException("The selected USDA food record was not found.");
        if (status == 429) throw new IOException("USDA request limit reached. Wait a while before searching again.");
        if (status < 200 || status >= 300) throw new IOException("USDA service returned HTTP " + status + ". Try again later.");
        try {
            return SimpleJsonParser.parse(response.body());
        } catch (IllegalArgumentException e) {
            throw new IOException("USDA returned an unreadable response. Try again later.");
        }
    }

    private static Double labelValue(Map<String, Object> values, String key) {
        return number(objectOrEmpty(values.get(key)).get("value"));
    }

    private static Double nutrientValue(List<Object> nutrients, String[] ids, String[] names, String unitFilter) {
        for (Object item : nutrients) {
            Map<String, Object> row = objectOrEmpty(item);
            Map<String, Object> nutrient = objectOrEmpty(row.get("nutrient"));
            String id = normalizeId(row.get("nutrientId"));
            if (id == null) id = normalizeId(row.get("nutrientNumber"));
            if (id == null) id = normalizeId(nutrient.get("id"));
            if (id == null) id = normalizeId(nutrient.get("number"));
            String name = firstString(row, "nutrientName", "name");
            if (name == null) name = string(nutrient.get("name"));
            String unit = firstString(row, "unitName");
            if (unit == null) unit = string(nutrient.get("unitName"));
            boolean idMatches = id != null && Arrays.asList(ids).contains(id);
            boolean nameMatches = false;
            if (name != null) {
                String normalized = name.trim().toLowerCase();
                for (String candidate : names) if (normalized.equals(candidate)) nameMatches = true;
            }
            if (!idMatches && !nameMatches) continue;
            if (unitFilter != null && unit != null && !unitFilter.equalsIgnoreCase(unit)) continue;
            Double amount = number(row.get("value"));
            if (amount == null) amount = number(row.get("amount"));
            if (amount != null) return amount;
        }
        return null;
    }

    private static String normalizeUnit(String unit) {
        String clean = unit.trim();
        if (clean.equalsIgnoreCase("g") || clean.equalsIgnoreCase("gram") || clean.equalsIgnoreCase("grams")) return "grams";
        if (clean.equalsIgnoreCase("ml") || clean.equalsIgnoreCase("milliliter") || clean.equalsIgnoreCase("milliliters")) return "ml";
        return clean;
    }

    private static String firstString(Map<String, Object> object, String... keys) {
        for (String key : keys) {
            String value = string(object.get(key));
            if (value != null && !value.trim().isEmpty()) return value;
        }
        return null;
    }

    private static String string(Object value) {
        if (value instanceof Number) {
            double number = ((Number) value).doubleValue();
            if (number == Math.rint(number)) return Long.toString((long) number);
        }
        return value == null ? null : String.valueOf(value);
    }

    private static String normalizeId(Object value) {
        if (value instanceof Number) return Long.toString(((Number) value).longValue());
        String text = string(value);
        if (text != null && text.matches("\\d+\\.0+")) return text.substring(0, text.indexOf('.'));
        return text;
    }

    private static Double number(Object value) {
        if (value instanceof Number) {
            double parsed = ((Number) value).doubleValue();
            return Double.isFinite(parsed) && parsed >= 0 ? parsed : null;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value) throws IOException {
        if (value instanceof Map) return (Map<String, Object>) value;
        throw new IOException("USDA returned an unexpected JSON object.");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objectOrEmpty(Object value) {
        if (value instanceof Map) return (Map<String, Object>) value;
        return Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> array(Object value) {
        if (value instanceof List) return (List<Object>) value;
        return Collections.emptyList();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
