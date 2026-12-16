package nutritrack.model;

/** A USDA FoodData Central search match and its optional nutrient details. */
public class FoodSearchResult {
    private final String fdcId;
    private final String description;
    private final String dataType;
    private final String brandOwner;
    private final String brandName;
    private final String barcodeNumber;
    private final Double servingSize;
    private final String servingUnit;
    private final Double calories;
    private final Double protein;
    private final Double carbohydrates;
    private final Double fats;
    private final Double fiber;
    private final Double sugar;
    private final Double saturatedFat;
    private final Double sodium;
    private final Double referenceWeightGrams;
    private final Double gramsPerMl;
    private final Double gramsPerPiece;

    public FoodSearchResult(String fdcId, String description, String dataType, String brandOwner,
            Double servingSize, String servingUnit, Double calories, Double protein,
            Double carbohydrates, Double fats) {
        this(fdcId, description, dataType, brandOwner, brandOwner, null, servingSize,
                servingUnit, calories, protein, carbohydrates, fats);
    }

    public FoodSearchResult(String fdcId, String description, String dataType, String brandOwner,
            String brandName, String barcodeNumber, Double servingSize, String servingUnit,
            Double calories, Double protein, Double carbohydrates, Double fats) {
        this(fdcId, description, dataType, brandOwner, brandName, barcodeNumber, servingSize,
                servingUnit, calories, protein, carbohydrates, fats, null, null, null, null);
    }

    public FoodSearchResult(String fdcId, String description, String dataType, String brandOwner,
            String brandName, String barcodeNumber, Double servingSize, String servingUnit,
            Double calories, Double protein, Double carbohydrates, Double fats, Double fiber,
            Double sugar, Double saturatedFat, Double sodium) {
        this(fdcId, description, dataType, brandOwner, brandName, barcodeNumber, servingSize, servingUnit,
                calories, protein, carbohydrates, fats, fiber, sugar, saturatedFat, sodium, null, null, null);
    }

    public FoodSearchResult(String fdcId, String description, String dataType, String brandOwner,
            String brandName, String barcodeNumber, Double servingSize, String servingUnit,
            Double calories, Double protein, Double carbohydrates, Double fats, Double fiber,
            Double sugar, Double saturatedFat, Double sodium, Double referenceWeightGrams,
            Double gramsPerMl, Double gramsPerPiece) {
        this.fdcId = fdcId;
        this.description = description;
        this.dataType = dataType;
        this.brandOwner = brandOwner;
        this.brandName = brandName;
        this.barcodeNumber = barcodeNumber;
        this.servingSize = servingSize;
        this.servingUnit = servingUnit;
        this.calories = calories;
        this.protein = protein;
        this.carbohydrates = carbohydrates;
        this.fats = fats;
        this.fiber = fiber;
        this.sugar = sugar;
        this.saturatedFat = saturatedFat;
        this.sodium = sodium;
        this.referenceWeightGrams = referenceWeightGrams;
        this.gramsPerMl = gramsPerMl;
        this.gramsPerPiece = gramsPerPiece;
    }

    public String getFdcId() { return fdcId; }
    public String getDescription() { return description; }
    public String getDataType() { return dataType; }
    public String getBrandOwner() { return brandOwner; }
    public String getBrandName() { return brandName; }
    public String getBarcodeNumber() { return barcodeNumber; }
    public Double getServingSize() { return servingSize; }
    public String getServingUnit() { return servingUnit; }
    public Double getCalories() { return calories; }
    public Double getProtein() { return protein; }
    public Double getCarbohydrates() { return carbohydrates; }
    public Double getFats() { return fats; }
    public Double getFiber() { return fiber; }
    public Double getSugar() { return sugar; }
    public Double getSaturatedFat() { return saturatedFat; }
    public Double getSodium() { return sodium; }
    public Double getReferenceWeightGrams() { return referenceWeightGrams; }
    public Double getGramsPerMl() { return gramsPerMl; }
    public Double getGramsPerPiece() { return gramsPerPiece; }

    public String getDisplayName() {
        String label = description == null ? "Food item" : description;
        if (brandOwner != null && !brandOwner.trim().isEmpty()) label += " — " + brandOwner;
        if (brandName != null && !brandName.trim().isEmpty()
                && (brandOwner == null || !brandName.trim().equalsIgnoreCase(brandOwner.trim()))) {
            label += " — " + brandName;
        }
        if (dataType != null && !dataType.trim().isEmpty()) label += " (" + dataType + ")";
        return label;
    }
}
