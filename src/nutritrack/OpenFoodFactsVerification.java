package nutritrack;

import com.sun.net.httpserver.HttpServer;
import nutritrack.model.ProductSearchResult;
import nutritrack.service.FoodService;
import nutritrack.service.OpenFoodFactsService;
import nutritrack.service.USDAApiService;
import nutritrack.web.FoodHandler;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Deterministic local verification for the Open Food Facts product lookup. */
public final class OpenFoodFactsVerification {
    private OpenFoodFactsVerification() { }

    public static void main(String[] args) throws Exception {
        HttpServer mock = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        HttpServer api = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mock.createContext("/search", exchange -> respond(exchange, 200,
                "{\"products\":["
                + "{\"code\":\"012345678905\",\"product_name\":\"Masala Noodles\",\"brands\":\"Mock Brand\",\"quantity\":\"70 g\","
                + "\"categories_tags\":[\"en:salty-snacks\"],"
                + "\"nutriments\":{\"energy-kcal_100g\":350,\"proteins_100g\":10,\"carbohydrates_100g\":70,\"fat_100g\":5,\"fiber_100g\":4,\"sugars_100g\":2,\"saturated-fat_100g\":1,\"sodium_100g\":0.6}},"
                + "{\"code\":\"012345678905\",\"product_name\":\"Duplicate listing\",\"brands\":\"Mock Brand\"}]}"));
        mock.createContext("/product/", exchange -> respond(exchange, 200,
                "{\"status\":1,\"product\":{\"code\":\"012345678905\",\"product_name\":\"Masala Noodles\",\"brands\":\"Mock Brand\",\"quantity\":\"70 g\","
                + "\"nutriments\":{\"energy-kcal_100g\":350,\"proteins_100g\":10,\"carbohydrates_100g\":70,\"fat_100g\":5,\"fiber_100g\":4,\"sugars_100g\":2,\"saturated-fat_100g\":1,\"sodium_100g\":0.6}}}"));
        mock.createContext("/oats", exchange -> respond(exchange, 200,
                "{\"products\":[{\"code\":\"012345678906\",\"product_name\":\"Oat Flakes Fine\"," 
                + "\"brands\":\"Test Brand\",\"categories_tags\":[\"en:cereals-and-their-products\",\"en:beverages\"],\"nutriments\":{}}]}"));
        mock.createContext("/matrix", exchange -> respond(exchange, 200, taxonomyMatrix()));
        mock.start();
        try {
            URI base = URI.create("http://127.0.0.1:" + mock.getAddress().getPort());
            OpenFoodFactsService service = new OpenFoodFactsService(
                    base.resolve("/search"), base.resolve("/product/"), HttpClient.newHttpClient());
            FoodService foodService = new FoodService(null,
                    new USDAApiService(URI.create("http://127.0.0.1:1/fdc/v1"), "mock", HttpClient.newHttpClient()),
                    service);
            api.createContext("/api/foods", new FoodHandler(foodService));
            api.start();
            List<ProductSearchResult> results = service.search("noodles");
            check(results.size() == 1, "duplicate barcodes are removed from product results");
            check(service.search("noodles", null, "Mock Brand").size() == 1,
                    "selected brand is used as an optional product search filter");
            check(service.search("noodles", null, "Brand Not In Catalog").size() == 1,
                    "empty brand-filter result safely retains relevant food matches");
            check("Snacks".equals(results.get(0).getCategoryName()), "product category is mapped from actual Open Food Facts tags");
            check(service.search("noodles", "Snacks").size() == 1,
                    "matching category is preferred when the source taxonomy supports it");
            check(service.search("noodles", "Dairy").size() == 1,
                    "no category hit safely falls back to relevant food matches");
            OpenFoodFactsService oatService = new OpenFoodFactsService(base.resolve("/oats"),
                    base.resolve("/product/"), HttpClient.newHttpClient());
            check("Grains".equals(oatService.search("oats").get(0).getCategoryName()),
                    "specific product taxonomy overrides a conflicting broad category tag");
            OpenFoodFactsService matrixService = new OpenFoodFactsService(base.resolve("/matrix"),
                    base.resolve("/product/"), HttpClient.newHttpClient());
            List<ProductSearchResult> matrix = matrixService.search("product");
            check(matrix.size() == 10, "taxonomy lookup retains relevant records across ten category families");
            check(matrix.stream().anyMatch(p -> "Dairy".equals(p.getCategoryName()))
                    && matrix.stream().anyMatch(p -> "Fruits".equals(p.getCategoryName()))
                    && matrix.stream().anyMatch(p -> "Vegetables".equals(p.getCategoryName()))
                    && matrix.stream().anyMatch(p -> "Meat".equals(p.getCategoryName()))
                    && matrix.stream().anyMatch(p -> "Bakery".equals(p.getCategoryName()))
                    && matrix.stream().anyMatch(p -> "Snacks".equals(p.getCategoryName()))
                    && matrix.stream().anyMatch(p -> "Beverages".equals(p.getCategoryName())),
                    "taxonomy maps dairy, fruits, vegetables, meat, bakery, snacks and beverages");
            check(matrixService.search("unrelated dish").isEmpty(), "unrelated product names are excluded from exact-food matches");
            ProductSearchResult product = service.getByBarcode("012345678905");
            check(product != null && "Mock Brand".equals(product.getBrand()), "product detail returns the selected brand");
            check(product.getCalories() == 350.0 && product.getProtein() == 10.0
                    && product.getCarbohydrates() == 70.0 && product.getFats() == 5.0,
                    "core nutrition is read from the per-100 g product record");
            check(product.getFiber() == 4.0 && product.getSugar() == 2.0
                    && product.getSaturatedFat() == 1.0 && product.getSodium() == 600.0,
                    "optional nutrients and sodium mg conversion are mapped from the record");
            URI apiBase = URI.create("http://127.0.0.1:" + api.getAddress().getPort());
            HttpClient apiClient = HttpClient.newHttpClient();
            HttpResponse<String> searchResponse = apiClient.send(HttpRequest.newBuilder(apiBase.resolve("/api/foods/products/search"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"query\":\"noodles\",\"brand\":\"Mock Brand\"}", StandardCharsets.UTF_8))
                    .build(), HttpResponse.BodyHandlers.ofString());
            check(searchResponse.statusCode() == 200 && searchResponse.body().contains("Mock Brand")
                    && searchResponse.body().contains("012345678905"), "product search API returns brand and barcode");
            HttpResponse<String> detailResponse = apiClient.send(HttpRequest.newBuilder(
                    apiBase.resolve("/api/foods/products/details?barcode=012345678905")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            check(detailResponse.statusCode() == 200 && detailResponse.body().contains("\"sodium\":600.0"),
                    "product detail API returns serving nutrients from the selected barcode");
            System.out.println("Open Food Facts verification: all checks passed.");
        } finally {
            api.stop(0);
            mock.stop(0);
        }
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String json)
            throws java.io.IOException {
        byte[] bytes = json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (java.io.OutputStream output = exchange.getResponseBody()) { output.write(bytes); }
    }

    private static String taxonomyMatrix() {
        String[] tags = { "cereals-and-their-products", "rice-products", "dairy-products", "fruits",
                "vegetables", "meats", "bread", "salty-snacks", "beverages", "pasta" };
        StringBuilder json = new StringBuilder("{\"products\":[");
        for (int i = 0; i < tags.length; i++) {
            if (i > 0) json.append(',');
            json.append("{\"code\":\"0123456789").append(String.format("%02d", i + 10))
                    .append("\",\"product_name\":\"Product ").append(i)
                    .append("\",\"categories_tags\":[\"en:").append(tags[i]).append("\"]}");
        }
        return json.append("]}").toString();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("FAILED: " + message);
        System.out.println("PASS: " + message);
    }
}
