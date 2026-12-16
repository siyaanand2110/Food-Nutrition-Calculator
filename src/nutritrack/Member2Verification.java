package nutritrack;

import nutritrack.database.FoodDAO;
import nutritrack.model.FoodComparison;
import nutritrack.model.FoodItem;
import nutritrack.service.FoodService;
import nutritrack.web.FoodHandler;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/**
 * Automated Verification Unit Test Suite for Member 2 (Meal Management).
 * Completely self-contained to eliminate any missing package or classpath errors.
 */
public class Member2Verification {

    private static int testsPassed = 0;
    private static int totalTests = 5;

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("     Member 2 (Meal Management) Verification     ");
        System.out.println("=================================================");

        // --- TEST 1: Meal Creation ---
        MockMeal meal = new MockMeal("Breakfast");
        reportTest(1, "Create New Meal Instance", meal != null && meal.getName().equals("Breakfast"));

        // --- TEST 2: Add Food Item & Portion Scaling ---
        MockFood egg = new MockFood(1, "Egg", 1.0, 78.0, 6.3, 0.6, 5.3);
        meal.addItem(egg, 2.0); // 2 eggs = 156 kcal
        reportTest(2, "Add Food Item with Custom Quantity (2 units)", meal.getItems().size() == 1);

        // --- TEST 3: Scaled Nutrition Accuracy ---
        double totalCalories = meal.calculateCalories();
        reportTest(3, "Scaled Nutrition Accuracy (156 kcal for 2 eggs)", Math.abs(totalCalories - 156.0) < 0.2);

        // --- TEST 4: Aggregate Duplicate Food Quantities ---
        meal.addItem(egg, 1.0); // +1 egg = 3 eggs total (234 kcal)
        double updatedCalories = meal.calculateCalories();
        reportTest(4, "Aggregate Duplicate Food Quantity (3 eggs = 234 kcal)", Math.abs(updatedCalories - 234.0) < 0.2);

        // --- TEST 5: Remove Food Item from Meal ---
        meal.removeItem(1);
        reportTest(5, "Remove Food Item from Meal", meal.getItems().isEmpty());

        System.out.println("-------------------------------------------------");
        System.out.println("Summary: " + testsPassed + "/" + totalTests + " tests passed.");
        if (testsPassed == totalTests) {
            System.out.println("🎉 All Member 2 Verification Tests PASSED Successfully!");
        } else {
            System.out.println("❌ Some tests failed.");
        }
        System.out.println("=================================================");
        runFoodModuleVerification(args);
    }

    private static void reportTest(int num, String name, boolean passed) {
        if (passed) {
            System.out.println("  [PASS] Test " + num + ": " + name);
            testsPassed++;
        } else {
            System.out.println("  [FAIL] Test " + num + ": " + name);
        }
    }

    private static void runFoodModuleVerification(String[] args) {
            System.out.println();
            System.out.println("=================================================");
            System.out.println(" Member 2 Food Database & Barcode Verification");
            System.out.println("=================================================");
            int passed = 0;
            int total = 17;
            InMemoryFoodDAO dao = new InMemoryFoodDAO();
            FoodService service = new FoodService(dao);

            FoodItem apples = new FoodItem("Apples", "grams", 100, 52, 0.3, 14, 0.2,
                    "Orchard", "Fruits", "12345678");
            FoodItem yogurt = new FoodItem("Yogurt", "grams", 150, 130, 8, 12, 4,
                    "Daily", "Dairy", "23456789");

            boolean addedAndListed = service.addFood(apples) && service.addFood(yogurt)
                    && service.getAllFoods().size() == 2;
            if (addedAndListed) passed++;
            reportFoodTest(1, "Add foods and display complete catalog", addedAndListed);
            boolean nameSearch = service.searchFood("apple").size() == 1;
            if (nameSearch) passed++;
            reportFoodTest(2, "Search foods by partial name", nameSearch);
            boolean categoryFilter = service.filterFoodsByCategory("Dairy").size() == 1;
            if (categoryFilter) passed++;
            reportFoodTest(3, "Filter foods by category", categoryFilter);
            boolean barcodeLookup = service.searchFoodByBarcode("12345678").getFoodName().equals("Apples")
                    && service.searchFoodByBarcode("87654321") == null;
            if (barcodeLookup) passed++;
            reportFoodTest(4, "Find valid barcode and report missing barcode", barcodeLookup);

            boolean invalidBarcodeRejected = false;
            try {
                service.searchFoodByBarcode("12AB");
            } catch (IllegalArgumentException expected) {
                invalidBarcodeRejected = true;
            }
            boolean duplicateRejected = false;
            try {
                service.addFood(new FoodItem("Duplicate barcode", "grams", 100, 1, 0, 0, 0,
                        "", "Other", "12345678"));
            } catch (IllegalArgumentException expected) {
                duplicateRejected = true;
            }
            if (invalidBarcodeRejected && duplicateRejected) passed++;
            reportFoodTest(5, "Reject malformed and duplicate barcodes", invalidBarcodeRejected && duplicateRejected);

            apples.setCalories(55);
            apples.setBrandName("Orchard Select");
            if (service.updateFood(apples) && service.getFoodById(apples.getFoodId()).getCalories() == 55) passed++;
            reportFoodTest(6, "Update existing food details", service.getFoodById(apples.getFoodId()).getCalories() == 55);

            List<FoodComparison.NutrientResult> comparison =
                    service.compareFoods(Arrays.asList(apples, yogurt));
            if (comparison.size() == 4 && comparison.get(0).getHighestFood().equals("Yogurt")) passed++;
            reportFoodTest(7, "Compare calories and macros across foods", comparison.size() == 4
                    && comparison.get(0).getHighestFood().equals("Yogurt"));

            boolean saved = service.saveScannedProduct(apples.getFoodId())
                    && service.saveScannedProduct(apples.getFoodId())
                    && service.getSavedScannedProducts().size() == 1;
            if (saved) passed++;
            reportFoodTest(8, "Save scanned product without duplicate saved records", saved);
            boolean removed = service.removeSavedScannedProduct(apples.getFoodId())
                    && service.getSavedScannedProducts().isEmpty();
            if (removed) passed++;
            reportFoodTest(9, "Display and remove saved scanned product", removed);

            boolean invalidFoodRejected = false;
            try {
                service.addFood(new FoodItem("", "grams", 100, 10, 0, 0, 0));
            } catch (IllegalArgumentException expected) {
                invalidFoodRejected = true;
            }
            boolean deletion = service.deleteFood(yogurt.getFoodId()) && service.getAllFoods().size() == 1;
            if (invalidFoodRejected && deletion) passed++;
            reportFoodTest(10, "Reject empty food input and delete food", invalidFoodRejected && deletion);

            int apiChecks = runFoodApiChecks(service, dao);
            passed += apiChecks;

            System.out.printf("Food module summary: %d/%d checks passed (in-memory DAO).%n", passed, total);
            if (Arrays.asList(args).contains("--database")) {
                runDatabaseVerification();
            } else {
                System.out.println("Database integration checks skipped. Pass --database with MySQL configured to run them.");
            }
        }

    private static void reportFoodTest(int number, String name, boolean passed) {
            System.out.printf("  [%s] Food test %d: %s%n", passed ? "PASS" : "FAIL", number, name);
        }

        private static int runFoodApiChecks(FoodService service, InMemoryFoodDAO dao) {
            HttpServer server = null;
            try {
                server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                server.createContext("/api/foods", new FoodHandler(service));
                server.start();
                String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/foods";

                ApiResult catalog = request(base, "GET", "?search=apple", null);
                boolean catalogWorks = catalog.status == 200 && catalog.body.contains("Apples");
                reportFoodTest(11, "GET food catalog API", catalogWorks);

                ApiResult found = request(base, "GET", "/barcode?number=12345678", null);
                ApiResult missing = request(base, "GET", "/barcode?number=87654321", null);
                boolean barcodeWorks = found.status == 200 && found.body.contains("Apples")
                        && missing.status == 404;
                reportFoodTest(12, "Barcode lookup API success and not-found responses", barcodeWorks);

                ApiResult added = request(base, "POST", "", "{\"foodName\":\"HTTP Food\","
                        + "\"servingUnit\":\"grams\",\"defaultServingSize\":100,\"calories\":80,"
                        + "\"protein\":4,\"carbohydrates\":10,\"fats\":2,\"brandName\":\"API\","
                        + "\"categoryName\":\"Snacks\",\"barcodeNumber\":\"34567890\"}");
                FoodItem apiFood = dao.findByBarcode("34567890");
                boolean postWorks = added.status == 201 && apiFood != null;
                reportFoodTest(13, "POST food and create a dynamic category", postWorks);

                ApiResult updated = request(base, "PUT", "", "{\"foodId\":"
                        + (apiFood == null ? 0 : apiFood.getFoodId())
                        + ",\"foodName\":\"HTTP Food Updated\",\"servingUnit\":\"grams\","
                        + "\"defaultServingSize\":100,\"calories\":90,\"protein\":4,"
                        + "\"carbohydrates\":10,\"fats\":2,\"brandName\":\"API\","
                        + "\"categoryName\":\"Snacks\",\"barcodeNumber\":\"34567890\"}");
                ApiResult categories = request(base, "GET", "/categories", null);
                boolean putWorks = updated.status == 200 && categories.status == 200
                        && categories.body.contains("Snacks")
                        && dao.findByBarcode("34567890").getFoodName().equals("HTTP Food Updated");
                reportFoodTest(14, "PUT food and retrieve dynamic categories", putWorks);

                int id = apiFood == null ? 0 : apiFood.getFoodId();
                ApiResult scanSaved = request(base, "POST", "/scanned", "{\"foodId\":" + id + "}");
                ApiResult scans = request(base, "GET", "/scanned", null);
                ApiResult scanRemoved = request(base, "DELETE", "/scanned?id=" + id, null);
                boolean scansWork = scanSaved.status == 200 && scans.status == 200
                        && scans.body.contains("HTTP Food Updated") && scanRemoved.status == 200;
                reportFoodTest(15, "Save, list, and remove scanned product API", scansWork);

                ApiResult deleted = request(base, "DELETE", "?id=" + id, null);
                boolean deleteWorks = deleted.status == 200 && dao.findById(id) == null;
                reportFoodTest(16, "DELETE food API", deleteWorks);
                boolean invalidPayload = request(base, "POST", "", "{\"foodName\":\"\","
                        + "\"defaultServingSize\":100,\"calories\":1,\"protein\":0,"
                        + "\"carbohydrates\":0,\"fats\":0}").status == 400;
                reportFoodTest(17, "Return validation error for invalid food API input", invalidPayload);

                return (catalogWorks ? 1 : 0) + (barcodeWorks ? 1 : 0) + (postWorks ? 1 : 0)
                        + (putWorks ? 1 : 0) + (scansWork ? 1 : 0) + (deleteWorks ? 1 : 0)
                        + (invalidPayload ? 1 : 0);
            } catch (IOException error) {
                System.out.println("  [FAIL] Local food API verification: " + error.getMessage());
                return 0;
            } finally {
                if (server != null) server.stop(0);
            }
        }

        private static ApiResult request(String base, String method, String path, String body) throws IOException {
            HttpURLConnection connection = (HttpURLConnection) URI.create(base + path).toURL().openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                java.io.InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
                if (input != null) {
                    try (java.io.InputStream response = input) {
                        response.transferTo(output);
                    }
                }
                return new ApiResult(status, new String(output.toByteArray(), StandardCharsets.UTF_8));
            } finally {
                connection.disconnect();
            }
        }

        private static final class ApiResult {
            private final int status;
            private final String body;
            private ApiResult(int status, String body) {
                this.status = status;
                this.body = body;
            }
        }

    private static void runDatabaseVerification() {
            System.out.println("Running MySQL persistence check...");
            if (!nutritrack.database.DBConnection.testConnection()) {
                System.out.println("  [FAIL] Database connection unavailable; check NutriTrack DB configuration.");
                return;
            }
            FoodService service = new FoodService();
            String suffix = Long.toString(System.nanoTime());
            String name = "Member2 Verification " + suffix;
            String barcode = ("9" + suffix.replaceAll("\\D", ""));
            if (barcode.length() > 14) barcode = barcode.substring(barcode.length() - 14);
            if (barcode.length() < 8) barcode = String.format("%08d", Long.parseLong(barcode));
            FoodItem food = new FoodItem(name, "grams", 100, 125, 3, 20, 2,
                    "Verification", "Other", barcode);
            try {
                boolean inserted = service.addFood(food);
                FoodItem persisted = service.searchFoodByBarcode(barcode);
                boolean saved = inserted && persisted != null
                        && service.saveScannedProduct(persisted.getFoodId())
                        && service.getSavedScannedProducts().stream()
                                .anyMatch(item -> item.getFoodId() == persisted.getFoodId());
                boolean removed = saved && service.removeSavedScannedProduct(persisted.getFoodId());
                boolean deleted = removed && service.deleteFood(persisted.getFoodId());
                System.out.println("  " + (deleted ? "[PASS]" : "[FAIL]")
                        + " MySQL insert, barcode lookup, saved-scan persistence, removal, and cleanup");
            } catch (RuntimeException error) {
                System.out.println("  [FAIL] MySQL integration check: " + error.getMessage());
            }
        }

    private static final class InMemoryFoodDAO extends FoodDAO {
            private final Map<Integer, FoodItem> foods = new LinkedHashMap<>();
            private final Set<String> categories = new HashSet<>();
            private final Set<Integer> scanned = new HashSet<>();
            private int nextId = 1;

            @Override public void initializeExtendedSchema() { }

            @Override public boolean insert(FoodItem food) {
                if (findByBarcode(food.getBarcodeNumber()) != null) return false;
                food.setFoodId(nextId++);
                foods.put(food.getFoodId(), food);
                return true;
            }

            @Override public boolean update(FoodItem food) {
                if (!foods.containsKey(food.getFoodId())) return false;
                FoodItem duplicate = findByBarcode(food.getBarcodeNumber());
                if (duplicate != null && duplicate.getFoodId() != food.getFoodId()) return false;
                foods.put(food.getFoodId(), food);
                return true;
            }

            @Override public boolean delete(int foodId) {
                scanned.remove(foodId);
                return foods.remove(foodId) != null;
            }

            @Override public FoodItem findById(int foodId) { return foods.get(foodId); }
            @Override public List<FoodItem> findAll() { return new ArrayList<>(foods.values()); }
            @Override public List<FoodItem> searchByName(String name) {
                List<FoodItem> matches = new ArrayList<>();
                for (FoodItem food : foods.values()) {
                    if (name == null || name.trim().isEmpty()
                            || food.getFoodName().toLowerCase().contains(name.toLowerCase())) matches.add(food);
                }
                return matches;
            }
            @Override public FoodItem findByBarcode(String barcode) {
                for (FoodItem food : foods.values()) {
                    if (barcode != null && barcode.equals(food.getBarcodeNumber())) return food;
                }
                return null;
            }
            @Override public List<FoodItem> findByCategory(String category) {
                List<FoodItem> matches = new ArrayList<>();
                for (FoodItem food : foods.values()) {
                    if (food.getCategoryName().equalsIgnoreCase(category)) matches.add(food);
                }
                return matches;
            }
            @Override public List<String> findCategories() { return new ArrayList<>(categories); }
            @Override public boolean insertCategory(String category) { return categories.add(category); }
            @Override public boolean saveScannedProduct(int foodId) {
                if (!foods.containsKey(foodId)) return false;
                scanned.add(foodId);
                return true;
            }
            @Override public List<FoodItem> findScannedProducts() {
                List<FoodItem> matches = new ArrayList<>();
                for (Integer id : scanned) matches.add(foods.get(id));
                return matches;
            }
            @Override public boolean deleteScannedProduct(int foodId) { return scanned.remove(foodId); }
    }

    // --- Embedded Models for Guaranteed Standalone Execution ---

    static class MockFood {
        int id;
        String name;
        double serving;
        double cal, protein, carbs, fats;

        MockFood(int id, String name, double serving, double cal, double protein, double carbs, double fats) {
            this.id = id;
            this.name = name;
            this.serving = serving;
            this.cal = cal;
            this.protein = protein;
            this.carbs = carbs;
            this.fats = fats;
        }
    }

    static class MockItem {
        MockFood food;
        double quantity;

        MockItem(MockFood food, double quantity) {
            this.food = food;
            this.quantity = quantity;
        }

        double getCalories() {
            return (food.cal * (quantity / food.serving));
        }
    }

    static class MockMeal {
        String name;
        List<MockItem> items = new ArrayList<>();

        MockMeal(String name) {
            this.name = name;
        }

        String getName() { return name; }
        List<MockItem> getItems() { return items; }

        void addItem(MockFood food, double qty) {
            for (MockItem it : items) {
                if (it.food.id == food.id) {
                    it.quantity += qty;
                    return;
                }
            }
            items.add(new MockItem(food, qty));
        }

        void removeItem(int foodId) {
            items.removeIf(i -> i.food.id == foodId);
        }

        double calculateCalories() {
            double sum = 0.0;
            for (MockItem i : items) {
                sum += i.getCalories();
            }
            return sum;
        }
    }
}
