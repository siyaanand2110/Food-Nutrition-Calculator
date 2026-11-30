package nutritrack.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import nutritrack.database.NutritionDAO;
import nutritrack.model.DailyNutrition;
import nutritrack.model.Nutrition;

/** Date-range summaries; all queries reuse the existing meals/meal_items values. */
public class NutritionAnalyticsService {
    private final NutritionDAO dao;
    public NutritionAnalyticsService() { this(new NutritionDAO()); }
    public NutritionAnalyticsService(NutritionDAO dao) { this.dao=dao; }
    public Nutrition daily(LocalDate date) { return dao.getDailyNutrition(date); }
    public List<DailyNutrition> dateWise(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) throw new IllegalArgumentException("Choose a valid date range.");
        return dao.getDailySummaries(from,to);
    }
    /** Calendar-day mean (zero-intake dates count as zero). */
    public double weeklyAverageCalories(LocalDate weekStart) {
        if (weekStart == null) throw new IllegalArgumentException("Week start is required.");
        LocalDate start=weekStart.with(java.time.DayOfWeek.MONDAY);
        return dao.getNutritionBetween(start,start.plusDays(6)).getTotalCalories()/7.0;
    }
    public Nutrition monthly(YearMonth month) {
        if (month == null) throw new IllegalArgumentException("Month is required.");
        LocalDate start=month.atDay(1); return dao.getNutritionBetween(start,month.atEndOfMonth());
    }
    public Nutrition currentWeek(LocalDate referenceDate) { LocalDate start=referenceDate.with(java.time.DayOfWeek.MONDAY); return dao.getNutritionBetween(start,start.plusDays(6)); }
    public Nutrition previousWeek(LocalDate referenceDate) { LocalDate start=referenceDate.with(java.time.DayOfWeek.MONDAY).minusWeeks(1); return dao.getNutritionBetween(start,start.plusDays(6)); }
}
