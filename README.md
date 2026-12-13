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

---

## 🚀 Setup & Execution Guide

### 1. Database Initialization
Make sure you have MySQL installed and running locally. Run the setup script using MySQL CLI or MySQL Workbench:

```bash
mysql -u root -p < database/schema.sql
```

Default connection parameters in `DBConnection.java`:
- Host: `localhost:3306`
- Database: `nutritrack_db`
- Default User: `root`
- Password: set `NUTRITRACK_DB_PASSWORD` to the password for your MySQL account. The app does not assume a default password.
- Optional overrides: `NUTRITRACK_DB_USER` and `NUTRITRACK_DB_URL`

For PowerShell, set these in the terminal before launching the app:

```powershell
$env:NUTRITRACK_DB_USER = "root"
$env:NUTRITRACK_DB_PASSWORD = "your_mysql_password"
```

If you start the app from an IDE, add the same names and values to its Run/Debug environment variables. You can also pass them as Java system properties with `-DNUTRITRACK_DB_USER=...` and `-DNUTRITRACK_DB_PASSWORD=...`.

### 2. Required External Library
Download and include the **MySQL Connector/J** driver jar (version `8.0.x` or `9.x`):
- [Download MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/)
- Place `mysql-connector-j-8.x.x.jar` in a `lib/` folder or add it to your IDE's classpath.

### 3. Optional USDA Food Search

The Food Catalog can search USDA FoodData Central and fill the form for review. Searching and loading details do not write to MySQL; click **Add Food Item** to save. Get a personal API key from [USDA FoodData Central](https://fdc.nal.usda.gov/api-guide/), then set it in the same PowerShell window used to launch NutriTrack:

```powershell
$env:USDA_API_KEY = "your_data_gov_api_key"
```

Restart NutriTrack after setting the variable. The key is read only by the Java backend and must not be placed in browser code or committed to Git. If it is not configured or the service is unavailable, the catalog remains available for manual entry.

For Windows or IDE runs, copy `USDA_API_KEY.local.example` to `USDA_API_KEY.local` in the project root, then replace `PASTE_FRESH_KEY_HERE` with your own key. NutriTrack checks the environment first, then this optional local file. `USDA_API_KEY.local` is ignored by Git, so never force-add or commit it. The launcher also loads it before starting the desktop and browser app.

### 4. Compile & Run Phase 0 Verification
```bash
# Compile all source files
javac -d bin -sourcepath src $(find src -name "*.java")

# Run Phase 0 verification suite
java -cp bin nutritrack.Phase0Verification
```

Run the local USDA mock verification (no API key or MySQL connection needed):

```powershell
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.USDAApiVerification
```

### 5. Run the integrated web application

From the project root in PowerShell, compile the Java sources and start the single web server:

```powershell
$javaFiles = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d bin $javaFiles
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackServer
```

Keep that terminal open and visit **http://localhost:8081/**. The Food Catalog, Meal Builder, Nutrition Dashboard, and Meal History use the same server and database. Configure `NUTRITRACK_DB_USER` and `NUTRITRACK_DB_PASSWORD` in the same PowerShell terminal before starting Java if your MySQL login is different from the local defaults. Do not start the separate `Member2MealServer` or `Member3NutritionServer` for this integrated web app.

---

## 👥 Team Workload & Ownership

| Member | Module | Key Responsibilities |
| :--- | :--- | :--- |
| **Member 1** | Food Management | `FoodItem`, `FoodDAO`, `FoodService`, `FoodManagementPanel` |
| **Member 2** | Meal Management | `Meal`, `MealItem`, `MealDAO`, `MealService`, `MealCreationPanel` |
| **Member 3** | Nutrition Engine | `Nutrition`, `NutritionService`, `NutritionDashboardPanel` |
| **Member 4** | DB & Integration | `DBConnection`, `HistoryDAO`, `HistoryService`, `MainFrame`, `MealHistoryPanel` |
 main

## Weekly planner, tracking and reports

The integrated app now includes a weekly meal planner (Monday through Sunday), scheduled Breakfast, Lunch, Dinner and Snacks slots with editable times and multiple catalog foods, and removal of individual planned items. Planned meals are **not** automatically recorded as consumed. Use Meal Builder to record meals actually eaten.

### Existing database upgrade

Run the updated **database/schema.sql** once in MySQL Workbench (or the MySQL CLI). The script uses CREATE TABLE IF NOT EXISTS and keeps existing food and meal records. It creates:

| Table | Purpose |
| --- | --- |
| meal_plans | Unique date + meal-type slot with a scheduled time |
| meal_plan_items | Foods and quantities belonging to a slot |
| water_intake | Individual dated water logs in milliliters |
| daily_nutrition_goals | Personal energy, macro and water goals for each date |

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
