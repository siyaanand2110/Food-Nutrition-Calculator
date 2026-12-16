package nutritrack.service;

import nutritrack.database.ReportDAO;
import nutritrack.model.NutritionReport;
import java.time.LocalDate;
import java.time.YearMonth;

/** Validates reporting periods and obtains nutrition summaries. */
public class ReportService {
    private final ReportDAO reportDAO;
    public ReportService() { this(new ReportDAO()); }
    public ReportService(ReportDAO reportDAO) {
        if (reportDAO == null) throw new IllegalArgumentException("ReportDAO cannot be null.");
        this.reportDAO = reportDAO;
    }
    public NutritionReport getDailyReport(LocalDate date) {
        if (date == null) date = LocalDate.now();
        return reportDAO.getReport(date, date);
    }
    public NutritionReport getWeeklyReport(LocalDate anyDayInWeek) {
        if (anyDayInWeek == null) anyDayInWeek = LocalDate.now();
        LocalDate start = anyDayInWeek.with(java.time.DayOfWeek.MONDAY);
        return reportDAO.getReport(start, start.plusDays(6));
    }
    public NutritionReport getMonthlyReport(YearMonth month) {
        if (month == null) month = YearMonth.now();
        return reportDAO.getReport(month.atDay(1), month.atEndOfMonth());
    }
    public NutritionReport getCustomReport(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start))
            throw new IllegalArgumentException("End date must be on or after start date.");
        return reportDAO.getReport(start, end);
    }
}
