package nutritrack.service;

import nutritrack.model.ProductSearchResult;
import nutritrack.utils.SimpleJsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import javax.net.ssl.SSLException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

/** Read-only Open Food Facts lookup for branded products and their label nutrients. */
public class OpenFoodFactsService {
    private static final String SEARCH_URL = "https://world.openfoodfacts.org/cgi/search.pl";
    private static final String PRODUCT_URL = "https://world.openfoodfacts.org/api/v2/product/";
    private final HttpClient client;
    private final URI searchUri;
    private final URI productBaseUri;
    private final ConcurrentHashMap<String, CacheValue<List<ProductSearchResult>>> searchCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CacheValue<ProductSearchResult>> productCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MILLIS = 5 * 60 * 1000L;

    public OpenFoodFactsService() {
        this(URI.create(SEARCH_URL), URI.create(PRODUCT_URL), HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8)).build());
    }

    public OpenFoodFactsService(URI searchUri, URI productBaseUri, HttpClient client) {
        this.searchUri = searchUri;
        this.productBaseUri = productBaseUri;
        this.client = client;
    }

    public List<ProductSearchResult> search(String query) throws IOException, InterruptedException {
        return search(query, null, null);
    }

    public List<ProductSearchResult> search(String query, String category) throws IOException, InterruptedException {
        return search(query, category, null);
    }

    public List<ProductSearchResult> search(String query, String category, String brand)
            throws IOException, InterruptedException {
        String clean = query == null ? "" : query.trim();
        if (clean.isEmpty()) throw new IllegalArgumentException("Enter a food name to search.");
        String requestedBrand = brand == null || "Generic / No Brand".equalsIgnoreCase(brand.trim())
                ? "" : brand.trim();
        String cacheKey = clean.toLowerCase() + "|" + (category == null ? "" : category.trim().toLowerCase())
                + "|" + requestedBrand.toLowerCase();
        CacheValue<List<ProductSearchResult>> cached = searchCache.get(cacheKey);
        if (cached != null && cached.expiresAt > System.currentTimeMillis()) return cached.value;
        String fields = "code,product_name,product_name_en,brands,quantity,categories_tags,nutriments";
        URI uri = URI.create(searchUri + "?search_terms=" + encode(clean)
                + "&search_simple=1&action=process&json=1&page_size=30&fields=" + encode(fields));
        Map<String, Object> root = object(parse(send(uri)));
        List<ProductSearchResult> results = new ArrayList<>();
        List<ProductSearchResult> categoryMatches = new ArrayList<>();
        List<ProductSearchResult> brandMatches = new ArrayList<>();
        Set<String> seenBarcodes = new HashSet<>();
        for (Object item : array(root.get("products"))) {
            ProductSearchResult product = parseProduct(object(item));
            if (product == null || product.getBarcode() == null || product.getBarcode().trim().isEmpty()) continue;
            if (!isRelevantMatch(clean, product.getName())) continue;
            if (!seenBarcodes.add(product.getBarcode())) continue;
            results.add(product);
            if (category == null || category.trim().isEmpty()
                    || category.equalsIgnoreCase(product.getCategoryName())) categoryMatches.add(product);
            if (requestedBrand.isEmpty() || (product.getBrand() != null
                    && product.getBrand().toLowerCase(Locale.ROOT).contains(requestedBrand.toLowerCase(Locale.ROOT)))) {
                brandMatches.add(product);
            }
        }
        List<ProductSearchResult> filtered = results;
        if (!requestedBrand.isEmpty() && !brandMatches.isEmpty()) filtered = brandMatches;
        if (category != null && !category.trim().isEmpty()) {
            List<ProductSearchResult> intersection = new ArrayList<>();
            for (ProductSearchResult item : filtered) {
                if (category.equalsIgnoreCase(item.getCategoryName())) intersection.add(item);
            }
            if (!intersection.isEmpty()) filtered = intersection;
            else if (filtered == results && !categoryMatches.isEmpty()) filtered = categoryMatches;
        }
        List<ProductSearchResult> result = Collections.unmodifiableList(new ArrayList<>(filtered));
        searchCache.put(cacheKey, new CacheValue<>(result));
        return result;
    }

    /** Reject unrelated fuzzy search hits using general token overlap, not food-specific rules. */
    private static boolean isRelevantMatch(String query, String productName) {
        Set<String> wanted = tokens(query);
        if (wanted.isEmpty()) return true;
        Set<String> found = tokens(productName);
        long overlap = wanted.stream().filter(found::contains).count();
        return overlap > 0 && ((double) overlap / wanted.size()) >= 0.34;
    }

    private static Set<String> tokens(String text) {
        Set<String> result = new HashSet<>();
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ");
        for (String token : Arrays.asList(normalized.split("\\s+"))) {
            if (token.length() >= 3 && !Set.of("and", "the", "with", "for", "from", "raw", "cooked").contains(token)) {
                result.add(token.length() >= 4 && token.endsWith("s") ? token.substring(0, token.length() - 1) : token);
            }
        }
        return result;
    }

    public ProductSearchResult getByBarcode(String barcode) throws IOException, InterruptedException {
        if (barcode == null || !barcode.trim().matches("\\d{8,14}")) {
            throw new IllegalArgumentException("Choose a product with a valid barcode.");
        }
        String key = barcode.trim();
        CacheValue<ProductSearchResult> cached = productCache.get(key);
        if (cached != null && cached.expiresAt > System.currentTimeMillis()) return cached.value;
        String fields = "code,product_name,product_name_en,brands,quantity,categories_tags,nutriments";
        URI uri = URI.create(productBaseUri + encode(barcode.trim()) + ".json?fields=" + encode(fields));
        Map<String, Object> root = object(parse(send(uri)));
        if (!(root.get("status") instanceof Number) || ((Number) root.get("status")).intValue() != 1) {
            return null;
        }
        ProductSearchResult result = parseProduct(object(root.get("product")));
        if (result != null) productCache.put(key, new CacheValue<>(result));
        return result;
    }

    private String send(URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(12))
                .header("User-Agent", "NutriTrack/1.0 (food nutrition lookup)")
                .header("Accept", "application/json").GET().build();
        for (int attempt = 0; ; attempt++) {
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status >= 200 && status < 300) return response.body();
                if (isTemporaryStatus(status) && attempt < 2) {
                    Thread.sleep(250L * (attempt + 1));
                    continue;
                }
                throw new IOException("Open Food Facts is temporarily unavailable (HTTP " + status + ").");
            } catch (IOException error) {
                if (hasPermissionDeniedCause(error)) {
                    throw new IOException("NutriTrack cannot open an outbound HTTPS connection to Open Food Facts. Allow the Java desktop app outbound access on TCP port 443, or use an unrestricted network.", error);
                }
                if (isHttpStatusError(error)) {
                    throw new IOException(error.getMessage(), error);
                }
                if (attempt >= 2) {
                    throw new IOException(connectionHelp(error), error);
                }
                Thread.sleep(250L * (attempt + 1));
            }
        }
    }

    private static String connectionHelp(IOException error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof UnknownHostException) {
                return "Open Food Facts hostname could not be found. Check this computer's internet connection or DNS settings.";
            }
            if (cause instanceof HttpConnectTimeoutException || cause instanceof HttpTimeoutException
                    || cause instanceof java.net.SocketTimeoutException) {
                return "Open Food Facts did not respond in time. Check this computer's internet connection and try again.";
            }
            if (cause instanceof ConnectException) {
                return "Connection to Open Food Facts was refused or blocked. Check firewall or network access for NutriTrack (HTTPS/TCP 443).";
            }
            if (cause instanceof SSLException) {
                return "Secure connection to Open Food Facts failed. Check the computer's date/time and network security software.";
            }
        }
        return "Could not reach Open Food Facts. Check this computer's internet connection and try again.";
    }

    private static boolean isTemporaryStatus(int status) {
        return status == 429 || status == 502 || status == 503 || status == 504;
    }

    private static boolean isHttpStatusError(IOException error) {
        String message = error.getMessage();
        return message != null && message.startsWith("Open Food Facts is temporarily unavailable");
    }

    private static boolean hasPermissionDeniedCause(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message != null && (message.toLowerCase().contains("permission denied")
                    || message.toLowerCase().contains("access is denied"))) return true;
        }
        return false;
    }

    private ProductSearchResult parseProduct(Map<String, Object> product) {
        String code = string(product.get("code"));
        String name = firstString(product, "product_name", "product_name_en");
        if (code == null || !code.matches("\\d{8,14}") || name == null || name.trim().isEmpty()) return null;
        Map<String, Object> nutrients = objectOrEmpty(product.get("nutriments"));
        Double sodiumValue = number(nutrients.get("sodium_100g"));
        String sodiumUnit = string(nutrients.get("sodium_unit"));
        Double sodiumMg = sodiumValue == null ? null
                : ("mg".equalsIgnoreCase(sodiumUnit) ? sodiumValue : sodiumValue * 1000.0);
        Double calories = number(nutrients.get("energy-kcal_100g"));
        if (calories == null) {
            Double kilojoules = number(nutrients.get("energy-kj_100g"));
            if (kilojoules != null) calories = kilojoules / 4.184;
        }
        java.util.Map<String, Double> per100ml = new java.util.LinkedHashMap<>();
        put(per100ml, "calories", number(nutrients.get("energy-kcal_100ml")));
        if (!per100ml.containsKey("calories")) {
            Double kj = number(nutrients.get("energy-kj_100ml"));
            if (kj != null) put(per100ml, "calories", kj / 4.184);
        }
        put(per100ml, "protein", number(nutrients.get("proteins_100ml")));
        put(per100ml, "carbohydrates", number(nutrients.get("carbohydrates_100ml")));
        put(per100ml, "fats", number(nutrients.get("fat_100ml")));
        put(per100ml, "fiber", number(nutrients.get("fiber_100ml")));
        put(per100ml, "sugar", number(nutrients.get("sugars_100ml")));
        put(per100ml, "saturatedFat", number(nutrients.get("saturated-fat_100ml")));
        Double sodiumMl = number(nutrients.get("sodium_100ml"));
        if (sodiumMl != null) put(per100ml, "sodium", "mg".equalsIgnoreCase(string(nutrients.get("sodium_unit"))) ? sodiumMl : sodiumMl * 1000.0);
        return new ProductSearchResult(code, name.trim(), clean(string(product.get("brands"))),
                clean(string(product.get("quantity"))), calories,
                number(nutrients.get("proteins_100g")), number(nutrients.get("carbohydrates_100g")),
                number(nutrients.get("fat_100g")), number(nutrients.get("fiber_100g")),
                number(nutrients.get("sugars_100g")), number(nutrients.get("saturated-fat_100g")),
                sodiumMg, per100ml, categoryName(array(product.get("categories_tags")), name));
    }

    private static String categoryName(List<Object> tags, String productName) {
        String joined = tags.toString().toLowerCase();
        // Category is derived from the product database taxonomy, never guessed
        // from a list of food names. Specific taxonomy tags outrank broad tags.
        if (joined.contains("cereal") || joined.contains("grain") || joined.contains("pasta")
                || joined.contains("noodle") || joined.contains("flour")) return "Grains";
        if (joined.contains("dair") || joined.contains("milk") || joined.contains("cheese")
                || joined.contains("yogurt") || joined.contains("yoghurt")) return "Dairy";
        if (joined.contains("fruit")) return "Fruits";
        if (joined.contains("vegetable")) return "Vegetables";
        if (joined.contains("meat") || joined.contains("fish")) return "Meat";
        for (Object value : tags) {
            String tag = String.valueOf(value).toLowerCase();
            if (tag.contains("snack")) return "Snacks";
            if (tag.contains("dair")) return "Dairy";
            if (tag.contains("beverage") || tag.contains("drink")) return "Beverages";
            if (tag.contains("fruit")) return "Fruits";
            if (tag.contains("vegetable")) return "Vegetables";
            if (tag.contains("cereal") || tag.contains("grain") || tag.contains("pasta")) return "Grains";
            if (tag.contains("bakery") || tag.contains("bread")) return "Bakery";
            if (tag.contains("meat") || tag.contains("fish")) return "Meat";
            if (tag.contains("protein") || tag.contains("legume")) return "Protein Foods";
        }
        if (joined.contains("bread") || joined.contains("cake") || joined.contains("pastry") || joined.contains("bakery")) return "Bakery";
        if (joined.contains("juice") || joined.contains("drink") || joined.contains("water")) return "Beverages";
        return "Other";
    }

    private static void put(java.util.Map<String, Double> values, String key, Double value) {
        if (value != null) values.put(key, value);
    }

    private static final class CacheValue<T> {
        private final T value;
        private final long expiresAt = System.currentTimeMillis() + CACHE_TTL_MILLIS;
        private CacheValue(T value) { this.value = value; }
    }

    private Object parse(String json) throws IOException {
        try { return SimpleJsonParser.parse(json); }
        catch (RuntimeException e) { throw new IOException("Open Food Facts returned unreadable data.", e); }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value) throws IOException {
        if (value instanceof Map) return (Map<String, Object>) value;
        throw new IOException("Open Food Facts returned an unexpected response.");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objectOrEmpty(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> array(Object value) {
        return value instanceof List ? (List<Object>) value : Collections.emptyList();
    }

    private static String firstString(Map<String, Object> object, String... keys) {
        for (String key : keys) {
            String value = string(object.get(key));
            if (value != null && !value.trim().isEmpty()) return value;
        }
        return null;
    }

    private static String clean(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private static String string(Object value) { return value == null ? null : String.valueOf(value); }

    private static Double number(Object value) {
        if (value instanceof Number) {
            double result = ((Number) value).doubleValue();
            if (Double.isFinite(result) && result >= 0) return result;
        }
        return null;
    }
}
