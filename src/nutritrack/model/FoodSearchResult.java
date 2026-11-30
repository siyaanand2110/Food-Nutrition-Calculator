package nutritrack.model;

/** A USDA FoodData Central search match and its optional nutrient details. */
public class FoodSearchResult {
    private final String fdcId;
    private final String description;
    private final String dataType;
    private final String brandOwner;
    private final Double servingSize;
    private final String servingUnit;
    private final Double calories;
    private final Double protein;
    private final Double carbohydrates;
    private final Double fats;

    public FoodSearchResult(String fdcId, String description, String dataType, String brandOwner,
            Double servingSize, String servingUnit, Double calories, Double protein,
            Double carbohydrates, Double fats) {
        this.fdcId = fdcId;
        this.description = description;
        this.dataType = dataType;
        this.brandOwner = brandOwner;
        this.servingSize = servingSize;
        this.servingUnit = servingUnit;
        this.calories = calories;
        this.protein = protein;
        this.carbohydrates = carbohydrates;
        this.fats = fats;
    }

    public String getFdcId() { return fdcId; }
    public String getDescription() { return description; }
    public String getDataType() { return dataType; }
    public String getBrandOwner() { return brandOwner; }
    public Double getServingSize() { return servingSize; }
    public String getServingUnit() { return servingUnit; }
    public Double getCalories() { return calories; }
    public Double getProtein() { return protein; }
    public Double getCarbohydrates() { return carbohydrates; }
    public Double getFats() { return fats; }

    public String getDisplayName() {
        String label = description == null ? "Food item" : description;
        if (brandOwner != null && !brandOwner.trim().isEmpty()) label += " — " + brandOwner;
        if (dataType != null && !dataType.trim().isEmpty()) label += " (" + dataType + ")";
        return label;
    }
}
