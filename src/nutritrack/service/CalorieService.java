package nutritrack.service;

import java.time.LocalDate;
import nutritrack.database.NutritionDAO;
import nutritrack.model.DailyGoals;
import nutritrack.model.Nutrition;

/** Coordinates daily totals and persisted calorie/macronutrient goals. */
public class CalorieService {
    private final NutritionDAO dao;
    public CalorieService() { this(new NutritionDAO()); }
    public CalorieService(NutritionDAO dao) { this.dao = dao; }
    public Nutrition getDailyTotals(LocalDate date) { return dao.getDailyNutrition(date == null ? LocalDate.now() : date); }
    public DailyGoals getGoals(int userId) { requireUser(userId); return dao.findGoals(userId); }
    public void saveGoals(DailyGoals goals) { dao.saveGoals(goals); }
    public double remainingCalories(double goal, double consumed) { return new NutritionService().remainingCalories(goal, consumed); }
    private static void requireUser(int id) { if (id <= 0) throw new IllegalArgumentException("A signed-in user is required."); }
}
