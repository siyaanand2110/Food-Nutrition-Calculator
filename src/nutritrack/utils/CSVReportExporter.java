package nutritrack.utils;

import nutritrack.model.NutritionReport;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Exports a nutrition summary using Java's built-in file handling. */
public final class CSVReportExporter {
    private CSVReportExporter() { }
    public static void export(NutritionReport report, Path file) throws IOException {
        if (report == null || file == null) throw new IllegalArgumentException("Report and file are required.");
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("Start Date,End Date,Meals,Calories (kcal),Protein (g),Carbs (g),Fats (g)");
            writer.newLine();
            writer.write(String.format(java.util.Locale.US, "%s,%s,%d,%.2f,%.2f,%.2f,%.2f",
                report.getStartDate(), report.getEndDate(), report.getMealCount(),
                report.getCalories(), report.getProtein(), report.getCarbs(), report.getFats()));
            writer.newLine();
        }
    }
}
