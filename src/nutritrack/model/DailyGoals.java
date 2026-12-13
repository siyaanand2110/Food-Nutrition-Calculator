package nutritrack.model;

/** Daily nutrition goals scoped to one user. */
public class DailyGoals {
    private final int userId;
    private final double calories, protein, carbohydrates, fats;
    public DailyGoals(int userId, double calories, double protein, double carbohydrates, double fats) {
        if (userId <= 0) throw new IllegalArgumentException("A signed-in user is required.");
        validate(calories, "Calories"); validate(protein, "Protein"); validate(carbohydrates, "Carbohydrates"); validate(fats, "Fats");
        this.userId = userId; this.calories = calories; this.protein = protein; this.carbohydrates = carbohydrates; this.fats = fats;
    }
    private static void validate(double value, String name) { if (!Double.isFinite(value) || value < 0) throw new IllegalArgumentException(name + " goal must be a valid non-negative number."); }
    public int getUserId() { return userId; }
    public double getCalories() { return calories; }
    public double getProtein() { return protein; }
    public double getCarbohydrates() { return carbohydrates; }
    public double getFats() { return fats; }
}
