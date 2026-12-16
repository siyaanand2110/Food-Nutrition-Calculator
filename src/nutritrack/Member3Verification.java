package nutritrack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import nutritrack.model.DailyGoals;
import nutritrack.model.FoodItem;
import nutritrack.model.Meal;
import nutritrack.model.MealItem;
import nutritrack.model.Nutrition;
import nutritrack.model.WeightHistory;
import nutritrack.service.BMIService;
import nutritrack.service.FoodComparisonService;
import nutritrack.service.NutritionAnalyticsService;
import nutritrack.service.NutritionInsightsService;
import nutritrack.service.NutritionReportService;
import nutritrack.service.NutritionService;

/** Offline calculation checks for the Member 3 nutrition services. */
public final class Member3Verification {
    private static int passed;
    private static int total;

    private Member3Verification() { }

    public static void main(String[] args) throws Exception {
        NutritionService service = new NutritionService();
        FoodItem oats = new FoodItem(1, "Oats", "grams", 100, 389, 16.9, 66.3, 6.9);
        Nutrition half = service.calculate(oats, 50);
        check(close(half.getTotalCalories(), 194.5), "50 g portion calorie scaling");
        check(close(half.getTotalProtein(), 8.45), "portion protein scaling");
        check(close(half.getTotalCarbs(), 33.15) && close(half.getTotalFats(), 3.45), "portion carbs and fats scaling");
        check(close(service.calculatePortionNutrition(oats, 200).getTotalCalories(), 778), "legacy portion method compatibility");
        check(close(service.remainingCalories(2000, 750), 1250), "remaining calories");
        check(close(service.remainingCalories(2000, 2500), 0), "remaining calories do not go below zero");
        Nutrition remaining = service.remainingTargets(new DailyGoals(7, 2000, 70, 250, 70),
                new Nutrition(1900, 80, 100, 20));
        check(close(remaining.getTotalCalories(), 100) && close(remaining.getTotalProtein(), 0)
                && close(remaining.getTotalCarbs(), 150) && close(remaining.getTotalFats(), 50),
                "remaining daily calorie and macro targets");

        FoodItem egg = new FoodItem(2, "Egg", "piece", 1, 78, 6.3, 0.6, 5.3);
        Meal breakfast = new Meal(1, "Breakfast", LocalDate.now(), LocalTime.of(8, 30));
        breakfast.addMealItem(new MealItem(1, egg, 2));
        check(close(service.calculateMealNutrition(breakfast).getTotalCalories(), 156), "meal nutrition aggregation");
        check(close(service.calculateDailyNutrition(List.of(breakfast)).getTotalCalories(), 156), "daily meal aggregation");
        check(close(service.calculateDailyTotal(Arrays.asList(new Nutrition(100, 5, 10, 2), new Nutrition(50, 2, 4, 1))).getTotalCalories(), 150), "daily nutrition aggregation");
        try { service.calculate(oats, 0); fail("zero portion rejected"); }
        catch (IllegalArgumentException expected) { pass("zero portion rejected"); }
        try { service.calculate(null, 50); fail("missing food rejected"); }
        catch (IllegalArgumentException expected) { pass("missing food rejected"); }

        Map<String, Double> percentages = service.calculateMacronutrientPercentages(new Nutrition(1000, 100, 100, 22.22));
        check(close(percentages.get("PROTEIN_PCT"), 40) && close(percentages.get("CARBS_PCT"), 40), "4-4-9 macro percentages");
        check(service.calculateMacronutrientPercentages(new Nutrition()).get("PROTEIN_PCT") == 0.0, "zero-calorie macro percentage edge case");

        BMIService bmi = new BMIService();
        double bmiValue = bmi.calculate(68, 170);
        check(close(bmiValue, 23.5294), "BMI calculation");
        check(bmi.explanation(bmiValue, 19).contains("not classified"), "under-20 BMI explanation");
        check(bmi.explanation(bmiValue, 20).contains("Normal weight"), "adult normal weight category");
        check(bmi.explanation(18.49, 20).contains("Underweight"), "adult underweight category");
        check(bmi.explanation(25, 20).contains("Overweight"), "adult overweight category boundary");
        check(bmi.explanation(30, 20).contains("Obesity"), "adult obesity category boundary");
        check(bmi.adultReferenceRange(170, 19) == null, "no adult reference range for teen");
        double[] range = bmi.adultReferenceRange(170, 20);
        check(range != null && range[0] < range[1] && close(range[0], 53.465), "adult informational reference weight range");
        try { bmi.calculate(68, 0); fail("invalid height rejected"); }
        catch (IllegalArgumentException expected) { pass("invalid height rejected"); }
        try { bmi.calculate(-1, 170); fail("invalid weight rejected"); }
        catch (IllegalArgumentException expected) { pass("invalid weight rejected"); }
        try { bmi.explanation(22, 0); fail("invalid BMI age rejected"); }
        catch (IllegalArgumentException expected) { pass("invalid BMI age rejected"); }

        WeightHistory record = new WeightHistory(4, 7, 68.5, LocalDate.now());
        check(record.getUserId() == 7 && close(record.getWeightKg(), 68.5), "weight history record fields");
        DailyGoals goals = new DailyGoals(7, 2000, 70, 250, 70);
        check(goals.getUserId() == 7 && close(goals.getCalories(), 2000), "daily goal fields");
        NutritionInsightsService insightService = new NutritionInsightsService();
        Nutrition logged = new Nutrition(2100, 40, 200, 50);
        String insight = String.join(" ", insightService.analyze(logged, goals, List.of("08:00 Breakfast"), true));
        check(insight.contains("protein intake is below") && insight.contains("above your configured target") && insight.contains("not recorded lunch"), "nutrition insights");
        check(String.join(" ", insightService.analyze(logged, goals, List.of(), false)).contains("not linked to a user"), "unscoped meal insights withheld");
        FoodItem milk = new FoodItem(3, "Milk", "ml", 100, 61, 3.2, 4.8, 3.3);
        double[] difference = new FoodComparisonService().difference(oats, milk);
        check(close(difference[0], 328) && close(difference[1], 13.7), "food comparison");
        NutritionAnalyticsService analytics = new NutritionAnalyticsService(new nutritrack.database.NutritionDAO() {
            @Override public Nutrition getNutritionBetween(LocalDate from, LocalDate to) {
                long days = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
                return new Nutrition(days * 100, days * 5, days * 10, days * 2);
            }
            @Override public List<nutritrack.model.DailyNutrition> getDailySummaries(LocalDate from, LocalDate to) {
                return List.of(new nutritrack.model.DailyNutrition(from, new Nutrition(100, 5, 10, 2)),
                        new nutritrack.model.DailyNutrition(to, new Nutrition(200, 10, 20, 4)));
            }
        });
        check(close(analytics.weeklyAverageCalories(LocalDate.of(2026, 12, 13)), 100), "weekly average includes seven calendar days");
        check(analytics.dateWise(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7)).size() == 2,
                "daily nutrition history comes from DAO summaries");
        check(close(analytics.currentWeek(LocalDate.of(2026, 12, 13)).getTotalProtein(), 35), "weekly macro summary");
        try { analytics.dateWise(LocalDate.now(), LocalDate.now().minusDays(1)); fail("invalid analytics range rejected"); }
        catch (IllegalArgumentException expected) { pass("invalid analytics range rejected"); }

        NutritionReportService reports = new NutritionReportService();
        String csv = reports.dailyCsv(LocalDate.now(), logged, goals);
        check(csv.contains("Calories (kcal),2100.0,2000.0"), "nutrition report includes actual and goal values");
        Path csvFile = Files.createTempFile("nutritrack-member3-", ".csv");
        try {
            reports.export(csvFile, csv);
            check(Files.readString(csvFile, StandardCharsets.UTF_8).equals(csv), "CSV report export");
        } finally { Files.deleteIfExists(csvFile); }

        System.out.println("Member 3 verification: " + passed + "/" + total + " checks passed.");
        if (passed != total) System.exit(1);
    }

    private static boolean close(double actual, double expected) { return Math.abs(actual - expected) < 0.01; }
    private static void check(boolean condition, String name) {
        total++;
        if (!condition) throw new AssertionError("FAIL: " + name);
        passed++;
        System.out.println("PASS: " + name);
    }
    private static void pass(String name) { total++; passed++; System.out.println("PASS: " + name); }
    private static void fail(String name) { throw new AssertionError("FAIL: " + name); }
}
