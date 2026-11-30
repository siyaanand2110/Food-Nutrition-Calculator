package nutritrack.service;

import java.util.List;
import nutritrack.model.FoodItem;

/** Compares two catalog foods using their persisted per-serving nutrition. */
public class FoodComparisonService {
    private final FoodService foods;
    public FoodComparisonService() { this(new FoodService()); }
    public FoodComparisonService(FoodService foods) { this.foods=foods; }
    public List<FoodItem> getFoods() { return foods.getAllFoods(); }
    public double[] difference(FoodItem first,FoodItem second) {
        if(first==null||second==null)throw new IllegalArgumentException("Choose two foods to compare.");
        return new double[]{first.getCalories()-second.getCalories(),first.getProtein()-second.getProtein(),first.getCarbohydrates()-second.getCarbohydrates(),first.getFats()-second.getFats()};
    }
}
