package nutritrack.utils;

import nutritrack.model.NutritionReport;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/** Exports a nutrition summary using Java's built-in file handling. */
public final class CSVReportExporter {
    private CSVReportExporter() { }
    public static void export(NutritionReport report, File file) throws IOException {
        if (report == null || file == null) throw new IllegalArgumentException("Report and file are required.");
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("Start Date,End Date,Meals,Calories (kcal),Protein (g),Carbs (g),Fats (g)");
            writer.newLine();
            writer.write(String.format(java.util.Locale.US, "%s,%s,%d,%.2f,%.2f,%.2f,%.2f",
                report.getStartDate(), report.getEndDate(), report.getMealCount(),
                report.getCalories(), report.getProtein(), report.getCarbs(), report.getFats()));
            writer.newLine();
        }
    }
}
