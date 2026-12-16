package nutritrack;

import nutritrack.database.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class DbConnectionProbe {
    private static final String[] TABLES = {
            "daily_goals", "daily_nutrition_goals", "food_categories", "food_items",
            "meal_items", "meal_plan_items", "meal_plans", "meals", "scanned_products",
            "user_profiles", "users", "water_intake", "weight_history"
    };

    private DbConnectionProbe() { }

    public static void main(String[] args) {
        try (Connection connection = DBConnection.getConnection()) {
            boolean localMySql = connection.getMetaData().getURL()
                    .startsWith("jdbc:mysql://localhost:3306/");
            boolean expectedDatabase;
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT DATABASE(), @@port")) {
                expectedDatabase = result.next()
                        && "nutritrack_db".equals(result.getString(1))
                        && result.getInt(2) == 3306;
            }

            List<String> inaccessible = new ArrayList<>();
            for (String table : TABLES) {
                try (PreparedStatement statement =
                             connection.prepareStatement("SELECT 1 FROM `" + table + "` LIMIT 0")) {
                    statement.executeQuery().close();
                } catch (SQLException e) {
                    inaccessible.add(table);
                }
            }

            System.out.println("1. " + status(localMySql) + " localhost:3306");
            System.out.println("2. " + status(expectedDatabase) + " nutritrack_db selected");
            System.out.println("3. " + status(inaccessible.isEmpty()) + " all 13 tables accessible");
            if (!inaccessible.isEmpty()) {
                System.out.println("Inaccessible tables: " + String.join(", ", inaccessible));
                System.exit(1);
            }
        } catch (SQLException e) {
            System.out.println("1. FAIL localhost:3306");
            System.out.println("2. FAIL nutritrack_db selected");
            System.out.println("3. FAIL all 13 tables accessible");
            System.out.println("SQLState=" + e.getSQLState() + ", errorCode=" + e.getErrorCode());
            System.exit(1);
        }
    }

    private static String status(boolean passed) {
        return passed ? "PASS" : "FAIL";
    }
}
