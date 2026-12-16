package nutritrack;

import java.time.LocalDate;
import java.util.List;
import nutritrack.database.DBConnection;
import nutritrack.database.NutritionDAO;
import nutritrack.database.WeightHistoryDAO;
import nutritrack.model.DailyGoals;
import nutritrack.model.WeightHistory;

/** MySQL read and isolated CRUD checks for Member 3 nutrition and health data. */
public class Member3DatabaseVerification {
    public static void main(String[] args) {
        try {
            System.out.println("MySQL daily nutrition query succeeded: "
                    + new NutritionDAO().getDailyNutrition(LocalDate.now()));
            System.out.println("MySQL per-meal nutrition query succeeded: "
                    + new NutritionDAO().getDailyMealNutritionDescriptions(LocalDate.now()).size() + " meal row(s).");
            verifyGoalsCrud();
            verifyWeightCrud();
        } catch (RuntimeException ex) {
            System.out.println("MySQL verification could not complete: " + ex.getMessage());
            System.out.println("Check that MySQL is running and DB_USER/DB_PASSWORD are configured.");
            System.exit(1);
        }
    }

    /** Uses an unused sentinel account ID because daily_goals has no user foreign key. */
    private static void verifyGoalsCrud() {
        final int sentinelUserId = Integer.MAX_VALUE;
        NutritionDAO dao = new NutritionDAO();
        if (dao.findGoals(sentinelUserId) != null) {
            throw new IllegalStateException("The daily-goal verification sentinel is already in use; no goal was changed.");
        }
        try {
            DailyGoals expected = new DailyGoals(sentinelUserId, 1234, 56, 78, 90);
            dao.saveGoals(expected);
            DailyGoals actual = dao.findGoals(sentinelUserId);
            if (actual == null || Math.abs(actual.getCalories() - expected.getCalories()) > 0.001
                    || Math.abs(actual.getProtein() - expected.getProtein()) > 0.001
                    || Math.abs(actual.getCarbohydrates() - expected.getCarbohydrates()) > 0.001
                    || Math.abs(actual.getFats() - expected.getFats()) > 0.001) {
                throw new IllegalStateException("Saved daily goals did not match the row read from MySQL.");
            }
            System.out.println("MySQL daily-goal save/read succeeded; temporary row removed.");
        } finally {
            try (var connection = DBConnection.getConnection();
                 var statement = connection.prepareStatement("DELETE FROM daily_goals WHERE user_id=?")) {
                statement.setInt(1, sentinelUserId);
                statement.executeUpdate();
            } catch (java.sql.SQLException e) {
                throw new IllegalStateException("Could not clean up the temporary daily-goal row: " + e.getMessage(), e);
            }
        }
    }

    /** Exercises weight CRUD with an isolated future-dated row and always cleans it up. */
    private static void verifyWeightCrud() {
        int userId;
        try (var connection = DBConnection.getConnection();
             var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT user_id FROM users ORDER BY user_id LIMIT 1")) {
            if (!rows.next()) throw new IllegalStateException("Create or register a test account before the weight CRUD check.");
            userId = rows.getInt(1);
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("Could not select a user for the weight CRUD check: " + e.getMessage(), e);
        }

        WeightHistoryDAO dao = new WeightHistoryDAO();
        LocalDate insertedDate = LocalDate.of(2099, 12, 31);
        double insertedWeight = Math.round((450.0 + Math.random() * 40.0) * 100.0) / 100.0;
        int insertedId = 0;
        try {
            if (!dao.insert(userId, insertedWeight, insertedDate)) throw new IllegalStateException("Weight insert did not create one row.");
            WeightHistory inserted = find(dao.findByUser(userId, insertedDate), insertedWeight);
            if (inserted == null) throw new IllegalStateException("Inserted weight row could not be read back.");
            insertedId = inserted.getWeightId();

            LocalDate updatedDate = insertedDate.minusDays(1);
            double updatedWeight = insertedWeight - 0.25;
            if (!dao.update(userId, insertedId, updatedWeight, updatedDate)) throw new IllegalStateException("Weight update did not change one row.");
            WeightHistory updated = find(dao.findByUser(userId, updatedDate), updatedWeight);
            if (updated == null || updated.getWeightId() != insertedId) throw new IllegalStateException("Updated weight row did not match.");

            if (!dao.delete(userId, insertedId)) throw new IllegalStateException("Weight delete did not remove one row.");
            insertedId = 0;
            if (find(dao.findByUser(userId, updatedDate), updatedWeight) != null) throw new IllegalStateException("Deleted weight row remained in MySQL.");
            System.out.println("MySQL weight history insert/read/update/delete succeeded; temporary row removed.");
        } finally {
            if (insertedId > 0) dao.delete(userId, insertedId);
        }
    }

    private static WeightHistory find(List<WeightHistory> rows, double weight) {
        return rows.stream().filter(row -> Math.abs(row.getWeightKg() - weight) < 0.011).findFirst().orElse(null);
    }
}
