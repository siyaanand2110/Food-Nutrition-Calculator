package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import nutritrack.model.DailyNutrition;
import nutritrack.model.Nutrition;
import nutritrack.service.NutritionAnalyticsService;
import nutritrack.utils.UIConstants;

/** Weekly/monthly aggregates, macro trends, date-wise table and a native Java2D chart. */
public class NutritionAnalyticsPanel extends JPanel {
    private final NutritionAnalyticsService service=new NutritionAnalyticsService();
    private final JLabel summary=new JLabel("Loading analytics…"),status=new JLabel(" ");
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"Date","Calories","Protein (g)","Carbs (g)","Fat (g)"},0){public boolean isCellEditable(int r,int c){return false;}};
    private final CaloriesChart chart=new CaloriesChart();
    public NutritionAnalyticsPanel(){setLayout(new BorderLayout(10,10));setBackground(UIConstants.BACKGROUND_COLOR);setBorder(new EmptyBorder(18,20,18,20));JLabel title=new JLabel("Weekly & Monthly Analytics");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);add(title,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout(10,10));center.setOpaque(false);summary.setFont(UIConstants.FONT_SUBTITLE);center.add(summary,BorderLayout.NORTH);
        JPanel lower=new JPanel(new GridLayout(1,2,10,10));lower.setOpaque(false);lower.add(chart);JTable table=new JTable(model);table.setRowHeight(23);lower.add(new JScrollPane(table));center.add(lower,BorderLayout.CENTER);add(center,BorderLayout.CENTER);status.setForeground(UIConstants.TEXT_MUTED);add(status,BorderLayout.SOUTH);refresh();}
    private void refresh(){try{LocalDate today=LocalDate.now(),monday=today.with(java.time.DayOfWeek.MONDAY);Nutrition current=service.currentWeek(today),previous=service.previousWeek(today),month=service.monthly(YearMonth.from(today));double thisAvg=current.getTotalCalories()/7.0,prevAvg=previous.getTotalCalories()/7.0;
            summary.setText(String.format("<html>This week avg %.1f kcal/day; previous week %.1f kcal/day.<br>Weekly macros P %.1f/%.1fg · C %.1f/%.1fg · F %.1f/%.1fg (current/previous).<br>%s total: %.1f kcal · P %.1fg · C %.1fg · F %.1fg.</html>",thisAvg,prevAvg,current.getTotalProtein(),previous.getTotalProtein(),current.getTotalCarbs(),previous.getTotalCarbs(),current.getTotalFats(),previous.getTotalFats(),YearMonth.from(today),month.getTotalCalories(),month.getTotalProtein(),month.getTotalCarbs(),month.getTotalFats()));
            List<DailyNutrition> days=service.dateWise(today.minusDays(29),today);model.setRowCount(0);for(DailyNutrition d:days){Nutrition n=d.getNutrition();model.addRow(new Object[]{d.getDate(),n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()});}chart.setDays(days);status.setText("30-day date-wise records loaded from MySQL. Meal totals are date-wide because meals has no user_id.");
        }catch(RuntimeException ex){model.setRowCount(0);summary.setText("Analytics unavailable");status.setText(ex.getMessage());chart.setDays(null);}}
    private static class CaloriesChart extends JPanel {
        private List<DailyNutrition> days;CaloriesChart(){setBackground(Color.WHITE);setBorder(BorderFactory.createTitledBorder("Daily calories · recent 30 days"));}
        void setDays(List<DailyNutrition> values){days=values;repaint();}
        @Override protected void paintComponent(Graphics g){super.paintComponent(g);if(days==null||days.isEmpty()){g.setColor(UIConstants.TEXT_MUTED);g.drawString("No recorded days to chart",18,42);return;}Graphics2D g2=(Graphics2D)g.create();g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int left=42,bottom=getHeight()-36,top=24,width=Math.max(1,getWidth()-left-18),height=Math.max(1,bottom-top);double max=1;for(DailyNutrition d:days)max=Math.max(max,d.getNutrition().getTotalCalories());g2.setColor(new Color(229,224,237));g2.drawLine(left,bottom,left+width,bottom);g2.setColor(UIConstants.TEXT_MUTED);g2.drawString(String.format("%.0f",max),5,top+5);int slot=Math.max(1,width/days.size());for(int i=0;i<days.size();i++){int barH=(int)(days.get(i).getNutrition().getTotalCalories()/max*(height-8));int x=left+i*slot;g2.setColor(UIConstants.PRIMARY_COLOR);g2.fillRoundRect(x,bottom-barH,Math.max(3,slot-3),barH,5,5);}g2.setColor(UIConstants.TEXT_MUTED);g2.drawString("Older dates → recent dates",left,bottom+22);g2.dispose();}
    }
}
