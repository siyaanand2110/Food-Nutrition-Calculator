# Member 4 additions – NutriTrack

These additions are based on the uploaded repository's existing architecture and use only Core Java, Swing, JDBC and MySQL.

## Existing Member 4 files (already in the repository)
- `src/nutritrack/database/DBConnection.java`
- `src/nutritrack/database/HistoryDAO.java`
- `src/nutritrack/service/HistoryService.java`
- `src/nutritrack/ui/MainFrame.java`
- `src/nutritrack/ui/MealHistoryPanel.java`

Do not create duplicates of these.

## New files added
- `src/nutritrack/model/NutritionReport.java`
- `src/nutritrack/database/ReportDAO.java`
- `src/nutritrack/service/ReportService.java`
- `src/nutritrack/utils/CSVReportExporter.java`
- `src/nutritrack/ui/ReportPanel.java`

`MainFrame.java` is updated to add a Reports tab. No new SQL table is required: reports aggregate existing `meals` and `meal_items` records.

## Run
1. Run `database/schema.sql` in MySQL if the database has not been created.
2. Configure `NUTRITRACK_DB_USER` and `NUTRITRACK_DB_PASSWORD` as described in the root README.
3. Compile the project with the existing MySQL Connector/J jar on the classpath.
4. Launch `nutritrack.NutriTrackApp`.
5. Open the Reports tab, select Daily, Weekly, Monthly or Custom, then Generate Report. Use Export CSV to save the summary.

## Notes
- Weekly reports run Monday through Sunday.
- Monthly reports use the full calendar month of the selected date.
- CSV export uses Java standard file handling; no extra library is needed.
- The existing app uses `MainFrame` Swing tabs. This update follows that design instead of inventing a separate navigation system.
