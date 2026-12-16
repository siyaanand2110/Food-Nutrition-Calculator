# Food-Nutrition-Calculator
Food Nutrition Calculator is a Java-based application designed to help users understand the nutritional value of food. It calculates nutritional information such as calories, proteins, carbohydrates, and fats based on food items and their quantities. The project aims to make food nutrition tracking easier and promote awareness of health.

# Food Nutrition Calculator (NutriTrack)

A desktop dietary management and nutrition calculation application built with **Java Swing, JDBC, and MySQL**, developed by a 4-member student team.

---

## 📋 Project Structure

```
Food-Nutrition-Calculator/
|-- database/
|   |-- schema.sql                       # Database initialization script + seed data
|-- src/
|   |-- nutritrack/
|       |-- usermanagement/             # Registration, login, profile and admin tools
|       |-- Phase0Verification.java      # Phase 0 verification test runner
|       |
|       |-- model/                       # Domain Entity Layer
|       |   |-- FoodItem.java            # [Member 1] Food item profile & serving size
|       |   |-- MealItem.java            # [Member 2] Food item portion wrapper
|       |   |-- Meal.java                # [Member 2] Composite meal collection & timestamp
|       |   |-- Nutrition.java           # [Member 3] Calories & macronutrient calculations
|       |
|       |-- database/                    # Data Access Layer (DAO)
|       |   |-- DBConnection.java        # [Member 4] Singleton JDBC connection manager
|       |   |-- FoodDAO.java             # [Member 1] CRUD for food_items
|       |   |-- MealDAO.java             # [Member 2] Transactional meal persistence
|       |   |-- HistoryDAO.java          # [Member 4] Analytical SQL queries (SUM, JOIN)
|       |
|       |-- service/                     # Business Logic Layer
|       |   |-- FoodService.java         # [Member 1] Food search, sorting & validation
|       |   |-- MealService.java         # [Member 2] Meal composition & rules
|       |   |-- NutritionService.java    # [Member 3] Macro scaling & percentage math
|       |   |-- HistoryService.java      # [Member 4] Daily nutrition aggregations
|       |
|       |-- ui/                          # Presentation Layer (Java Swing)
|       |   |-- MainFrame.java           # [Member 4] Main application window & navigation
|       |   |-- FoodManagementPanel.java # [Member 1] Food CRUD table & search GUI
|       |   |-- MealCreationPanel.java   # [Member 2] Interactive meal builder GUI
|       |   |-- NutritionDashboardPanel.java # [Member 3] Daily metrics & macro breakdown
|       |   |-- MealHistoryPanel.java    # [Member 4] Historical calendar log GUI
|       |
|       |-- utils/                       # Shared Utilities
|           |-- ValidationUtils.java     # User input sanitization
|           |-- DateUtils.java           # LocalDate to SQL Date conversions
|           |-- UIConstants.java         # Color palette & font styles
```

The food catalog extends the existing `FoodItem`, `FoodDAO`, and `FoodService` rather
than creating a second food table or parallel CRUD API. Food categories, optional
brand/barcode metadata, and saved manual barcode lookups are stored in MySQL. The
DAO adds the required columns and tables on first use without dropping existing
records; `database/schema.sql` also contains the complete schema for a fresh database.
Manual lookup is available on the Food Catalog page and in the desktop **Barcode
Lookup** tab. It uses typed barcode numbers, not a camera.

---

## 🚀 Setup & Execution Guide

### 1. Database Initialization
Make sure you have MySQL installed and running locally. Run the setup script using MySQL CLI or MySQL Workbench:

```bash
mysql -u root -p < database/schema.sql
```

The schema creates `users` and `user_profiles` when missing, preserves existing food and meal records, and migrates earlier `USER` accounts to `STUDENT`. New registrations receive the `STUDENT` role and cannot assign themselves administrator access.

Connection parameters in `DBConnection.java`:
- Host: `localhost:3306`
- Database: `nutritrack_db`
- Default User: `root`
- Password: set `NUTRITRACK_DB_PASSWORD` to the password for your MySQL account. No database password is hard-coded.
- Optional overrides: `NUTRITRACK_DB_USER` and `NUTRITRACK_DB_URL`

For PowerShell, set these in the terminal before launching the app:

```powershell
$env:NUTRITRACK_DB_USER = "root"
$env:NUTRITRACK_DB_PASSWORD = "your_mysql_password"
```

Alternatively, put `NUTRITRACK_DB_URL`, `NUTRITRACK_DB_USER`, and `NUTRITRACK_DB_PASSWORD` in the ignored `.env` file at the project root or `src/nutritrack/database/.env`.

If you start the app from an IDE, add the same names and values to its Run/Debug environment variables. You can also pass them as Java system properties with `-DNUTRITRACK_DB_USER=...` and `-DNUTRITRACK_DB_PASSWORD=...`.

### 2. MySQL Connector
MySQL Connector/J is included at `lib/mysql-connector-j-26.10.0.jar` and is added by the launch scripts.
Keep that jar available when launching from an IDE or command line.

### 3. Configure the MySQL login
Copy `.env.example` to `.env` and set your local MySQL password. `.env` is ignored by Git.
The application also accepts `NUTRITRACK_DB_URL`, `NUTRITRACK_DB_USER`, and
`NUTRITRACK_DB_PASSWORD` as environment variables or Java system properties.

### 4. Optional USDA Food Search

The Food Catalog can search USDA FoodData Central and fill the form for review. Searching and loading details do not write to MySQL; click **Add Food Item** to save. Get a personal API key from [USDA FoodData Central](https://fdc.nal.usda.gov/api-guide/), then set it in the same PowerShell window used to launch NutriTrack:

```powershell
$env:USDA_API_KEY = "your_data_gov_api_key"
```

Restart NutriTrack after setting the variable. The key is read only by the Java backend and must not be placed in browser code or committed to Git. If it is not configured or the service is unavailable, the catalog remains available for manual entry.

For Windows or IDE runs, NutriTrack also reads a root-level file named `USDA_API_KEY`. Put either the raw key on one line or `USDA_API_KEY=your_key` in that file. The environment variable takes precedence; `USDA_API_KEY.local` is retained as a fallback for existing setups. Both key files are ignored by Git. The launchers start from the project root, so no code changes are needed to switch between these local configuration options.

### 5. Compile & Run Phase 0 Verification
```bash
# Compile all source files
javac -d bin -sourcepath src $(find src -name "*.java")

# Run Phase 0 verification suite
java -cp bin nutritrack.Phase0Verification
```

Run Member 2's meal and food/barcode verification checks:

```powershell
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.Member2Verification
```

The food checks use an isolated in-memory DAO. To additionally verify writes and
persistence against the configured MySQL database, pass `--database`:

```powershell
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.Member2Verification --database
```

Run the local USDA mock verification (no API key or MySQL connection needed):

```powershell
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.USDAApiVerification
```

## Run the two integrated interfaces

The desktop and browser launch separately. Both use the same Java services, DAOs,
`DBConnection`, and MySQL database. Before launching, configure `.env` or set the
database environment variables described above, then run `database/schema.sql`
once against `nutritrack_db` to create or add missing tables. The schema uses
additive `CREATE TABLE IF NOT EXISTS` statements and does not drop existing records.

**Swing desktop:**

```powershell
.\run-desktop.bat
```

**Web browser:**

```powershell
.\run-web.bat
```

Open **http://localhost:8081/**, register an account, then sign in. To use another
port, set `$env:NUTRITRACK_WEB_PORT = "8082"` before `.\run-web.bat` and open
`http://localhost:8082/`. The browser server protects dashboard pages and API
requests with a server-side session. `Start NutriTrack Web App.bat` is an alias for
the web-only launcher. `NutriTrackApp` is the desktop entry point and
`NutriTrackServer` is the integrated web entry point.

Desktop navigation includes Food Catalog, Barcode Lookup, Meal Builder, Nutrition
Dashboard and its health tools, Meal History, Reports, Weekly Planner, and My
Profile. Account Management appears for active administrators. The browser
dashboard includes Food Catalog, Meal Builder, Nutrition Dashboard, Meal History,
Weekly Planner, BMI and weight tracking, recommendations, reports, and profile.
Both interfaces read and write food and consumed meal data in the same MySQL tables.
BMI uses `BMIService`; browser weight history uses `WeightHistoryDAO`.
Food records, consumed meals, planner entries, water logs and planner goals are
currently shared across signed-in accounts because those existing tables are not
user-scoped. Account/profile data and weight history are user-scoped.

For first-time setup, register an account and promote it once with MySQL Workbench:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'your-email@example.com';
```

---

## Standalone Member 3 demo

`web/member3.html` remains a standalone local-storage demo. Use the integrated
desktop or dashboard launchers above for features that must share Java services
and MySQL data across interfaces.

In PowerShell, from the project folder, run:

```powershell
python -m http.server 8000 --directory web
```

Open <http://127.0.0.1:8000/member3.html> in Chrome or Edge. Stop the local server with `Ctrl+C`. You may also open `web/member3.html` directly, though a local server gives the most consistent browser storage behavior.

Food nutrition values are approximate reference values per serving. The Member 3 page has no API requests or database connection.

## 👥 Team Workload & Ownership

| Member | Module | Key Responsibilities |
| :--- | :--- | :--- |
| **Member 1** | Food Management | `FoodItem`, `FoodDAO`, `FoodService`, `FoodManagementPanel` |
| **Member 2** | Meal Management | `Meal`, `MealItem`, `MealDAO`, `MealService`, `MealCreationPanel` |
| **Member 3** | Nutrition Engine | `Nutrition`, `NutritionService`, `NutritionDashboardPanel` |
| **Member 4** | DB & Integration | `DBConnection`, `HistoryDAO`, `HistoryService`, `MainFrame`, `MealHistoryPanel` |

## Weekly planner, tracking and reports

The integrated app now includes a weekly meal planner (Monday through Sunday), scheduled Breakfast, Lunch, Dinner and Snacks slots with editable times and multiple catalog foods, and removal of individual planned items. Planned meals are **not** automatically recorded as consumed. Use Meal Builder to record meals actually eaten.

### Existing database upgrade

Run the updated **database/schema.sql** once in MySQL Workbench (or the MySQL CLI). The script uses CREATE TABLE IF NOT EXISTS and keeps existing food and meal records. It creates:

| Table | Purpose |
| --- | --- |
| meal_plans | Unique date + meal-type slot with a scheduled time |
| meal_plan_items | Foods and quantities belonging to a slot |
| water_intake | Individual dated water logs in milliliters |
| daily_nutrition_goals | Energy, macro and water targets keyed by date |

The desktop **Weekly Planner** tab includes scheduling, water tracking, goals and food suggestions. In the browser at http://localhost:8081/ use **Weekly Planner** and **Reports**. The web report supports daily, weekly, monthly and custom date ranges (maximum 366 days), totals, a daily breakdown including water, and CSV export. The original desktop Reports tab remains available.

Personal targets must be entered by the user; there are no prescribed defaults. Suggestions are catalog-based, ranked by the selected macronutrient per standard serving. Auto focus compares logged macros to saved personal goals; alternatives compare the selected nutrient per equal quantity and matching serving unit. They do not claim a food is universally healthier.

### New Java files
- PlannerDAO.java: JDBC prepared statements and transactional slot/item persistence.
- PlannerService.java: Monday-based week calculation and explainable food comparisons.
- PlannerPanel.java: Swing interface for schedule, water, goals and suggestions.
- PlannerHandler.java: HTTP endpoints for the planner and reporting/CSV.
- PlannerVerification.java: dependency-free checks.

### Verification
Compile as above and run:
```powershell
java -cp bin nutritrack.PlannerVerification
```

With MySQL configured, verify the full workflow:
1. Add a catalog food to each of the four slots, change a time, and remove an item.
2. Select another week, then return and confirm persisted entries.
3. Record water, save personal daily goals and reload the selected date.
4. Record an actual meal via Meal Builder, then confirm that history and actuals update independently from planned meals.
5. Generate a weekly report and export CSV. Confirm daily counts, nutrition totals, and water amounts.
6. Confirm a recommendation using the catalog and compare an alternative using equal serving units.
