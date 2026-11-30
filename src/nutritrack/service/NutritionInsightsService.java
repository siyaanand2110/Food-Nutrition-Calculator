package nutritrack.service;

import java.util.ArrayList;
import java.util.List;
import nutritrack.model.DailyGoals;
import nutritrack.model.Nutrition;

/** Produces rule-based, non-diagnostic notes from recorded intake and configured goals. */
public class NutritionInsightsService {
    public List<String> analyze(Nutrition totals, DailyGoals goals, List<String> mealEntries) {
        return analyze(totals,goals,mealEntries,false);
    }
    public List<String> analyze(Nutrition totals, DailyGoals goals, List<String> mealEntries, boolean recordsBelongToCurrentUser) {
        if (totals == null) throw new IllegalArgumentException("Nutrition totals are required.");
        List<String> messages = new ArrayList<>();
        List<String> entries = mealEntries == null ? new ArrayList<String>() : mealEntries;
        if (entries.isEmpty()) messages.add("No meal records have been recorded for today.");
        boolean hasLunch = false, hasIncompleteMeal = false;
        for (String entry : entries) {
            if (entry == null) continue;
            String normalized = entry.toLowerCase();
            if (normalized.contains("lunch")) hasLunch = true;
            if (normalized.contains("[no items]")) hasIncompleteMeal = true;
        }
        if (!entries.isEmpty() && !hasLunch) messages.add("You have not recorded lunch today.");
        if (hasIncompleteMeal) messages.add("One or more meal records have no food items; today's nutrition records may be incomplete.");
        if (!recordsBelongToCurrentUser) messages.add("Personal goal comparisons are unavailable because meal records are not linked to a user.");
        else if (goals == null) messages.add("Set daily nutrition goals to enable goal comparisons.");
        else {
            if (goals.getProtein() > 0 && totals.getTotalProtein() < goals.getProtein()) messages.add("Your recorded protein intake is below your configured daily goal.");
            if (goals.getCalories() > 0 && totals.getTotalCalories() > goals.getCalories()) messages.add("Your recorded daily calories are above your configured target.");
            if (goals.getCalories() > 0 && near(totals.getTotalCalories(), goals.getCalories())
                    || goals.getProtein() > 0 && near(totals.getTotalProtein(), goals.getProtein())
                    || goals.getCarbohydrates() > 0 && near(totals.getTotalCarbs(), goals.getCarbohydrates())
                    || goals.getFats() > 0 && near(totals.getTotalFats(), goals.getFats())) {
                messages.add("At least one recorded nutrition value is approaching its configured daily goal.");
            }
        }
        if (messages.isEmpty()) messages.add("Today's recorded nutrition is available for review.");
        return messages;
    }
    private boolean near(double actual, double goal) { return actual >= goal * 0.8 && actual <= goal; }
}
