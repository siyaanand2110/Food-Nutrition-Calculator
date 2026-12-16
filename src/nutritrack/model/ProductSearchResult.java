package nutritrack.model;

/** A branded product record from Open Food Facts, with source nutrients per 100 g. */
public class ProductSearchResult {
    private final String barcode;
    private final String name;
    private final String brand;
    private final String packageSize;
    private final Double calories;
    private final Double protein;
    private final Double carbohydrates;
    private final Double fats;
    private final Double fiber;
    private final Double sugar;
    private final Double saturatedFat;
    private final Double sodium;
    private final java.util.Map<String, Double> nutrientsPer100ml;
    private final String categoryName;

    public ProductSearchResult(String barcode, String name, String brand, String packageSize,
            Double calories, Double protein, Double carbohydrates, Double fats, Double fiber,
            Double sugar, Double saturatedFat, Double sodium) {
        this(barcode, name, brand, packageSize, calories, protein, carbohydrates, fats, fiber,
                sugar, saturatedFat, sodium, null, null);
    }

    public ProductSearchResult(String barcode, String name, String brand, String packageSize,
            Double calories, Double protein, Double carbohydrates, Double fats, Double fiber,
            Double sugar, Double saturatedFat, Double sodium, java.util.Map<String, Double> nutrientsPer100ml) {
        this(barcode, name, brand, packageSize, calories, protein, carbohydrates, fats, fiber,
                sugar, saturatedFat, sodium, nutrientsPer100ml, null);
    }

    public ProductSearchResult(String barcode, String name, String brand, String packageSize,
            Double calories, Double protein, Double carbohydrates, Double fats, Double fiber,
            Double sugar, Double saturatedFat, Double sodium, java.util.Map<String, Double> nutrientsPer100ml,
            String categoryName) {
        this.barcode = barcode;
        this.name = name;
        this.brand = brand;
        this.packageSize = packageSize;
        this.calories = calories;
        this.protein = protein;
        this.carbohydrates = carbohydrates;
        this.fats = fats;
        this.fiber = fiber;
        this.sugar = sugar;
        this.saturatedFat = saturatedFat;
        this.sodium = sodium;
        this.nutrientsPer100ml = nutrientsPer100ml == null ? java.util.Collections.emptyMap()
                : java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(nutrientsPer100ml));
        this.categoryName = categoryName;
    }

    public String getBarcode() { return barcode; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getPackageSize() { return packageSize; }
    public Double getCalories() { return calories; }
    public Double getProtein() { return protein; }
    public Double getCarbohydrates() { return carbohydrates; }
    public Double getFats() { return fats; }
    public Double getFiber() { return fiber; }
    public Double getSugar() { return sugar; }
    public Double getSaturatedFat() { return saturatedFat; }
    public Double getSodium() { return sodium; }
    public java.util.Map<String, Double> getNutrientsPer100ml() { return nutrientsPer100ml; }
    public String getCategoryName() { return categoryName; }

    public String getDisplayName() {
        String display = name;
        if (packageSize != null && !packageSize.isEmpty()) display += " · " + packageSize;
        if (barcode != null && !barcode.isEmpty()) display += " · " + barcode;
        return display;
    }
}
