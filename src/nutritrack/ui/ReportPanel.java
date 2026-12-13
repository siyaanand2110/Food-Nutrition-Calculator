package nutritrack.ui;

import nutritrack.model.NutritionReport;
import nutritrack.service.ReportService;
import nutritrack.utils.CSVReportExporter;
import nutritrack.utils.UIConstants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

/** Daily, weekly, monthly and custom-range nutrition reports. */
public class ReportPanel extends JPanel {
    private final ReportService service = new ReportService();
    private final JComboBox<String> period = new JComboBox<>(new String[]{"Daily", "Weekly", "Monthly", "Custom"});
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField endDateField = new JTextField(LocalDate.now().toString(), 10);
    private final JLabel summary = new JLabel("Choose a period and click Generate Report.");
    private NutritionReport currentReport;

    public ReportPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UIConstants.BACKGROUND_COLOR);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false);
        controls.add(new JLabel("Report:"));
        controls.add(period);
        controls.add(new JLabel("Date (YYYY-MM-DD):"));
        controls.add(dateField);
        controls.add(new JLabel("End date (custom only):"));
        controls.add(endDateField);
        JButton generate = new JButton("Generate Report");
        generate.addActionListener(e -> generateReport());
        controls.add(generate);

        JPanel center = new JPanel(new GridLayout(2, 2, 12, 12));
        center.setOpaque(false);
        center.add(metricCard("Meals recorded", "meals"));
        center.add(metricCard("Calories", "kcal"));
        center.add(metricCard("Protein", "g"));
        center.add(metricCard("Carbohydrates / Fats", "g"));

        add(controls, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        summary.setFont(UIConstants.FONT_SUBTITLE);
        bottom.add(summary, BorderLayout.CENTER);
        JButton export = new JButton("Export CSV");
        export.addActionListener(e -> exportReport());
        bottom.add(export, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel metricCard(String title, String unit) {
        JPanel card = new JPanel(new BorderLayout(4, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UIConstants.BORDER_COLOR),
            new EmptyBorder(18, 18, 18, 18)));
        JLabel heading = new JLabel(title);
        heading.setFont(UIConstants.FONT_BOLD);
        JLabel value = new JLabel("-- " + unit);
        value.setFont(UIConstants.FONT_METRIC_VALUE);
        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.putClientProperty("valueLabel", value);
        return card;
    }

    private void generateReport() {
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            String selected = (String) period.getSelectedItem();
            if ("Weekly".equals(selected)) currentReport = service.getWeeklyReport(date);
            else if ("Monthly".equals(selected)) currentReport = service.getMonthlyReport(YearMonth.from(date));
            else if ("Custom".equals(selected))
                currentReport = service.getCustomReport(date, LocalDate.parse(endDateField.getText().trim()));
            else currentReport = service.getDailyReport(date);

            updateCard(0, currentReport.getMealCount() + " meals");
            updateCard(1, String.format("%.1f kcal", currentReport.getCalories()));
            updateCard(2, String.format("%.1f g", currentReport.getProtein()));
            updateCard(3, String.format("%.1f g / %.1f g",
                currentReport.getCarbs(), currentReport.getFats()));
            summary.setText("Period: " + currentReport.getStartDate() + " to " +
                currentReport.getEndDate() + " | Carbs / Fats");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid date(s) and check the database. " +
                ex.getMessage(), "Report Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateCard(int index, String value) {
        JPanel center = (JPanel) getComponent(1);
        JPanel card = (JPanel) center.getComponent(index);
        JLabel label = (JLabel) card.getClientProperty("valueLabel");
        label.setText(value);
    }

    private void exportReport() {
        if (currentReport == null) {
            JOptionPane.showMessageDialog(this, "Generate a report before exporting.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("nutrition-report.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                CSVReportExporter.export(currentReport, chooser.getSelectedFile().toPath());
                JOptionPane.showMessageDialog(this, "CSV report saved successfully.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not save CSV: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
