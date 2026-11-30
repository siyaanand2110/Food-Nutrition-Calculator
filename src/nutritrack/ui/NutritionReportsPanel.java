package nutritrack.ui;

import java.awt.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.database.NutritionDAO;
import nutritrack.model.Nutrition;
import nutritrack.service.NutritionReportService;
import nutritrack.utils.UIConstants;

/** Generates date-range CSV reports from current database aggregates. */
public class NutritionReportsPanel extends JPanel {
    private final NutritionReportService reports=new NutritionReportService();private final NutritionDAO dao=new NutritionDAO();
    private final JComboBox<String> period=new JComboBox<>(new String[]{"Daily","Weekly","Monthly"});private final JTextField date=new JTextField(LocalDate.now().toString(),12);
    private final JTextArea preview=new JTextArea(16,60);private final JLabel status=new JLabel("Reports use actual database data; no demo rows are added.");
    public NutritionReportsPanel(){setLayout(new BorderLayout(10,10));setBackground(UIConstants.BACKGROUND_COLOR);setBorder(new EmptyBorder(20,22,20,22));JLabel title=new JLabel("Nutrition Reports");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);add(title,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout(10,10));center.setOpaque(false);JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT));controls.setBackground(Color.WHITE);controls.add(new JLabel("Period"));controls.add(period);controls.add(new JLabel("Date (YYYY-MM-DD)"));controls.add(date);JButton generate=new JButton("Generate preview"),export=new JButton("Export CSV…");generate.addActionListener(e->generate());export.addActionListener(e->export());controls.add(generate);controls.add(export);center.add(controls,BorderLayout.NORTH);
        preview.setEditable(false);preview.setFont(new Font(Font.MONOSPACED,Font.PLAIN,13));preview.setBorder(new EmptyBorder(10,10,10,10));center.add(new JScrollPane(preview),BorderLayout.CENTER);add(center,BorderLayout.CENTER);status.setForeground(UIConstants.TEXT_MUTED);add(status,BorderLayout.SOUTH);}
    private String createReport()throws Exception{String type=(String)period.getSelectedItem();LocalDate selected=LocalDate.parse(date.getText().trim());if("Weekly".equals(type))return reports.weeklyCsv(selected);if("Monthly".equals(type))return reports.monthlyCsv(YearMonth.from(selected));Nutrition actual=dao.getDailyNutrition(selected);return reports.dailyCsv(selected,actual,null);}
    private void generate(){try{preview.setText(createReport());status.setText("Report generated from MySQL. Scope limitations are noted in the report.");}catch(Exception ex){status.setText("Could not generate report: "+ex.getMessage());}}
    private void export(){try{String csv=createReport();JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new java.io.File("nutrition-report.csv"));if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;reports.export(chooser.getSelectedFile().toPath(),csv);preview.setText(csv);status.setText("CSV report saved.");}catch(Exception ex){status.setText("Could not export report: "+ex.getMessage());}}
}
