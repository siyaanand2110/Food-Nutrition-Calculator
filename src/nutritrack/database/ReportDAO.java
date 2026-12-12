package nutritrack.database;

import nutritrack.model.NutritionReport;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** SQL queries used by daily, weekly and monthly nutrition reports. */
public class ReportDAO {
    public NutritionReport getReport(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("A valid start and end date are required.");
        }
        String sql =
            "SELECT COUNT(DISTINCT m.meal_id) AS meal_count, " +
            "COALESCE(SUM(mi.calculated_calories),0) AS calories, " +
            "COALESCE(SUM(mi.calculated_protein),0) AS protein, " +
            "COALESCE(SUM(mi.calculated_carbs),0) AS carbs, " +
            "COALESCE(SUM(mi.calculated_fats),0) AS fats " +
            "FROM meals m LEFT JOIN meal_items mi ON m.meal_id=mi.meal_id " +
            "WHERE m.meal_date BETWEEN ? AND ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setDate(1, java.sql.Date.valueOf(start));
            p.setDate(2, java.sql.Date.valueOf(end));
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    return new NutritionReport(start, end, r.getInt("meal_count"),
                        r.getDouble("calories"), r.getDouble("protein"),
                        r.getDouble("carbs"), r.getDouble("fats"));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not generate nutrition report: " + e.getMessage(), e);
        }
        return new NutritionReport(start, end, 0, 0, 0, 0, 0);
    }
}
