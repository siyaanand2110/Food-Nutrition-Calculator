package nutritrack.model;

import java.time.LocalDate;

/** Nutrition totals for one reporting period. */
public class NutritionReport {
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final int mealCount;
    private final double calories;
    private final double protein;
    private final double carbs;
    private final double fats;

    public NutritionReport(LocalDate startDate, LocalDate endDate, int mealCount,
                           double calories, double protein, double carbs, double fats) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.mealCount = mealCount;
        this.calories = calories;
        this.protein = protein;
        this.carbs = carbs;
        this.fats = fats;
    }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getMealCount() { return mealCount; }
    public double getCalories() { return calories; }
    public double getProtein() { return protein; }
    public double getCarbs() { return carbs; }
    public double getFats() { return fats; }
}
