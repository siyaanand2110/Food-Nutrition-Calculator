package nutritrack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import nutritrack.database.FoodDAO;
import nutritrack.model.FoodItem;
import nutritrack.model.FoodSearchResult;
import nutritrack.model.Nutrition;
import nutritrack.service.FoodService;
import nutritrack.service.USDAApiService;
import nutritrack.web.FoodHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Local mock-server verification for USDA lookup and its no-save behavior. */
public final class USDAApiVerification {
    private static int checks;
    private static int mockPort;

    private USDAApiVerification() { }

    public static void main(String[] args) throws Exception {
        HttpServer usdaMock = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        usdaMock.createContext("/fdc/v1", USDAApiVerification::handleMockUSDA);
        usdaMock.start();
        mockPort = usdaMock.getAddress().getPort();

        TrackingFoodDAO dao = new TrackingFoodDAO();
        USDAApiService usda = new USDAApiService(
                URI.create("http://127.0.0.1:" + mockPort + "/fdc/v1"),
                "test-key", HttpClient.newHttpClient());
        FoodService foodService = new FoodService(dao, usda);
        HttpServer appMock = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        appMock.createContext("/api/foods", new FoodHandler(foodService));
        appMock.start();

        try {
            testEmptyQuery(usda);
            testMissingKey();
            testUSDAService(usda, foodService, dao);
            testBrowserEndpoints(appMock, dao);
            testManualAddPath(appMock, dao);
            System.out.println("USDA verification: " + checks + " checks passed.");
        } finally {
            appMock.stop(0);
            usdaMock.stop(0);
        }
    }

    private static void testEmptyQuery(USDAApiService service) throws Exception {
        try {
            service.searchFoods("  ");
            throw new AssertionError("Blank query should be rejected");
        } catch (IllegalArgumentException expected) {
            check(true, "Blank food name rejected");
        }
    }

    private static void testMissingKey() throws Exception {
        USDAApiService noKey = new USDAApiService(URI.create("http://127.0.0.1:1/fdc/v1"), "", HttpClient.newHttpClient());
        try {
            noKey.searchFoods("Banana");
            throw new AssertionError("Missing API key should be rejected");
        } catch (IOException expected) {
            check(expected.getMessage().contains("USDA_API_KEY"), "Missing API key gives configuration guidance");
        }
    }

    private static void testUSDAService(USDAApiService service, FoodService foodService,
            TrackingFoodDAO dao) throws Exception {
        List<FoodSearchResult> results = service.searchFoods("Banana");
        check(results.size() == 3, "Multiple USDA matches are returned");
        check("12346".equals(results.get(0).getFdcId())
                && results.stream().anyMatch(result -> "12345".equals(result.getFdcId())),
                "Branded USDA matches rank first while numeric generic IDs remain available");
        check(service.searchFoods("NoSuchFood").isEmpty(), "Unavailable food search returns no matches safely");

        FoodSearchResult banana = service.getFoodDetails("12345");
        check(banana.getServingSize() == 100.0 && "grams".equals(banana.getServingUnit()), "Foundation data uses 100 g basis");
        check(banana.getCalories() == 89.0 && banana.getProtein() == 1.1
                && banana.getCarbohydrates() == 22.8 && banana.getFats() == 0.3, "USDA macros are extracted");
        Nutrition scaled = Nutrition.scale(new FoodItem("Banana", "grams", banana.getServingSize(),
                banana.getCalories(), banana.getProtein(), banana.getCarbohydrates(), banana.getFats()), 150);
        check(scaled.getTotalCalories() == 133.5 && scaled.getTotalCarbs() == 34.2,
                "Meal nutrition scales once from the saved base serving");

        FoodSearchResult branded = service.getFoodDetails("12346");
        check(branded.getServingSize() == 40.0 && "grams".equals(branded.getServingUnit()), "Branded nutrition keeps label serving basis");
        check(branded.getCalories() == 120.0 && branded.getFats() == null,
                "Missing nutrient stays missing instead of being invented");
        check("Mock Brand".equals(branded.getBrandName()) && "012345678905".equals(branded.getBarcodeNumber()),
                "Branded USDA details include brand and valid barcode");
        FoodSearchResult oatMilk = service.getFoodDetails("12348");
        check(oatMilk.getServingSize() == 1.0 && "cup".equals(oatMilk.getServingUnit()),
                "Generic USDA detail uses the household serving portion");
        check(oatMilk.getCalories() == 120.0 && oatMilk.getProtein() == 2.4
                        && oatMilk.getCarbohydrates() == 24.0 && oatMilk.getFats() == 4.8,
                "Generic USDA nutrients scale to the serving gram weight");
        check(oatMilk.getBrandName() == null && oatMilk.getBarcodeNumber() == null,
                "Generic USDA records do not invent brand or barcode data");
        FoodSearchResult energyOnly = service.getFoodDetails("12347");
        check(Math.abs(energyOnly.getCalories() - (1000.0 / 4.184)) < 0.001,
                "USDA kilojoules convert to kcal when kcal is unavailable");

        foodService.searchOnline("Banana");
        foodService.getOnlineFoodDetails("12345");
        check(dao.insertCalls == 0, "USDA lookups do not call the food insert operation");

        USDAApiService badKey = new USDAApiService(serviceBase(), "bad-key", HttpClient.newHttpClient());
        try {
            badKey.searchFoods("Banana");
            throw new AssertionError("Invalid API key should be rejected");
        } catch (IOException expected) {
            check(expected.getMessage().contains("rejected the API key"), "Invalid API key is handled safely");
        }
    }

    // Keeps the mock base URL independent from USDAApiService internals.
    private static URI serviceBase() {
        return URI.create("http://127.0.0.1:" + mockPort + "/fdc/v1");
    }

    private static void testBrowserEndpoints(HttpServer appMock, TrackingFoodDAO dao) throws Exception {
        int port = appMock.getAddress().getPort();
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest searchRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/foods/search-online"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"query\":\"Banana\"}"))
                .build();
        HttpResponse<String> search = client.send(searchRequest, HttpResponse.BodyHandlers.ofString());
        check(search.statusCode() == 200 && search.body().contains("12345"), "Browser search endpoint returns USDA matches");

        HttpRequest detailsRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/foods/search-online?id=12345")).GET().build();
        HttpResponse<String> details = client.send(detailsRequest, HttpResponse.BodyHandlers.ofString());
        check(details.statusCode() == 200 && details.body().contains("\"calories\":89.0"), "Browser detail endpoint returns nutrients");
        check(dao.insertCalls == 0, "Browser USDA endpoints do not write to MySQL");
    }

    private static void testManualAddPath(HttpServer appMock, TrackingFoodDAO dao) throws Exception {
        int port = appMock.getAddress().getPort();
        String body = "{\"foodName\":\"Reviewed Banana\",\"servingUnit\":\"grams\","
                + "\"defaultServingSize\":100,\"calories\":89,\"protein\":1.1,"
                + "\"carbohydrates\":22.8,\"fats\":0.3}";
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/foods"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        check(response.statusCode() == 201 && response.body().contains("\"success\":true") && dao.insertCalls == 1,
                "Explicit Add Food endpoint is the only path that inserts");
    }

    private static void handleMockUSDA(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String key = exchange.getRequestURI().getRawQuery();
        int status = key != null && key.contains("api_key=bad-key") ? 403 : 200;
        String response;
        if (status != 200) {
            response = "{\"message\":\"invalid key\"}";
        } else if (path.endsWith("/foods/search")) {
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            response = requestBody.contains("NoSuchFood") ? "{\"foods\":[]}" : "{\"foods\":["
                    + "{\"fdcId\":12345,\"description\":\"Bananas, raw\",\"dataType\":\"Foundation\"},"
                    + "{\"fdcId\":12346,\"description\":\"Banana chips\",\"dataType\":\"Branded\",\"brandOwner\":\"Mock Foods\",\"brandName\":\"Mock Brand\",\"gtinUpc\":\"012345678905\"},"
                    + "{\"fdcId\":12348,\"description\":\"Oat milk\",\"dataType\":\"Survey (FNDDS)\"}]}";
        } else if (path.endsWith("/12345")) {
            response = "{\"fdcId\":12345,\"description\":\"Bananas, raw\",\"dataType\":\"Foundation\",\"foodNutrients\":["
                    + "{\"nutrientId\":1008,\"nutrientName\":\"Energy\",\"unitName\":\"kcal\",\"value\":89},"
                    + "{\"nutrientId\":1003,\"nutrientName\":\"Protein\",\"unitName\":\"g\",\"value\":1.1},"
                    + "{\"nutrientId\":1005,\"nutrientName\":\"Carbohydrate, by difference\",\"unitName\":\"g\",\"value\":22.8},"
                    + "{\"nutrientId\":1004,\"nutrientName\":\"Total lipid (fat)\",\"unitName\":\"g\",\"value\":0.3}]}";
        } else if (path.endsWith("/12346")) {
            response = "{\"fdcId\":12346,\"description\":\"Banana chips\",\"dataType\":\"Branded\","
                    + "\"brandOwner\":\"Mock Foods\",\"brandName\":\"Mock Brand\",\"gtinUpc\":\"012345678905\","
                    + "\"servingSize\":40,\"servingSizeUnit\":\"g\",\"labelNutrients\":{"
                    + "\"calories\":{\"value\":120},\"protein\":{\"value\":1},\"carbohydrates\":{\"value\":22}}}";
        } else if (path.endsWith("/12347")) {
            response = "{\"fdcId\":12347,\"description\":\"Energy test food\",\"dataType\":\"Foundation\",\"foodNutrients\":["
                    + "{\"nutrientId\":1062,\"nutrientName\":\"Energy\",\"unitName\":\"KJ\",\"value\":1000}]}";
        } else if (path.endsWith("/12348")) {
            response = "{\"fdcId\":12348,\"description\":\"Oat milk\",\"dataType\":\"Survey (FNDDS)\",\"foodPortions\":["
                    + "{\"amount\":1,\"portionDescription\":\"1 cup\",\"gramWeight\":240,\"measureUnit\":{\"name\":\"cup\",\"abbreviation\":\"cup\"}}],\"foodNutrients\":["
                    + "{\"nutrientId\":1008,\"nutrientName\":\"Energy\",\"unitName\":\"kcal\",\"value\":50},"
                    + "{\"nutrientId\":1003,\"nutrientName\":\"Protein\",\"unitName\":\"g\",\"value\":1},"
                    + "{\"nutrientId\":1005,\"nutrientName\":\"Carbohydrate, by difference\",\"unitName\":\"g\",\"value\":10},"
                    + "{\"nutrientId\":1004,\"nutrientName\":\"Total lipid (fat)\",\"unitName\":\"g\",\"value\":2}]}";
        } else {
            status = 404;
            response = "{}";
        }
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError("FAILED: " + description);
        checks++;
        System.out.println("PASS: " + description);
    }

    private static final class TrackingFoodDAO extends FoodDAO {
        private int insertCalls;

        @Override public void initializeExtendedSchema() { }
        @Override public FoodItem findByBarcode(String barcode) { return null; }
        @Override public java.util.List<String> findCategories() { return java.util.List.of("Other"); }

        @Override
        public boolean insert(FoodItem food) {
            insertCalls++;
            food.setFoodId(insertCalls);
            return true;
        }
    }
}
