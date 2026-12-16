package nutritrack.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nutritrack.model.FoodItem;
import nutritrack.model.DailyGoals;
import nutritrack.model.Meal;
import nutritrack.model.Nutrition;

/** Nutrition calculations shared by the desktop and web application modules. */
public class NutritionService {
    /** Validates and calculates nutrition for a quantity in the food's serving unit. */
    public Nutrition calculate(FoodItem food, double quantity) {
        if (food == null) throw new IllegalArgumentException("Select a food item.");
        if (!Double.isFinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be a positive number.");
        }
        return Nutrition.scale(food, quantity);
    }

    /** Compatibility name used by the original Member 3 verification runner. */
    public Nutrition calculatePortionNutrition(FoodItem food, double quantity) {
        return calculate(food, quantity);
    }

    public Nutrition calculateMealNutrition(Meal meal) {
        return meal == null ? new Nutrition() : meal.calculateTotalNutrition();
    }

    public Nutrition calculateDailyNutrition(List<Meal> meals) {
        Nutrition total = new Nutrition();
        if (meals == null) return total;
        for (Meal meal : meals) {
            if (meal != null) total = total.add(meal.calculateTotalNutrition());
        }
        return total;
    }

    public Nutrition calculateDailyTotal(List<Nutrition> mealNutritions) {
        Nutrition total = new Nutrition();
        if (mealNutritions != null) {
            for (Nutrition nutrition : mealNutritions) total = total.add(nutrition);
        }
        return total;
    }

    /** Returns macro calories as percentages of total calories using the 4-4-9 rule. */
    public Map<String, Double> calculateMacronutrientPercentages(Nutrition nutrition) {
        Map<String, Double> result = new HashMap<>();
        double calories = nutrition == null ? 0 : nutrition.getTotalCalories();
        if (calories <= 0) {
            result.put("PROTEIN_PCT", 0.0);
            result.put("CARBS_PCT", 0.0);
            result.put("FATS_PCT", 0.0);
            return result;
        }
        result.put("PROTEIN_PCT", round(nutrition.getTotalProtein() * 4.0 / calories * 100.0));
        result.put("CARBS_PCT", round(nutrition.getTotalCarbs() * 4.0 / calories * 100.0));
        result.put("FATS_PCT", round(nutrition.getTotalFats() * 9.0 / calories * 100.0));
        return result;
    }

    public double remainingCalories(double goal, double consumed) {
        if (!Double.isFinite(goal) || goal < 0 || !Double.isFinite(consumed) || consumed < 0) {
            throw new IllegalArgumentException("Calories must be valid non-negative numbers.");
        }
        return Math.max(0, goal - consumed);
    }

    /** Returns non-negative calories and macro amounts remaining against saved goals. */
    public Nutrition remainingTargets(DailyGoals goals, Nutrition consumed) {
        if (goals == null) throw new IllegalArgumentException("Nutrition goals are required.");
        Nutrition actual = consumed == null ? new Nutrition() : consumed;
        return new Nutrition(
                remainingCalories(goals.getCalories(), actual.getTotalCalories()),
                Math.max(0, goals.getProtein() - actual.getTotalProtein()),
                Math.max(0, goals.getCarbohydrates() - actual.getTotalCarbs()),
                Math.max(0, goals.getFats() - actual.getTotalFats()));
    }

    private static double round(double value) { return Math.round(value * 10.0) / 10.0; }
}
