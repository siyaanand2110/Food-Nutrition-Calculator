package nutritrack.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nutritrack.model.FoodItem;
import nutritrack.model.FoodSearchResult;
import nutritrack.model.ProductSearchResult;
import nutritrack.service.FoodService;
import nutritrack.utils.SimpleJsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HTTP REST API Handler for Food Management (/api/foods).
 * Processes HTTP GET (search/sort/view), POST (add), and DELETE requests.
 * Uses standard Java without requiring external web frameworks.
 *
 * Owned and maintained by: Member 1 (Food Management - Web Edition)
 */
public class FoodHandler implements HttpHandler {

    private final FoodService foodService;

    public FoodHandler() {
        this.foodService = new FoodService();
    }

    public FoodHandler(FoodService foodService) {
        this.foodService = (foodService != null) ? foodService : new FoodService();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getQuery();

        // Enable CORS (Cross-Origin Resource Sharing)
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

        if (method.equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!path.endsWith("/search-online") && !path.endsWith("/products/search")
                && !path.endsWith("/products/details")) {
            try {
                foodService.ensureDatabaseReady();
            } catch (SQLException e) {
                System.err.println("[FoodHandler ERROR] Food database unavailable: " + e.getMessage());
                sendJsonResponse(exchange, 503,
                        "{\"error\":\"Food database is unavailable. Check the MySQL connection settings.\"}");
                return;
            }
        }

        try {
            if (path.endsWith("/categories")) {
                handleCategories(exchange, method);
                return;
            }
            if (path.endsWith("/barcode")) {
                handleBarcodeLookup(exchange, query);
                return;
            }
            if (path.endsWith("/scanned")) {
                handleScannedProducts(exchange, method, query);
                return;
            }
            if (path.endsWith("/products/search")) {
                if (method.equals("POST")) handleBrandedProductSearch(exchange);
                else sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }
            if (path.endsWith("/products/details")) {
                if (method.equals("GET")) handleBrandedProductDetails(exchange, query);
                else sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }
            if (path.endsWith("/search-online")) {
                if (method.equals("POST")) {
                    handleOnlineSearch(exchange);
                } else if (method.equals("GET")) {
                    handleOnlineFoodDetails(exchange, query);
                } else {
                    sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                }
                return;
            }
            switch (method) {
                case "GET":
                    handleGet(exchange, query);
                    break;
                case "POST":
                    handlePost(exchange);
                    break;
                case "PUT":
                    handlePut(exchange);
                    break;
                case "DELETE":
                    handleDelete(exchange, query);
                    break;
                default:
                    sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                    break;
            }
        } catch (IllegalArgumentException e) {
            sendJsonResponse(exchange, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        } catch (Exception e) {
            System.err.println("[FoodHandler ERROR] " + e.getMessage());
            sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private void handleBrandedProductSearch(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseBodyParams(readRequestBody(exchange));
        String query = params.getOrDefault("query", "").trim();
        if (query.isEmpty()) {
            sendJsonResponse(exchange, 400, "{\"error\":\"Enter a food name to search.\"}");
            return;
        }
        try {
            List<ProductSearchResult> results = foodService.searchBrandedProducts(
                    query, params.get("category"), params.get("brand"));
            StringBuilder json = new StringBuilder("{\"results\":[");
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) json.append(',');
                json.append(productSearchResultToJson(results.get(i)));
            }
            sendJsonResponse(exchange, 200, json.append("]}").toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendJsonResponse(exchange, 503, "{\"error\":\"Product search was interrupted. Try again.\"}");
        } catch (IOException e) {
            sendJsonResponse(exchange, 502, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private void handleBrandedProductDetails(HttpExchange exchange, String query) throws IOException {
        String barcode = parseQueryParams(query).get("barcode");
        try {
            ProductSearchResult product = foodService.getBrandedProduct(barcode);
            if (product == null) {
                sendJsonResponse(exchange, 404, "{\"error\":\"That product is no longer available in Open Food Facts.\"}");
                return;
            }
            sendJsonResponse(exchange, 200, productSearchResultToJson(product));
        } catch (IllegalArgumentException e) {
            sendJsonResponse(exchange, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendJsonResponse(exchange, 503, "{\"error\":\"Product lookup was interrupted. Try again.\"}");
        } catch (IOException e) {
            sendJsonResponse(exchange, 502, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String productSearchResultToJson(ProductSearchResult p) {
        return "{\"barcode\":" + jsonString(p.getBarcode())
                + ",\"name\":" + jsonString(p.getName())
                + ",\"brand\":" + jsonString(p.getBrand())
                + ",\"packageSize\":" + jsonString(p.getPackageSize())
                + ",\"categoryName\":" + jsonString(p.getCategoryName())
                + ",\"calories\":" + jsonNumber(p.getCalories())
                + ",\"protein\":" + jsonNumber(p.getProtein())
                + ",\"carbohydrates\":" + jsonNumber(p.getCarbohydrates())
                + ",\"fats\":" + jsonNumber(p.getFats())
                + ",\"fiber\":" + jsonNumber(p.getFiber())
                + ",\"sugar\":" + jsonNumber(p.getSugar())
                + ",\"saturatedFat\":" + jsonNumber(p.getSaturatedFat())
                + ",\"sodium\":" + jsonNumber(p.getSodium())
                + ",\"nutrientsPer100ml\":" + jsonMap(p.getNutrientsPer100ml()) + "}";
    }

    private String jsonMap(java.util.Map<String, Double> values) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (java.util.Map.Entry<String, Double> entry : values.entrySet()) {
            if (!first) json.append(',');
            first = false;
            json.append(jsonString(entry.getKey())).append(':').append(jsonNumber(entry.getValue()));
        }
        return json.append('}').toString();
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        return body.toString();
    }

    /** POST /api/foods/search-online searches USDA only; it never calls the DAO. */
    private void handleOnlineSearch(HttpExchange exchange) throws IOException {
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        String query = parseBodyParams(body.toString()).getOrDefault("query", "").trim();
        if (query.isEmpty()) {
            sendJsonResponse(exchange, 400, "{\"error\":\"Enter a food name to search.\"}");
            return;
        }
        try {
            List<FoodSearchResult> results = foodService.searchOnline(query);
            StringBuilder json = new StringBuilder("{\"results\":[");
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) json.append(',');
                json.append(foodSearchResultToJson(results.get(i)));
            }
            json.append("]}");
            sendJsonResponse(exchange, 200, json.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendJsonResponse(exchange, 503, "{\"error\":\"USDA search was interrupted. Try again.\"}");
        } catch (IOException e) {
            sendJsonResponse(exchange, onlineErrorStatus(e), "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    /** GET /api/foods/search-online?id=... retrieves details for one USDA match. */
    private void handleOnlineFoodDetails(HttpExchange exchange, String query) throws IOException {
        String fdcId = parseQueryParams(query).get("id");
        if (fdcId == null || !fdcId.matches("\\d+")) {
            sendJsonResponse(exchange, 400, "{\"error\":\"Choose a valid USDA food result.\"}");
            return;
        }
        try {
            sendJsonResponse(exchange, 200, foodSearchResultToJson(foodService.getOnlineFoodDetails(fdcId)));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendJsonResponse(exchange, 503, "{\"error\":\"USDA lookup was interrupted. Try again.\"}");
        } catch (IOException e) {
            sendJsonResponse(exchange, onlineErrorStatus(e), "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private int onlineErrorStatus(IOException error) {
        String message = error.getMessage() == null ? "" : error.getMessage().toLowerCase();
        if (message.contains("api key is not configured") || message.contains("rejected the api key")) return 503;
        if (message.contains("request limit reached")) return 429;
        return 502;
    }

    private String foodSearchResultToJson(FoodSearchResult result) {
        return "{\"fdcId\":\"" + escapeJson(result.getFdcId()) + "\","
                + "\"description\":\"" + escapeJson(result.getDescription()) + "\","
                + "\"displayName\":\"" + escapeJson(result.getDisplayName()) + "\","
                + "\"dataType\":\"" + escapeJson(result.getDataType()) + "\","
                + "\"brandOwner\":\"" + escapeJson(result.getBrandOwner()) + "\","
                + "\"brandName\":" + jsonString(result.getBrandName()) + ","
                + "\"barcodeNumber\":" + jsonString(result.getBarcodeNumber()) + ","
                + "\"servingSize\":" + jsonNumber(result.getServingSize()) + ","
                + "\"servingUnit\":" + jsonString(result.getServingUnit()) + ","
                + "\"calories\":" + jsonNumber(result.getCalories()) + ","
                + "\"protein\":" + jsonNumber(result.getProtein()) + ","
                + "\"carbohydrates\":" + jsonNumber(result.getCarbohydrates()) + ","
                + "\"fats\":" + jsonNumber(result.getFats()) + ","
                + "\"fiber\":" + jsonNumber(result.getFiber()) + ","
                + "\"sugar\":" + jsonNumber(result.getSugar()) + ","
                + "\"saturatedFat\":" + jsonNumber(result.getSaturatedFat()) + ","
                + "\"sodium\":" + jsonNumber(result.getSodium()) + ","
                + "\"referenceWeightGrams\":" + jsonNumber(result.getReferenceWeightGrams()) + ","
                + "\"gramsPerMl\":" + jsonNumber(result.getGramsPerMl()) + ","
                + "\"gramsPerPiece\":" + jsonNumber(result.getGramsPerPiece()) + "}";
    }

    private String jsonNumber(Double value) {
        return value == null || !Double.isFinite(value) ? "null" : Double.toString(value);
    }

    private String jsonString(String value) {
        return value == null ? "null" : "\"" + escapeJson(value) + "\"";
    }

    /**
     * Handles GET /api/foods?search=...&sortBy=...&asc=...
     */
    private void handleGet(HttpExchange exchange, String query) throws IOException {
        Map<String, String> queryParams = parseQueryParams(query);
        String barcode = queryParams.get("barcode");
        if (barcode != null) {
            FoodItem food = foodService.searchFoodByBarcode(barcode);
            if (food == null) {
                sendJsonResponse(exchange, 404, "{\"error\":\"No food product was found for this barcode.\"}");
            } else {
                sendJsonResponse(exchange, 200, foodToJson(food));
            }
            return;
        }
        String search = queryParams.getOrDefault("search", "");
        String category = queryParams.getOrDefault("category", "");
        String sortBy = queryParams.getOrDefault("sortBy", "NAME");
        boolean ascending = Boolean.parseBoolean(queryParams.getOrDefault("asc", "true"));

        List<FoodItem> foods = category.isEmpty()
                ? foodService.searchFood(search) : foodService.filterFoodsByCategory(category);
        if (!category.isEmpty() && !search.trim().isEmpty()) {
            String keyword = search.trim().toLowerCase();
            foods.removeIf(food -> !food.getFoodName().toLowerCase().contains(keyword));
        }
        List<FoodItem> sortedFoods = foodService.getSortedFoods(foods, sortBy, ascending);

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < sortedFoods.size(); i++) {
            json.append(foodToJson(sortedFoods.get(i)));
            if (i < sortedFoods.size() - 1) {
                json.append(",");
            }
        }
        json.append("]");

        sendJsonResponse(exchange, 200, json.toString());
    }

    /**
     * Handles POST /api/foods (Creates a new FoodItem from JSON or form payload)
     */
    private void handlePost(HttpExchange exchange) throws IOException {
        Map<String, String> params = readBodyParams(exchange);

        try {
            String name = params.get("foodName");
            String unit = params.getOrDefault("servingUnit", "grams");
            double servingSize = Double.parseDouble(params.getOrDefault("defaultServingSize", "100.0"));
            double calories = Double.parseDouble(params.getOrDefault("calories", "0.0"));
            double protein = Double.parseDouble(params.getOrDefault("protein", "0.0"));
            double carbs = Double.parseDouble(params.getOrDefault("carbohydrates", "0.0"));
            double fats = Double.parseDouble(params.getOrDefault("fats", "0.0"));

            FoodItem food = new FoodItem(name, unit, servingSize, calories, protein, carbs, fats,
                    params.getOrDefault("brandName", ""),
                    params.getOrDefault("categoryName", "Other"),
                    params.getOrDefault("barcodeNumber", ""));
            food.setInternalBarcode(params.get("internalBarcode"));
            food.setNutritionSource(params.getOrDefault("nutritionSource", "MANUAL"));
            applyOptionalNutrients(food, params);
            boolean success = foodService.addFood(food);

            if (success) {
                String responseJson = "{\"success\":true,\"message\":\"Food item added successfully\",\"foodId\":"
                        + food.getFoodId() + ",\"internalBarcode\":" + jsonString(food.getInternalBarcode())
                        + ",\"barcodeType\":" + jsonString(food.getBarcodeType()) + "}";
                sendJsonResponse(exchange, 201, responseJson);
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Failed to add food. Name may already exist or database is offline.\"}");
            }
        } catch (IllegalArgumentException e) {
            sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private void handlePut(HttpExchange exchange) throws IOException {
        Map<String, String> params = readBodyParams(exchange);
        try {
            int foodId = parseIntegerParam(params.getOrDefault("foodId", "0"));
            FoodItem food = new FoodItem(foodId,
                    params.get("foodName"),
                    params.getOrDefault("servingUnit", "grams"),
                    Double.parseDouble(params.getOrDefault("defaultServingSize", "100")),
                    Double.parseDouble(params.getOrDefault("calories", "0")),
                    Double.parseDouble(params.getOrDefault("protein", "0")),
                    Double.parseDouble(params.getOrDefault("carbohydrates", "0")),
                    Double.parseDouble(params.getOrDefault("fats", "0")),
                    params.getOrDefault("brandName", ""),
                    params.getOrDefault("categoryName", "Other"),
                    params.getOrDefault("barcodeNumber", ""));
            food.setInternalBarcode(params.get("internalBarcode"));
            food.setNutritionSource(params.getOrDefault("nutritionSource", "MANUAL"));
            applyOptionalNutrients(food, params);
            if (foodService.updateFood(food)) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Food item updated successfully.\"}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Food item could not be updated.\"}");
            }
        } catch (NumberFormatException e) {
            sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Enter valid numeric values and food ID.\"}");
        } catch (IllegalArgumentException e) {
            sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private void handleCategories(HttpExchange exchange, String method) throws IOException {
        if ("GET".equals(method)) {
            List<String> categories = foodService.getFoodCategories();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < categories.size(); i++) {
                if (i > 0) json.append(',');
                json.append('"').append(escapeJson(categories.get(i))).append('"');
            }
            sendJsonResponse(exchange, 200, json.append(']').toString());
            return;
        }
        if ("POST".equals(method)) {
            String categoryName = readBodyParams(exchange).get("categoryName");
            boolean added = foodService.addFoodCategory(categoryName);
            if (added) {
                sendJsonResponse(exchange, 201, "{\"success\":true,\"message\":\"Category added.\"}");
            } else {
                sendJsonResponse(exchange, 409, "{\"success\":false,\"message\":\"That category already exists.\"}");
            }
            return;
        }
        sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
    }

    private void handleBarcodeLookup(HttpExchange exchange, String query) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(query);
        String barcode = params.getOrDefault("number", params.getOrDefault("barcode", ""));
        FoodItem food = foodService.searchFoodByBarcode(barcode);
        if (food == null) {
            sendJsonResponse(exchange, 404, "{\"error\":\"No food product was found for this barcode.\"}");
        } else {
            sendJsonResponse(exchange, 200, foodToJson(food));
        }
    }

    private void handleScannedProducts(HttpExchange exchange, String method, String query) throws IOException {
        if ("GET".equals(method)) {
            sendFoods(exchange, foodService.getSavedScannedProducts());
            return;
        }
        if ("POST".equals(method)) {
            Map<String, String> params = readBodyParams(exchange);
            try {
                int foodId = parseIntegerParam(params.getOrDefault("foodId", "0"));
                if (foodService.saveScannedProduct(foodId)) {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Scanned product saved.\"}");
                } else {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Product could not be saved.\"}");
                }
            } catch (NumberFormatException e) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Enter a valid food ID.\"}");
            }
            return;
        }
        if ("DELETE".equals(method)) {
            Map<String, String> params = parseQueryParams(query);
            try {
                int foodId = Integer.parseInt(params.getOrDefault("id", "0"));
                if (foodService.removeSavedScannedProduct(foodId)) {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Saved product removed.\"}");
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Saved product was not found.\"}");
                }
            } catch (NumberFormatException e) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Enter a valid food ID.\"}");
            }
            return;
        }
        sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
    }

    /**
     * Handles DELETE /api/foods?id=...
     */
    private void handleDelete(HttpExchange exchange, String query) throws IOException {
        Map<String, String> queryParams = parseQueryParams(query);
        String idStr = queryParams.get("id");

        if (idStr == null || idStr.isEmpty()) {
            sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Missing food id parameter\"}");
            return;
        }

        try {
            int foodId = Integer.parseInt(idStr);
            boolean deleted = foodService.deleteFood(foodId);
            if (deleted) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Food item deleted successfully\"}");
            } else {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Cannot delete food item. It may be linked to saved meals.\"}");
            }
        } catch (NumberFormatException e) {
            sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Invalid food id\"}");
        }
    }

    // --- Helper Serialization & Parsing Methods ---

    private String foodToJson(FoodItem f) {
        return String.format(
            "{\"foodId\":%d,\"foodName\":\"%s\",\"brandName\":\"%s\",\"categoryName\":\"%s\","
            + "\"barcodeNumber\":%s,\"servingUnit\":\"%s\",\"defaultServingSize\":%.2f,"
            + "\"calories\":%.2f,\"protein\":%.2f,\"carbohydrates\":%.2f,\"fats\":%.2f,"
            + "\"fiber\":%s,\"sugar\":%s,\"saturatedFat\":%s,\"sodium\":%s,"
            + "\"internalBarcode\":%s,\"barcodeType\":\"%s\",\"nutritionSource\":\"%s\"}",
            f.getFoodId(),
            escapeJson(f.getFoodName()),
            escapeJson(f.getBrandName()),
            escapeJson(f.getCategoryName()),
            f.getBarcodeNumber() == null ? "null" : "\"" + escapeJson(f.getBarcodeNumber()) + "\"",
            escapeJson(f.getServingUnit()),
            f.getDefaultServingSize(),
            f.getCalories(),
            f.getProtein(),
            f.getCarbohydrates(),
            f.getFats(),
            jsonNumber(f.getFiber()),
            jsonNumber(f.getSugar()),
            jsonNumber(f.getSaturatedFat()),
            jsonNumber(f.getSodium()),
            jsonString(f.getInternalBarcode()),
            escapeJson(f.getBarcodeType()),
            escapeJson(f.getNutritionSource())
        );
    }

    private void applyOptionalNutrients(FoodItem food, Map<String, String> params) {
        food.setFiber(parseOptionalDouble(params.get("fiber"), "Fiber"));
        food.setSugar(parseOptionalDouble(params.get("sugar"), "Sugar"));
        food.setSaturatedFat(parseOptionalDouble(params.get("saturatedFat"), "Saturated fat"));
        food.setSodium(parseOptionalDouble(params.get("sodium"), "Sodium"));
    }

    private Double parseOptionalDouble(String value, String label) {
        if (value == null || value.trim().isEmpty() || "null".equalsIgnoreCase(value.trim())) return null;
        try { return Double.valueOf(value.trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Enter a valid " + label + " value."); }
    }

    private void sendFoods(HttpExchange exchange, List<FoodItem> foods) throws IOException {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < foods.size(); i++) {
            if (i > 0) json.append(',');
            json.append(foodToJson(foods.get(i)));
        }
        sendJsonResponse(exchange, 200, json.append(']').toString());
    }

    private Map<String, String> readBodyParams(HttpExchange exchange) throws IOException {
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        return parseBodyParams(body.toString());
    }

    private int parseIntegerParam(String value) {
        double numeric = Double.parseDouble(value);
        if (!Double.isFinite(numeric) || numeric != Math.rint(numeric)
                || numeric < Integer.MIN_VALUE || numeric > Integer.MAX_VALUE) {
            throw new NumberFormatException("Expected an integer.");
        }
        return (int) numeric;
    }

    private void sendJsonResponse(HttpExchange exchange, int statusCode, String jsonResponse) throws IOException {
        byte[] bytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;

        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                map.put(urlDecode(entry[0]), urlDecode(entry[1]));
            } else if (entry.length == 1) {
                map.put(urlDecode(entry[0]), "");
            }
        }
        return map;
    }

    private Map<String, String> parseBodyParams(String body) {
        Map<String, String> map = new HashMap<>();
        if (body == null || body.trim().isEmpty()) return map;

        String trimmed = body.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            try {
                Object parsed = SimpleJsonParser.parse(trimmed);
                if (parsed instanceof Map) {
                    Map<?, ?> values = (Map<?, ?>) parsed;
                    for (Map.Entry<?, ?> entry : values.entrySet()) {
                        if (entry.getKey() != null && entry.getValue() != null) {
                            map.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                        }
                    }
                }
            } catch (IllegalArgumentException ignored) {
                // Treat malformed JSON as an empty payload so the endpoint returns validation feedback.
            }
        } else {
            // URL Encoded form data: name=val&name2=val2
            map = parseQueryParams(trimmed);
        }
        return map;
    }

    private String urlDecode(String val) {
        try {
            return URLDecoder.decode(val, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return val;
        }
    }

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\b", "\\b")
                  .replace("\f", "\\f")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}
