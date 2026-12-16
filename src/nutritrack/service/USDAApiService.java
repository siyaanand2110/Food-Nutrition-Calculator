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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Server-side client for the USDA FoodData Central API. */
public class USDAApiService {
    private static final URI USDA_BASE_URI = URI.create("https://api.nal.usda.gov/fdc/v1");
    private static final int RESULT_LIMIT = 10;
    private static final Pattern PORTION_DESCRIPTION = Pattern.compile("^\\s*(\\d+(?:\\.\\d+)?)\\s*(.*)$");
    private final HttpClient httpClient;
    private final URI baseUri;
    private final String apiKey;
    private final boolean reloadConfiguredKey;

    public USDAApiService() {
        this(USDA_BASE_URI, null, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8)).build());
    }

    /** Prefer the environment, then the root key file, then the optional developer-local config. */
    private static String loadConfiguredApiKey() {
        String environmentKey = System.getenv("USDA_API_KEY");
        if (isUsableKey(environmentKey)) return environmentKey.trim();

        String rootKey = readConfiguredKey(Paths.get("USDA_API_KEY"), true);
        if (!rootKey.isEmpty()) return rootKey;

        return readConfiguredKey(Paths.get("USDA_API_KEY.local"), false);
    }

    /** Reads either KEY=value, or a raw single-line key when allowed for the extensionless file. */
    private static String readConfiguredKey(Path config, boolean allowRawKey) {
        if (!Files.isRegularFile(config)) return "";
        try (BufferedReader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.replace("\uFEFF", "").trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int separator = line.indexOf('=');
                String value;
                if (separator < 0) {
                    if (!allowRawKey) continue;
                    value = line;
                } else {
                    if (!"USDA_API_KEY".equalsIgnoreCase(line.substring(0, separator).trim())) continue;
                    value = line.substring(separator + 1).trim();
                }
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1).trim();
                }
                return isUsableKey(value) ? value : "";
            }
        } catch (IOException ignored) {
            // Keep manual catalog entry available when the optional local key file cannot be read.
        }
        return "";
    }

    private static boolean isUsableKey(String value) {
        if (value == null) return false;
        String key = value.trim();
        return !key.isEmpty() && !"PASTE_FRESH_KEY_HERE".equalsIgnoreCase(key)
                && !key.toLowerCase().contains("your_data_gov_api_key");
    }

    /** Injectable constructor used by local service verification with a mock HTTP server. */
    public USDAApiService(URI baseUri, String apiKey, HttpClient httpClient) {
        this.baseUri = baseUri;
        this.reloadConfiguredKey = apiKey == null;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.httpClient = httpClient;
    }

    public List<FoodSearchResult> searchFoods(String query) throws IOException, InterruptedException {
        String cleanQuery = query == null ? "" : query.trim();
        if (cleanQuery.isEmpty()) throw new IllegalArgumentException("Enter a food name to search.");
        String body = "{\"query\":\"" + escapeJson(cleanQuery) + "\",\"pageSize\":50}";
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
                    string(food.get("brandOwner")), firstString(food, "brandName", "brandOwner"),
                    validBarcode(string(food.get("gtinUpc"))), null, null,
                    null, null, null, null));
        }
        matches.sort(Comparator.comparingInt(USDAApiService::productMetadataScore).reversed());
        return matches.size() <= RESULT_LIMIT
                ? matches : new ArrayList<>(matches.subList(0, RESULT_LIMIT));
    }

    private static int productMetadataScore(FoodSearchResult result) {
        int score = "Branded".equalsIgnoreCase(result.getDataType()) ? 100 : 0;
        if (result.getBrandName() != null && !result.getBrandName().trim().isEmpty()) score += 20;
        if (result.getBarcodeNumber() != null && !result.getBarcodeNumber().trim().isEmpty()) score += 40;
        return score;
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
        PortionServing portionServing = null;
        if (hasLabelProfile) {
            if (servingSize == null || servingSize <= 0) servingSize = 1.0;
            if (servingUnit == null || servingUnit.trim().isEmpty()) servingUnit = "serving";
            servingUnit = normalizeUnit(servingUnit);
            if ("ml".equals(servingUnit) && isFluidOunce(string(food.get("servingSizeUnit")))) {
                servingSize *= 29.5735295625;
            }
        } else {
            // Generic USDA nutrients are per 100 g; use the first household portion when available.
            portionServing = choosePortion(array(food.get("foodPortions")));
            if (portionServing == null) {
                servingSize = 100.0;
                servingUnit = "grams";
            } else {
                servingSize = portionServing.amount;
                servingUnit = portionServing.unit;
            }
        }

        Double calories;
        Double protein;
        Double carbs;
        Double fats;
        Double fiber;
        Double sugar;
        Double saturatedFat;
        Double sodium;
        if (hasLabelProfile) {
            calories = labelValue(labelNutrients, "calories");
            protein = labelValue(labelNutrients, "protein");
            carbs = labelValue(labelNutrients, "carbohydrates");
            fats = labelValue(labelNutrients, "fat");
            fiber = labelValue(labelNutrients, "fiber");
            sugar = labelValue(labelNutrients, "sugars");
            saturatedFat = labelValue(labelNutrients, "saturatedFat");
            sodium = labelValue(labelNutrients, "sodium");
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
            fiber = nutrientValue(nutrients, new String[]{"1079"}, new String[]{"fiber, total dietary"}, null);
            sugar = nutrientValue(nutrients, new String[]{"2000"}, new String[]{"sugars, total"}, null);
            saturatedFat = nutrientValue(nutrients, new String[]{"1258"},
                    new String[]{"fatty acids, total saturated"}, null);
            sodium = nutrientValue(nutrients, new String[]{"1093"}, new String[]{"sodium, na"}, null);
            if (portionServing != null) {
                double factor = portionServing.gramWeight / 100.0;
                calories = scale(calories, factor);
                protein = scale(protein, factor);
                carbs = scale(carbs, factor);
                fats = scale(fats, factor);
                fiber = scale(fiber, factor);
                sugar = scale(sugar, factor);
                saturatedFat = scale(saturatedFat, factor);
                sodium = scale(sodium, factor);
            }
        }

        Double referenceWeight = portionServing == null ? null : portionServing.gramWeight;
        Double gramsPerMl = null;
        Double gramsPerPiece = null;
        if (portionServing != null) {
            String portionUnit = portionServing.unit.toLowerCase();
            double mlPerUnit = "ml".equals(portionUnit) ? 1.0
                    : "cup".equals(portionUnit) ? 236.5882365
                    : "tablespoon".equals(portionUnit) ? 14.7867648
                    : "teaspoon".equals(portionUnit) ? 4.92892159 : 0.0;
            if (mlPerUnit > 0) gramsPerMl = portionServing.gramWeight / (portionServing.amount * mlPerUnit);
            if ("pieces".equals(portionUnit) || "piece".equals(portionUnit)) {
                gramsPerPiece = portionServing.gramWeight / portionServing.amount;
            }
        }
        return new FoodSearchResult(string(food.get("fdcId")), description,
                string(food.get("dataType")), string(food.get("brandOwner")),
                firstString(food, "brandName", "brandOwner"), validBarcode(string(food.get("gtinUpc"))),
                servingSize, servingUnit, calories, protein, carbs, fats, fiber, sugar, saturatedFat, sodium,
                referenceWeight, gramsPerMl, gramsPerPiece);
    }

    private static PortionServing choosePortion(List<Object> portions) {
        for (int pass = 0; pass < 2; pass++) {
            for (Object value : portions) {
                Map<String, Object> portion = objectOrEmpty(value);
                Double gramWeight = number(portion.get("gramWeight"));
                if (gramWeight == null || gramWeight <= 0) continue;

                Double amount = number(portion.get("amount"));
                String description = firstString(portion, "portionDescription");
                Matcher match = description == null ? null : PORTION_DESCRIPTION.matcher(description);
                if ((amount == null || amount <= 0) && match != null && match.matches()) {
                    amount = number(Double.valueOf(match.group(1)));
                }
                if (amount == null || amount <= 0) amount = 1.0;

                Map<String, Object> measureUnit = objectOrEmpty(portion.get("measureUnit"));
                String unit = firstString(measureUnit, "name", "abbreviation");
                if (isUnknownUnit(unit)) unit = null;
                if (unit == null && match != null && match.matches()) {
                    unit = match.group(2).replaceFirst("^[,\\s]+", "").split("[,;]", 2)[0].trim();
                    if (isUnknownUnit(unit)) unit = null;
                }
                if (unit == null || unit.isEmpty()) unit = firstString(portion, "modifier");
                if (isUnknownUnit(unit)) unit = null;
                if (unit == null || unit.isEmpty()) unit = "grams";
                boolean fluidOunce = isFluidOunce(unit);
                unit = normalizeUnit(unit);
                if (fluidOunce) amount *= 29.5735295625;

                boolean metric = isMassOrVolumeUnit(unit);
                if ((pass == 0 && metric) || (pass == 1 && !metric)) continue;
                if (isMassUnit(unit)) amount = gramWeight;
                return new PortionServing(amount, unit, gramWeight);
            }
        }
        return null;
    }

    private static Double scale(Double value, double factor) {
        return value == null ? null : value * factor;
    }

    private static boolean isMassOrVolumeUnit(String unit) {
        return isMassUnit(unit) || "ml".equalsIgnoreCase(unit)
                || "milliliter".equalsIgnoreCase(unit) || "milliliters".equalsIgnoreCase(unit);
    }

    private static boolean isMassUnit(String unit) {
        return "g".equalsIgnoreCase(unit) || "gram".equalsIgnoreCase(unit)
                || "grams".equalsIgnoreCase(unit);
    }

    private static boolean isUnknownUnit(String unit) {
        if (unit == null || unit.trim().isEmpty()) return true;
        String normalized = unit.trim().toLowerCase();
        return "undetermined".equals(normalized) || "unknown".equals(normalized)
                || "not applicable".equals(normalized) || "na".equals(normalized);
    }

    private static String validBarcode(String value) {
        return value != null && value.matches("\\d{8,14}") ? value : null;
    }

    private static final class PortionServing {
        private final double amount;
        private final String unit;
        private final double gramWeight;

        private PortionServing(double amount, String unit, double gramWeight) {
            this.amount = amount;
            this.unit = unit;
            this.gramWeight = gramWeight;
        }
    }

    private Object send(String path, String method, String body) throws IOException, InterruptedException {
        // The web server is long lived. Reload the project config for each call so
        // key rotations take effect immediately without leaving a stale key in memory.
        String activeApiKey = reloadConfiguredKey ? loadConfiguredApiKey() : apiKey;
        if (activeApiKey.isEmpty()) {
            throw new IOException("USDA_API_KEY is not configured. Set it in the project config or server environment.");
        }
        String separator = path.contains("?") ? "&" : "?";
        URI uri = URI.create(baseUri.toString().replaceAll("/$", "") + path + separator
                + "api_key=" + URLEncoder.encode(activeApiKey, StandardCharsets.UTF_8));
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
            if (hasPermissionDeniedCause(e)) {
                throw new IOException("NutriTrack cannot open an outbound HTTPS connection to USDA. Allow the Java server outbound access on TCP port 443, or use an unrestricted network.");
            }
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

    private static boolean hasPermissionDeniedCause(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message != null && (message.toLowerCase().contains("permission denied")
                    || message.toLowerCase().contains("access is denied"))) return true;
        }
        return false;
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
        if (isFluidOunce(clean)) return "ml";
        return clean;
    }

    private static boolean isFluidOunce(String unit) {
        if (unit == null) return false;
        String clean = unit.trim().toLowerCase().replace(".", "");
        return clean.equals("fl oz") || clean.equals("floz") || clean.equals("fluid ounce")
                || clean.equals("fluid ounces") || clean.equals("fluidounce") || clean.equals("fluidounces");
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
