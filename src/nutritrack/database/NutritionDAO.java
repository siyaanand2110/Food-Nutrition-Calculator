package nutritrack.database;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import nutritrack.model.DailyNutrition;
import nutritrack.model.DailyGoals;
import nutritrack.model.Nutrition;

/** Member 3 persistence for existing meal totals and user-specific goals. */
public class NutritionDAO {
    /** Existing meals have no user_id column; totals are therefore date-scoped only. */
    public Nutrition getDailyNutrition(LocalDate date) {
        String sql = "SELECT COALESCE(SUM(mi.calculated_calories),0), COALESCE(SUM(mi.calculated_protein),0), "
                + "COALESCE(SUM(mi.calculated_carbs),0), COALESCE(SUM(mi.calculated_fats),0) "
                + "FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id WHERE m.meal_date=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setDate(1, Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) { if (r.next()) return new Nutrition(r.getDouble(1), r.getDouble(2), r.getDouble(3), r.getDouble(4)); }
            return new Nutrition();
        } catch (SQLException e) { throw new IllegalStateException("Could not load daily nutrition from MySQL: " + e.getMessage(), e); }
    }

    public Nutrition getNutritionBetween(LocalDate from, LocalDate to) {
        String sql="SELECT COALESCE(SUM(mi.calculated_calories),0),COALESCE(SUM(mi.calculated_protein),0),COALESCE(SUM(mi.calculated_carbs),0),COALESCE(SUM(mi.calculated_fats),0) FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id WHERE m.meal_date BETWEEN ? AND ?";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setDate(1,Date.valueOf(from));p.setDate(2,Date.valueOf(to));
            try(ResultSet r=p.executeQuery()){if(r.next())return new Nutrition(r.getDouble(1),r.getDouble(2),r.getDouble(3),r.getDouble(4));}
            return new Nutrition();
        }catch(SQLException e){throw new IllegalStateException("Could not load nutrition date range from MySQL: "+e.getMessage(),e);}
    }

    public List<DailyNutrition> getDailySummaries(LocalDate from, LocalDate to) {
        List<DailyNutrition> days=new ArrayList<>();
        String sql="SELECT m.meal_date,COALESCE(SUM(mi.calculated_calories),0),COALESCE(SUM(mi.calculated_protein),0),COALESCE(SUM(mi.calculated_carbs),0),COALESCE(SUM(mi.calculated_fats),0) FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id WHERE m.meal_date BETWEEN ? AND ? GROUP BY m.meal_date ORDER BY m.meal_date";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setDate(1,Date.valueOf(from));p.setDate(2,Date.valueOf(to));
            try(ResultSet r=p.executeQuery()){while(r.next())days.add(new DailyNutrition(r.getDate(1).toLocalDate(),new Nutrition(r.getDouble(2),r.getDouble(3),r.getDouble(4),r.getDouble(5))));}
            return days;
        }catch(SQLException e){throw new IllegalStateException("Could not load daily analytics from MySQL: "+e.getMessage(),e);}
    }

    /** Returns meal time/name and marks meals without any item rows. */
    public List<String> getDailyMealDescriptions(LocalDate date) {
        List<String> meals=new ArrayList<>();
        String sql="SELECT TIME_FORMAT(m.meal_time,'%H:%i'),m.meal_name,COUNT(mi.meal_item_id) FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id WHERE m.meal_date=? GROUP BY m.meal_id,m.meal_time,m.meal_name ORDER BY m.meal_time";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setDate(1,Date.valueOf(date));try(ResultSet r=p.executeQuery()){while(r.next()){String item=r.getString(1)+" "+r.getString(2);if(r.getInt(3)==0)item+=" [no items]";meals.add(item);}}
            return meals;
        }catch(SQLException e){throw new IllegalStateException("Could not load daily meal summary from MySQL: "+e.getMessage(),e);}
    }

    /** Per-meal calories and macros, read from values already saved by MealDAO. */
    public List<String> getDailyMealNutritionDescriptions(LocalDate date) {
        List<String> meals = new ArrayList<>();
        String sql = "SELECT m.meal_name,TIME_FORMAT(m.meal_time,'%H:%i'),"
                + "COALESCE(SUM(mi.calculated_calories),0),COALESCE(SUM(mi.calculated_protein),0),"
                + "COALESCE(SUM(mi.calculated_carbs),0),COALESCE(SUM(mi.calculated_fats),0),COUNT(mi.meal_item_id),"
                + "COALESCE(GROUP_CONCAT(DISTINCT CONCAT(fi.food_name,' (',mi.quantity,' ',fi.serving_unit,')') ORDER BY fi.food_name SEPARATOR ', '),'') "
                + "FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id "
                + "LEFT JOIN food_items fi ON fi.food_id=mi.food_id "
                + "WHERE m.meal_date=? GROUP BY m.meal_id,m.meal_name,m.meal_time ORDER BY m.meal_time";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setDate(1, Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    String name = mealType(r.getString(1));
                    String description = String.format(java.util.Locale.ROOT,
                            "%s · %s · %.1f kcal · P %.1fg · C %.1fg · F %.1fg · %s",
                            name, r.getString(2), r.getDouble(3), r.getDouble(4), r.getDouble(5), r.getDouble(6), r.getString(8));
                    if (r.getInt(7) == 0) description += " · no food items";
                    meals.add(description);
                }
            }
            return meals;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load meal nutrition from MySQL: " + e.getMessage(), e);
        }
    }

    /** Actual saved calories grouped by recorded meal name for the requested date. */
    public java.util.Map<String, Double> getDailyMealCalories(LocalDate date) {
        java.util.Map<String, Double> totals = new java.util.LinkedHashMap<>();
        String sql = "SELECT m.meal_name,COALESCE(SUM(mi.calculated_calories),0) "
                + "FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id "
                + "WHERE m.meal_date=? GROUP BY m.meal_id,m.meal_name ORDER BY MIN(m.meal_time)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setDate(1, Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) { while (r.next()) totals.put(r.getString(1), r.getDouble(2)); }
            return totals;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load meal calorie distribution from MySQL: " + e.getMessage(), e);
        }
    }

    private static String mealType(String name) {
        String normalized = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("breakfast")) return "Breakfast";
        if (normalized.contains("lunch")) return "Lunch";
        if (normalized.contains("dinner")) return "Dinner";
        if (normalized.contains("snack")) return "Snacks";
        return name == null || name.isBlank() ? "Meal" : name;
    }

    public DailyGoals findGoals(int userId) {
        String sql = "SELECT calorie_goal, protein_goal, carbs_goal, fat_goal FROM daily_goals WHERE user_id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            try (ResultSet r = p.executeQuery()) { return r.next() ? new DailyGoals(userId, r.getDouble(1), r.getDouble(2), r.getDouble(3), r.getDouble(4)) : null; }
        } catch (SQLException e) { throw new IllegalStateException("Could not load nutrition goals from MySQL: " + e.getMessage(), e); }
    }

    public void saveGoals(DailyGoals goals) {
        String sql = "INSERT INTO daily_goals(user_id,calorie_goal,protein_goal,carbs_goal,fat_goal) VALUES(?,?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE calorie_goal=VALUES(calorie_goal), protein_goal=VALUES(protein_goal), carbs_goal=VALUES(carbs_goal), fat_goal=VALUES(fat_goal)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, goals.getUserId()); p.setDouble(2, goals.getCalories()); p.setDouble(3, goals.getProtein()); p.setDouble(4, goals.getCarbohydrates()); p.setDouble(5, goals.getFats()); p.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Could not save nutrition goals to MySQL: " + e.getMessage(), e); }
    }
}
