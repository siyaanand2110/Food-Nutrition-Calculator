package nutritrack.database;

import java.sql.*;
import java.time.*;
import java.util.*;

/** JDBC persistence for planned meals, water logs, personal goals and daily analytics. */
public class PlannerDAO {
    public record PlanItem(int id, int planId, LocalDate date, String type, String time,
                           int foodId, String food, String unit, double quantity,
                           double calories, double protein, double carbs, double fats) {}
    public record WaterEntry(int id, int amount) {}
    public record Goal(double calories, double protein, double carbs, double fats, int water) {}
    public record Day(LocalDate date, int meals, double calories, double protein,
                      double carbs, double fats, int water) {}
    public record CatalogFood(int id, String name, String unit, double serving,
                              double calories, double protein, double carbs, double fats) {}

    public List<PlanItem> week(LocalDate start) throws SQLException {
        String sql = "SELECT p.plan_id,p.plan_date,p.meal_type,p.scheduled_time,i.plan_item_id,i.quantity,"
            + "f.food_id,f.food_name,f.serving_unit,f.default_serving_size,f.calories,f.protein,f.carbohydrates,f.fats "
            + "FROM meal_plans p JOIN meal_plan_items i ON i.plan_id=p.plan_id JOIN food_items f ON f.food_id=i.food_id "
            + "WHERE p.plan_date BETWEEN ? AND ? ORDER BY p.plan_date,p.meal_type,i.plan_item_id";
        List<PlanItem> rows = new ArrayList<>();
        try (Connection c=DBConnection.getConnection(); PreparedStatement s=c.prepareStatement(sql)) {
            s.setObject(1,start); s.setObject(2,start.plusDays(6));
            try (ResultSet r=s.executeQuery()) {
                while(r.next()) {
                    double q=r.getDouble("quantity"), scale=q/r.getDouble("default_serving_size");
                    rows.add(new PlanItem(r.getInt("plan_item_id"),r.getInt("plan_id"),r.getObject("plan_date",LocalDate.class),
                        r.getString("meal_type"),r.getTime("scheduled_time").toLocalTime().toString(),r.getInt("food_id"),
                        r.getString("food_name"),r.getString("serving_unit"),q,
                        r.getDouble("calories")*scale,r.getDouble("protein")*scale,r.getDouble("carbohydrates")*scale,r.getDouble("fats")*scale));
                }
            }
        }
        return rows;
    }

    /** Atomically create/update the slot and append a food. */
    public void add(LocalDate date,String type,LocalTime time,int foodId,double quantity) throws SQLException {
        try (Connection c=DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try(PreparedStatement s=c.prepareStatement("INSERT INTO meal_plans(plan_date,meal_type,scheduled_time) VALUES(?,?,?) ON DUPLICATE KEY UPDATE scheduled_time=?")) {
                    s.setObject(1,date); s.setString(2,type); s.setObject(3,time); s.setObject(4,time); s.executeUpdate();
                }
                try(PreparedStatement s=c.prepareStatement("INSERT INTO meal_plan_items(plan_id,food_id,quantity) SELECT plan_id,?,? FROM meal_plans WHERE plan_date=? AND meal_type=?")) {
                    s.setInt(1,foodId); s.setDouble(2,quantity); s.setObject(3,date); s.setString(4,type); s.executeUpdate();
                }
                c.commit();
            } catch(SQLException e) { c.rollback(); throw e; }
        }
    }

    public boolean deleteItem(int id) throws SQLException {
        return delete("DELETE FROM meal_plan_items WHERE plan_item_id=?",id);
    }
    public boolean deleteWater(int id) throws SQLException {
        return delete("DELETE FROM water_intake WHERE water_id=?",id);
    }
    private boolean delete(String sql,int id) throws SQLException {
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)) {
            s.setInt(1,id); return s.executeUpdate()>0;
        }
    }
    public boolean reschedule(int planId,LocalTime time) throws SQLException {
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement("UPDATE meal_plans SET scheduled_time=? WHERE plan_id=?")) {
            s.setObject(1,time);s.setInt(2,planId);return s.executeUpdate()>0;
        }
    }

    public List<WaterEntry> water(LocalDate date) throws SQLException {
        List<WaterEntry> result=new ArrayList<>();
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement("SELECT water_id,amount_ml FROM water_intake WHERE intake_date=? ORDER BY water_id")) {
            s.setObject(1,date);try(ResultSet r=s.executeQuery()) {while(r.next()) result.add(new WaterEntry(r.getInt(1),r.getInt(2)));}
        }
        return result;
    }
    public void addWater(LocalDate date,int amount) throws SQLException {
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement("INSERT INTO water_intake(intake_date,amount_ml) VALUES(?,?)")) {
            s.setObject(1,date);s.setInt(2,amount);s.executeUpdate();
        }
    }

    public Goal goal(LocalDate date) throws SQLException {
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement("SELECT calories,protein,carbs,fats,water_ml FROM daily_nutrition_goals WHERE goal_date=?")) {
            s.setObject(1,date);try(ResultSet r=s.executeQuery()) {return r.next()?new Goal(r.getDouble(1),r.getDouble(2),r.getDouble(3),r.getDouble(4),r.getInt(5)):null;}
        }
    }
    public void saveGoal(LocalDate date,Goal g) throws SQLException {
        String sql="INSERT INTO daily_nutrition_goals(goal_date,calories,protein,carbs,fats,water_ml) VALUES(?,?,?,?,?,?) ON DUPLICATE KEY UPDATE calories=?,protein=?,carbs=?,fats=?,water_ml=?";
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)) {
            s.setObject(1,date);
            for(int i:new int[]{2,7}) {s.setDouble(i,g.calories());s.setDouble(i+1,g.protein());s.setDouble(i+2,g.carbs());s.setDouble(i+3,g.fats());s.setInt(i+4,g.water());}
            s.executeUpdate();
        }
    }

    /** Independent aggregations avoid multiplying water entries by meal items. Includes empty days. */
    public List<Day> report(LocalDate start,LocalDate end) throws SQLException {
        Map<LocalDate,Day> days=new LinkedHashMap<>();
        for(LocalDate d=start;!d.isAfter(end);d=d.plusDays(1)) days.put(d,new Day(d,0,0,0,0,0,0));
        String meals="SELECT m.meal_date,COUNT(DISTINCT m.meal_id),COALESCE(SUM(i.calculated_calories),0),COALESCE(SUM(i.calculated_protein),0),COALESCE(SUM(i.calculated_carbs),0),COALESCE(SUM(i.calculated_fats),0) FROM meals m LEFT JOIN meal_items i ON i.meal_id=m.meal_id WHERE m.meal_date BETWEEN ? AND ? GROUP BY m.meal_date";
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement(meals);
            PreparedStatement w=c.prepareStatement("SELECT intake_date,SUM(amount_ml) FROM water_intake WHERE intake_date BETWEEN ? AND ? GROUP BY intake_date")) {
            s.setObject(1,start);s.setObject(2,end);
            try(ResultSet r=s.executeQuery()) {while(r.next()) {LocalDate d=r.getObject(1,LocalDate.class);days.put(d,new Day(d,r.getInt(2),r.getDouble(3),r.getDouble(4),r.getDouble(5),r.getDouble(6),0));}}
            w.setObject(1,start);w.setObject(2,end);
            try(ResultSet r=w.executeQuery()) {while(r.next()) {LocalDate d=r.getObject(1,LocalDate.class);Day a=days.get(d);days.put(d,new Day(d,a.meals(),a.calories(),a.protein(),a.carbs(),a.fats(),r.getInt(2)));}}
        }
        return new ArrayList<>(days.values());
    }

    public List<CatalogFood> catalog() throws SQLException {
        List<CatalogFood> result=new ArrayList<>();
        try(Connection c=DBConnection.getConnection();PreparedStatement s=c.prepareStatement("SELECT food_id,food_name,serving_unit,default_serving_size,calories,protein,carbohydrates,fats FROM food_items ORDER BY food_name");ResultSet r=s.executeQuery()) {
            while(r.next()) result.add(new CatalogFood(r.getInt(1),r.getString(2),r.getString(3),r.getDouble(4),r.getDouble(5),r.getDouble(6),r.getDouble(7),r.getDouble(8)));
        }
        return result;
    }
}
