package nutritrack.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Nutrient extrema for a selection of two or more catalog foods. */
public final class FoodComparison {
    private FoodComparison() { }

    public static List<NutrientResult> compare(List<FoodItem> foods) {
        if (foods == null || foods.size() < 2) {
            throw new IllegalArgumentException("Select at least two foods to compare.");
        }
        for (FoodItem food : foods) {
            if (food == null) throw new IllegalArgumentException("Compared foods cannot be null.");
        }

        List<NutrientResult> results = new ArrayList<>();
        results.add(extremes(foods, "Calories", FoodItem::getCalories));
        results.add(extremes(foods, "Protein", FoodItem::getProtein));
        results.add(extremes(foods, "Carbohydrates", FoodItem::getCarbohydrates));
        results.add(extremes(foods, "Fat", FoodItem::getFats));
        return Collections.unmodifiableList(results);
    }

    private static NutrientResult extremes(List<FoodItem> foods, String name,
                                           java.util.function.ToDoubleFunction<FoodItem> value) {
        FoodItem lowest = foods.get(0);
        FoodItem highest = foods.get(0);
        for (FoodItem food : foods) {
            if (value.applyAsDouble(food) < value.applyAsDouble(lowest)) lowest = food;
            if (value.applyAsDouble(food) > value.applyAsDouble(highest)) highest = food;
        }
        return new NutrientResult(name, lowest.getFoodName(), value.applyAsDouble(lowest),
                highest.getFoodName(), value.applyAsDouble(highest));
    }

    public static final class NutrientResult {
        private final String nutrient;
        private final String lowestFood;
        private final double lowestValue;
        private final String highestFood;
        private final double highestValue;

        private NutrientResult(String nutrient, String lowestFood, double lowestValue,
                               String highestFood, double highestValue) {
            this.nutrient = nutrient;
            this.lowestFood = lowestFood;
            this.lowestValue = lowestValue;
            this.highestFood = highestFood;
            this.highestValue = highestValue;
        }

        public String getNutrient() { return nutrient; }
        public String getLowestFood() { return lowestFood; }
        public double getLowestValue() { return lowestValue; }
        public String getHighestFood() { return highestFood; }
        public double getHighestValue() { return highestValue; }
    }
}
