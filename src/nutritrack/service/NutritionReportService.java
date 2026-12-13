package nutritrack.service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import nutritrack.model.DailyGoals;
import nutritrack.model.DailyNutrition;
import nutritrack.model.Nutrition;

/** Builds and exports CSV reports using nutrition retrieved by analytics service. */
public class NutritionReportService {
    private final NutritionAnalyticsService analytics;
    public NutritionReportService() { this(new NutritionAnalyticsService()); }
    public NutritionReportService(NutritionAnalyticsService analytics) { this.analytics=analytics; }
    public String dailyCsv(LocalDate date, Nutrition actual, DailyGoals goals) {
        if (date==null || actual==null) throw new IllegalArgumentException("Report date and nutrition values are required.");
        StringBuilder b=new StringBuilder("Report generated, ").append(LocalDate.now()).append("\r\n");
        b.append("Period,Date\r\nDaily,").append(date).append("\r\n\r\nNutrient,Actual,Goal\r\n");
        append(b,"Calories (kcal)",actual.getTotalCalories(),goals==null?null:goals.getCalories());
        append(b,"Protein (g)",actual.getTotalProtein(),goals==null?null:goals.getProtein());
        append(b,"Carbohydrates (g)",actual.getTotalCarbs(),goals==null?null:goals.getCarbohydrates());
        append(b,"Fat (g)",actual.getTotalFats(),goals==null?null:goals.getFats());
        if(goals==null)b.append("Goal comparison,Unavailable: no authenticated user goal was supplied\r\n");
        b.append("Scope,Date-wide meal total; meals table has no user_id\r\n");
        return b.toString();
    }
    public String weeklyCsv(LocalDate weekStart) { LocalDate start=weekStart.with(java.time.DayOfWeek.MONDAY); return rangeCsv("Weekly",start,start.plusDays(6)); }
    public String monthlyCsv(YearMonth month) { return rangeCsv("Monthly",month.atDay(1),month.atEndOfMonth()); }
    private String rangeCsv(String label,LocalDate from,LocalDate to) {
        List<DailyNutrition> days=analytics.dateWise(from,to);
        StringBuilder b=new StringBuilder("Report generated,").append(LocalDate.now()).append("\r\nPeriod,").append(label).append("\r\nScope,Date-wide meal totals; meals table has no user_id\r\nGoal comparison,Unavailable until meal records are linked to a user\r\n\r\nDate,Calories (kcal),Protein (g),Carbohydrates (g),Fat (g),Goal calories,Goal protein,Goal carbohydrates,Goal fat\r\n");
        for(DailyNutrition d:days){Nutrition n=d.getNutrition();b.append(d.getDate()).append(',').append(n.getTotalCalories()).append(',').append(n.getTotalProtein()).append(',').append(n.getTotalCarbs()).append(',').append(n.getTotalFats()).append(",N/A,N/A,N/A,N/A\r\n");}
        return b.toString();
    }
    public void export(Path destination,String csv)throws IOException {
        if(destination==null||csv==null)throw new IllegalArgumentException("Choose a report file.");
        try(BufferedWriter writer=Files.newBufferedWriter(destination,StandardCharsets.UTF_8)){writer.write(csv);}
    }
    private void append(StringBuilder b,String name,double actual,Double goal){b.append(name).append(',').append(actual).append(',').append(goal==null?"N/A":goal).append("\r\n");}
}
