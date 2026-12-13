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

### 5. Run the integrated web application

From the project root in PowerShell, compile the Java sources and start the single web server:

```powershell
$javaFiles = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d bin $javaFiles
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackServer
```

Keep that terminal open and visit **http://localhost:8081/**. The first page is the NutriTrack login screen. Register an account, then sign in to open the dashboard. A server-side session protects the dashboard pages and food, meal, nutrition, and history APIs; use Logout to end the session. The Food Catalog, Meal Builder, Nutrition Dashboard, and Meal History use the same server and database. Configure `NUTRITRACK_DB_USER` and `NUTRITRACK_DB_PASSWORD` in the same PowerShell terminal before starting Java if your MySQL login is different from the local defaults. Do not start the separate `Member2MealServer` or `Member3NutritionServer` for this integrated web app.

The desktop now opens Member 1 sign-in first. The existing Food Catalog, Barcode Lookup, Meal Builder, Nutrition Dashboard, and Meal History remain in the authenticated desktop session. My Profile is available to users, and Account Management is visible to active ADMIN users only. For first-time setup, register an account and promote it once with MySQL Workbench:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'your-email@example.com';
```

The Start NutriTrack Web App launcher compiles the integrated source tree before starting the application.

Other members can replace or add a screen using the reusable integration hook on `MainFrame`:

```java
mainFrame.registerModule("bmi", "BMI & Health Tracker", new BmiTrackerPanel());
```

The existing food, barcode, nutrition, meal, and history panels are connected. BMI & Health Tracker and Recommendations remain navigation placeholders until those panels are supplied. Reports currently opens the existing meal-history panel.

---

## Standalone browser-based Member 3 module

The Member 3 website is a standalone HTML, CSS, and vanilla JavaScript app. It does not use MySQL, Java, a login, or external libraries. Meals, daily reference goals, and weight entries are saved in this browser's LocalStorage and remain after refresh in the same browser profile.

In PowerShell, from the project folder, run:

```powershell
python -m http.server 8000 --directory web
```

Open <http://127.0.0.1:8000/member3.html> in Chrome or Edge. Stop the local server with `Ctrl+C`. You may also open `web/member3.html` directly, though a local server gives the most consistent browser storage behavior.

Food nutrition values are approximate reference values per serving. The Member 3 page has no API requests or database connection. The Java desktop application and other team members' modules remain separate and retain their existing database setup below.

## 👥 Team Workload & Ownership

| Member | Module | Key Responsibilities |
| :--- | :--- | :--- |
| **Member 1** | Food Management | `FoodItem`, `FoodDAO`, `FoodService`, `FoodManagementPanel` |
| **Member 2** | Meal Management | `Meal`, `MealItem`, `MealDAO`, `MealService`, `MealCreationPanel` |
| **Member 3** | Nutrition Engine | `Nutrition`, `NutritionService`, `NutritionDashboardPanel` |
| **Member 4** | DB & Integration | `DBConnection`, `HistoryDAO`, `HistoryService`, `MainFrame`, `MealHistoryPanel` |
 main
