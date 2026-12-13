package nutritrack.model;

import java.time.LocalDate;

/** One date's aggregated nutrition, used by analytics and reports. */
public class DailyNutrition {
    private final LocalDate date;
    private final Nutrition nutrition;
    public DailyNutrition(LocalDate date, Nutrition nutrition) {
        if (date == null || nutrition == null) throw new IllegalArgumentException("Date and nutrition are required.");
        this.date = date; this.nutrition = nutrition;
    }
    public LocalDate getDate() { return date; }
    public Nutrition getNutrition() { return nutrition; }
}
