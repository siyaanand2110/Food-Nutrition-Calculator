# Member 1: User Management

Member 1 is integrated into the main NutriTrack source tree under `src/nutritrack/usermanagement`. Its login screen launches the existing desktop application, sharing the team's database connection, Food Catalog, Barcode Lookup, Meal Builder, nutrition dashboard, and meal history.

There is one Java source tree and one database schema. Run `../database/schema.sql` from the repository root to create or safely upgrade the database. The schema preserves existing food and meal records and migrates earlier `USER` accounts to the `STUDENT` role.

From this folder, compile the integrated Java 17 application with Maven:

```powershell
mvn clean package
```

To launch the app with its local MySQL Connector/J driver, return to the repository root and run `Start NutriTrack Web App.bat`. The main entry point is `nutritrack.NutriTrackApp`; `nutritrack.NutriTrackServer` delegates to it. Configure database access with `NUTRITRACK_DB_URL`, `NUTRITRACK_DB_USER`, and `NUTRITRACK_DB_PASSWORD`, or put those keys in the ignored `.env` file at the repository root or `src/nutritrack/database/.env`.

Registration creates `STUDENT` accounts only. To bootstrap the first administrator, register the account, run `UPDATE users SET role='ADMIN' WHERE email='your-email@example.com';` once in MySQL Workbench, then sign in again. Subsequent role changes can be made in Account Management. Passwords are salted and PBKDF2 hashed; users can change their password from My Profile.
