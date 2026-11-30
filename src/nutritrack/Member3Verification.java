package nutritrack;

import nutritrack.model.FoodItem;
<<<<<<< HEAD
import nutritrack.model.Meal;
import nutritrack.model.MealItem;
import nutritrack.model.Nutrition;
import nutritrack.service.NutritionService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Automated Verification Unit Test Suite for Member 3.
 */
public class Member3Verification {

    private static int testsPassed = 0;
    private static int totalTests = 5;

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("  Member 3 (Nutrition Calculation) Verification  ");
        System.out.println("=================================================");

        NutritionService service = new NutritionService();

        // Test 1: Portion Scaling with FoodItem
        FoodItem oats = new FoodItem(1, "Oatmeal", "g", 100.0, 389.0, 16.9, 66.3, 6.9);
        Nutrition scaled = service.calculatePortionNutrition(oats, 50.0);
        reportTest(1, "Portion Scaling Math (50g from 100g baseline)", Math.abs(scaled.getTotalCalories() - 194.5) < 0.2);

        // Test 2: Meal Nutrition Aggregation
        FoodItem egg = new FoodItem(2, "Egg", "unit", 1.0, 78.0, 6.3, 0.6, 5.3);
        Meal breakfast = new Meal(1, "Breakfast", LocalDate.now(), LocalTime.of(8, 30));
        breakfast.addMealItem(new MealItem(1, egg, 2.0));
        Nutrition mealNutrition = service.calculateMealNutrition(breakfast);
        reportTest(2, "Meal Nutrition Aggregation across Items", Math.abs(mealNutrition.getTotalCalories() - 156.0) < 0.2);

        // Test 3: Daily Total calculation
        Nutrition daily = service.calculateDailyNutrition(List.of(breakfast));
        reportTest(3, "Daily Total Aggregation across Meals", Math.abs(daily.getTotalCalories() - 156.0) < 0.2);

        // Test 4: Macro Percentages (4-4-9 Rule)
        Nutrition balanced = new Nutrition(1000.0, 100.0, 100.0, 22.22);
        Map<String, Double> pcts = service.calculateMacronutrientPercentages(balanced);
        reportTest(4, "Macronutrient 4-4-9 Percentage Distribution", Math.abs(pcts.get("PROTEIN_PCT") - 40.0) <= 0.5);

        // Test 5: Zero Division Edge Case
        Nutrition zero = new Nutrition(0.0, 0.0, 0.0, 0.0);
        Map<String, Double> zeroPcts = service.calculateMacronutrientPercentages(zero);
        reportTest(5, "Zero Calories Edge Case Handling", zeroPcts.get("PROTEIN_PCT") == 0.0);

        System.out.println("-------------------------------------------------");
        System.out.println("Summary: " + testsPassed + "/" + totalTests + " tests passed.");
        if (testsPassed == totalTests) {
            System.out.println("🎉 All Member 3 Verification Tests PASSED Successfully!");
        }
        System.out.println("=================================================");
    }

    private static void reportTest(int num, String name, boolean passed) {
        if (passed) {
            System.out.println("  [PASS] Test " + num + ": " + name);
            testsPassed++;
        } else {
            System.out.println("  [FAIL] Test " + num + ": " + name);
        }
=======
import nutritrack.model.Nutrition;
import nutritrack.model.WeightHistory;
import nutritrack.model.DailyGoals;
import nutritrack.service.BMIService;
import nutritrack.service.FoodComparisonService;
import nutritrack.service.NutritionAnalyticsService;
import nutritrack.service.NutritionInsightsService;
import nutritrack.service.NutritionService;
import nutritrack.service.NutritionReportService;
import java.time.LocalDate;
import java.util.Arrays;

/** Small offline verification runner for Member 3 calculations. */
public class Member3Verification {
    public static void main(String[] args) throws Exception {
        NutritionService service = new NutritionService();
        FoodItem oats = new FoodItem(1, "Oats", "grams", 100, 389, 16.9, 66.3, 6.9);
        Nutrition half = service.calculate(oats, 50);
        check(Math.abs(half.getTotalCalories() - 194.5) < .001, "portion calorie scaling");
        check(Math.abs(half.getTotalProtein() - 8.45) < .001, "portion protein scaling");
        check(Math.abs(half.getTotalCarbs() - 33.15) < .001 && Math.abs(half.getTotalFats() - 3.45) < .001, "portion carbs and fats scaling");
        Nutrition doubleOats = service.calculate(oats, 200);
        check(Math.abs(doubleOats.getTotalCalories() - 778) < .001, "multiple-serving scaling");
        check(Math.abs(service.remainingCalories(2000, 750) - 1250) < .001, "remaining calories");
        BMIService bmi = new BMIService();
        double result = bmi.calculate(68, 170);
        check(Math.abs(result - 23.5294) < .001, "BMI calculation");
        check(bmi.explanation(result, 19).contains("not classified"), "under-20 explanation");
        check(bmi.explanation(result, 20).contains("adult screening range"), "adult category");
        check(bmi.adultReferenceRange(170, 19) == null, "no teen reference range");
        double[] range = bmi.adultReferenceRange(170, 20);
        check(range != null && range[0] < range[1] && Math.abs(range[0] - 53.465) < .001, "adult informational reference range");
        try { bmi.calculate(68, 0); throw new AssertionError("invalid height rejected"); }
        catch (IllegalArgumentException expected) { System.out.println("Passed: invalid height rejected"); }
        try { bmi.calculate(-1, 170); throw new AssertionError("invalid weight rejected"); }
        catch (IllegalArgumentException expected) { System.out.println("Passed: invalid weight rejected"); }
        WeightHistory record = new WeightHistory(4, 7, 68.5, LocalDate.of(2026, 12, 12));
        check(record.getUserId() == 7 && record.getWeightKg() == 68.5 && record.getRecordedDate().equals(LocalDate.of(2026, 12, 12)), "weight record validation and fields");
        DailyGoals goals = new DailyGoals(7, 2000, 70, 250, 70);
        check(goals.getUserId() == 7 && goals.getCalories() == 2000, "daily goal validation and fields");
        NutritionInsightsService insightService = new NutritionInsightsService();
        Nutrition logged = new Nutrition(2100, 40, 200, 50);
        String insightText = String.join(" ", insightService.analyze(logged, goals, Arrays.asList("08:00 Breakfast"), true));
        check(insightText.contains("protein intake is below") && insightText.contains("above your configured target") && insightText.contains("not recorded lunch"), "rule-based nutrition insights");
        Nutrition unscoped = new Nutrition(2100, 40, 200, 50);
        check(String.join(" ", insightService.analyze(unscoped, goals, Arrays.asList("08:00 Breakfast"), false)).contains("not linked to a user"), "insights block unsafe per-user comparison");
        FoodItem milk = new FoodItem(2, "Milk", "ml", 100, 61, 3.2, 4.8, 3.3);
        double[] difference = new FoodComparisonService().difference(oats, milk);
        check(Math.abs(difference[0] - 328) < .001 && Math.abs(difference[1] - 13.7) < .001, "food nutrient comparison");
        try { new NutritionAnalyticsService().dateWise(LocalDate.now(), LocalDate.now().minusDays(1)); throw new AssertionError("invalid analytics range rejected"); }
        catch (IllegalArgumentException expected) { System.out.println("Passed: invalid analytics range rejected"); }
        NutritionReportService reportService = new NutritionReportService();
        String csv = reportService.dailyCsv(LocalDate.of(2026, 12, 12), logged, goals);
        check(csv.contains("Report generated") && csv.contains("Calories (kcal),2100.0,2000.0"), "daily report includes actual, goal, and generation date");
        java.nio.file.Path csvFile = java.nio.file.Files.createTempFile("nutritrack-member3-", ".csv");
        try { reportService.export(csvFile, csv); check(new String(java.nio.file.Files.readAllBytes(csvFile), java.nio.charset.StandardCharsets.UTF_8).equals(csv), "CSV file export"); }
        finally { java.nio.file.Files.deleteIfExists(csvFile); }
        System.out.println("Member 3 calculations verified.");
    }
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError("Failed: " + name);
        System.out.println("Passed: " + name);
>>>>>>> 1731b05 (Add Member 3 features and verification files)
    }
}
