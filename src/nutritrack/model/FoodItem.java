package nutritrack.model;

import java.util.Objects;

/**
 * Represents a single food item in the catalog with its base nutritional profile
 * calibrated per standard serving size.
 *
 * Owned and maintained by: Member 1 (Food Management)
 */
public class FoodItem {
    private int foodId;
    private String foodName;
    private String servingUnit;
    private double defaultServingSize;
    private double calories;
    private double protein;
    private double carbohydrates;
    private double fats;
    private String brandName;
    private String categoryName;
    private String barcodeNumber;
    private String internalBarcode;
    private String barcodeType;
    private String nutritionSource;
    private Double fiber;
    private Double sugar;
    private Double saturatedFat;
    private Double sodium;

    /**
     * Default constructor initializing default values.
     */
    public FoodItem() {
        this.foodId = 0;
        this.foodName = "";
        this.servingUnit = "grams";
        this.defaultServingSize = 100.0;
        this.calories = 0.0;
        this.protein = 0.0;
        this.carbohydrates = 0.0;
        this.fats = 0.0;
        this.brandName = "";
        this.categoryName = "Other";
        this.barcodeNumber = null;
        this.internalBarcode = null;
        this.barcodeType = "INTERNAL_CODE_128";
        this.nutritionSource = "MANUAL";
    }

    /**
     * Constructor for existing records retrieved from the database (includes foodId).
     */
    public FoodItem(int foodId, String foodName, String servingUnit, double defaultServingSize,
                    double calories, double protein, double carbohydrates, double fats) {
        setFoodId(foodId);
        setFoodName(foodName);
        setServingUnit(servingUnit);
        setDefaultServingSize(defaultServingSize);
        setCalories(calories);
        setProtein(protein);
        setCarbohydrates(carbohydrates);
        setFats(fats);
    }

    public FoodItem(int foodId, String foodName, String servingUnit, double defaultServingSize,
                    double calories, double protein, double carbohydrates, double fats,
                    String brandName, String categoryName, String barcodeNumber) {
        this(foodId, foodName, servingUnit, defaultServingSize, calories, protein, carbohydrates, fats,
                brandName, categoryName, barcodeNumber, null, null, null, null);
    }

    public FoodItem(int foodId, String foodName, String servingUnit, double defaultServingSize,
                    double calories, double protein, double carbohydrates, double fats,
                    String brandName, String categoryName, String barcodeNumber,
                    Double fiber, Double sugar, Double saturatedFat, Double sodium) {
        this(foodId, foodName, servingUnit, defaultServingSize, calories, protein, carbohydrates, fats);
        setBrandName(brandName);
        setCategoryName(categoryName);
        setBarcodeNumber(barcodeNumber);
        setFiber(fiber);
        setSugar(sugar);
        setSaturatedFat(saturatedFat);
        setSodium(sodium);
    }

    /**
     * Constructor for newly created records before database insertion (foodId omitted/0).
     */
    public FoodItem(String foodName, String servingUnit, double defaultServingSize,
                    double calories, double protein, double carbohydrates, double fats) {
        this(0, foodName, servingUnit, defaultServingSize, calories, protein, carbohydrates, fats);
    }

    public FoodItem(String foodName, String servingUnit, double defaultServingSize,
                    double calories, double protein, double carbohydrates, double fats,
                    String brandName, String categoryName, String barcodeNumber) {
        this(0, foodName, servingUnit, defaultServingSize, calories, protein, carbohydrates, fats,
                brandName, categoryName, barcodeNumber);
    }

    // --- Getters and Setters with Validation ---

    public int getFoodId() {
        return foodId;
    }

    public void setFoodId(int foodId) {
        this.foodId = foodId;
    }

    public String getFoodName() {
        return foodName;
    }

    public void setFoodName(String foodName) {
        if (foodName == null || foodName.trim().isEmpty()) {
            throw new IllegalArgumentException("Food name cannot be empty.");
        }
        String value = foodName.trim();
        if (value.length() > 100) {
            throw new IllegalArgumentException("Food name cannot exceed 100 characters.");
        }
        this.foodName = value;
    }

    public String getServingUnit() {
        return servingUnit;
    }

    public void setServingUnit(String servingUnit) {
        if (servingUnit == null || servingUnit.trim().isEmpty()) {
            this.servingUnit = "grams";
        } else {
            String value = servingUnit.trim();
            if (value.length() > 30) {
                throw new IllegalArgumentException("Serving unit cannot exceed 30 characters.");
            }
            this.servingUnit = value;
        }
    }

    public double getDefaultServingSize() {
        return defaultServingSize;
    }

    public void setDefaultServingSize(double defaultServingSize) {
        if (!Double.isFinite(defaultServingSize) || defaultServingSize <= 0) {
            throw new IllegalArgumentException("Default serving size must be greater than zero.");
        }
        this.defaultServingSize = defaultServingSize;
    }

    public double getCalories() {
        return calories;
    }

    public void setCalories(double calories) {
        if (!Double.isFinite(calories) || calories < 0) {
            throw new IllegalArgumentException("Calories cannot be negative.");
        }
        this.calories = calories;
    }

    public double getProtein() {
        return protein;
    }

    public void setProtein(double protein) {
        if (!Double.isFinite(protein) || protein < 0) {
            throw new IllegalArgumentException("Protein cannot be negative.");
        }
        this.protein = protein;
    }

    public double getCarbohydrates() {
        return carbohydrates;
    }

    public void setCarbohydrates(double carbohydrates) {
        if (!Double.isFinite(carbohydrates) || carbohydrates < 0) {
            throw new IllegalArgumentException("Carbohydrates cannot be negative.");
        }
        this.carbohydrates = carbohydrates;
    }

    public double getFats() {
        return fats;
    }

    public void setFats(double fats) {
        if (!Double.isFinite(fats) || fats < 0) {
            throw new IllegalArgumentException("Fats cannot be negative.");
        }
        this.fats = fats;
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        if (brandName != null && brandName.trim().length() > 100) {
            throw new IllegalArgumentException("Brand name cannot exceed 100 characters.");
        }
        this.brandName = brandName == null ? "" : brandName.trim();
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        String value = categoryName == null || categoryName.trim().isEmpty()
                ? "Other" : categoryName.trim();
        if (value.length() > 80) {
            throw new IllegalArgumentException("Category cannot exceed 80 characters.");
        }
        this.categoryName = value;
    }

    public String getBarcodeNumber() {
        return barcodeNumber;
    }

    public String getInternalBarcode() { return internalBarcode; }
    public void setInternalBarcode(String value) {
        String clean = value == null ? "" : value.trim();
        if (!clean.isEmpty() && !clean.matches("NT-[A-Za-z0-9-]{8,40}")) {
            throw new IllegalArgumentException("Internal barcode has an invalid format.");
        }
        this.internalBarcode = clean.isEmpty() ? null : clean;
    }
    public String getBarcodeType() { return barcodeType; }
    public void setBarcodeType(String value) {
        this.barcodeType = value == null || value.trim().isEmpty()
                ? (barcodeNumber == null ? "INTERNAL_CODE_128" : "EAN_UPC") : value.trim();
    }
    public String getNutritionSource() { return nutritionSource; }
    public void setNutritionSource(String value) {
        this.nutritionSource = value == null || value.trim().isEmpty() ? "UNKNOWN" : value.trim();
    }

    public void setBarcodeNumber(String barcodeNumber) {
        String value = barcodeNumber == null ? "" : barcodeNumber.trim();
        if (!value.isEmpty() && !value.matches("\\d{8,14}")) {
            throw new IllegalArgumentException("Barcode must contain 8 to 14 digits.");
        }
        this.barcodeNumber = value.isEmpty() ? null : value;
        if (this.barcodeNumber != null && "INTERNAL_CODE_128".equals(barcodeType)) barcodeType = "EAN_UPC";
    }

    public Double getFiber() { return fiber; }
    public void setFiber(Double value) { this.fiber = validOptionalNutrient(value, "Fiber"); }
    public Double getSugar() { return sugar; }
    public void setSugar(Double value) { this.sugar = validOptionalNutrient(value, "Sugar"); }
    public Double getSaturatedFat() { return saturatedFat; }
    public void setSaturatedFat(Double value) { this.saturatedFat = validOptionalNutrient(value, "Saturated fat"); }
    public Double getSodium() { return sodium; }
    public void setSodium(Double value) { this.sodium = validOptionalNutrient(value, "Sodium"); }

    private Double validOptionalNutrient(Double value, String label) {
        if (value != null && (!Double.isFinite(value) || value < 0)) {
            throw new IllegalArgumentException(label + " cannot be negative.");
        }
        return value;
    }

    @Override
    public String toString() {
        // Formatted for Swing JComboBox dropdown representation
        return String.format("%s (%.0f %s - %.0f kcal)", foodName, defaultServingSize, servingUnit, calories);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FoodItem foodItem = (FoodItem) o;
        return foodId == foodItem.foodId && Objects.equals(foodName, foodItem.foodName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(foodId, foodName);
    }
}
