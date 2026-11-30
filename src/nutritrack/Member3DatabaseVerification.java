package nutritrack;

import java.time.LocalDate;
import nutritrack.database.NutritionDAO;

/** Read-only smoke check for the configured JDBC/MySQL connection. */
public class Member3DatabaseVerification {
    public static void main(String[] args) {
        try {
            System.out.println("MySQL daily nutrition query succeeded: "
                    + new NutritionDAO().getDailyNutrition(LocalDate.now()));
        } catch (RuntimeException ex) {
            System.out.println("MySQL verification could not complete: " + ex.getMessage());
            System.out.println("Check that MySQL is running and DB_USER/DB_PASSWORD are configured.");
            System.exit(1);
        }
    }
}
