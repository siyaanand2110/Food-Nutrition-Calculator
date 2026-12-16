package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.database.NutritionDAO;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.Nutrition;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.UIConstants;

/** Nutrition overview based on saved meal records, with clear disclosure of the current shared meal schema. */
public class NutritionInsightsPanel extends JPanel {
    private final NutritionDAO dao=new NutritionDAO();
    private final JPanel metrics=new JPanel(new GridLayout(1,4,12,0));
    private final JPanel meals=new JPanel(new GridLayout(1,4,12,0));
    private final JPanel insights=new JPanel();
    private final JLabel weeklySummary=new JLabel("Weekly summary loading…");
    public NutritionInsightsPanel(CurrentUserProvider user){
        setLayout(new BorderLayout());setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel content=new ResponsivePagePanel();content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));content.setOpaque(false);content.setAlignmentX(LEFT_ALIGNMENT);content.setMinimumSize(new Dimension(0,0));content.setMaximumSize(new Dimension(Integer.MAX_VALUE,Integer.MAX_VALUE));content.setBorder(new EmptyBorder(24,28,28,28));
        JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);JPanel titleBlock=new JPanel();titleBlock.setOpaque(false);titleBlock.setLayout(new BoxLayout(titleBlock,BoxLayout.Y_AXIS));
        JLabel title=new JLabel("Nutrition Insights");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);JLabel subtitle=new JLabel("Understand your eating patterns and improve your daily nutrition.");subtitle.setForeground(UIConstants.TEXT_MUTED);titleBlock.add(title);titleBlock.add(Box.createVerticalStrut(4));titleBlock.add(subtitle);header.add(titleBlock,BorderLayout.WEST);JLabel date=new JLabel(LocalDate.now().toString());date.setForeground(UIConstants.TEXT_MUTED);header.add(date,BorderLayout.EAST);
        header.setAlignmentX(LEFT_ALIGNMENT);metrics.setAlignmentX(LEFT_ALIGNMENT);content.add(header);content.add(Box.createVerticalStrut(18));metrics.setOpaque(false);content.add(metrics);content.add(Box.createVerticalStrut(18));
        JPanel week=card("Weekly nutrition summary");weeklySummary.setForeground(UIConstants.TEXT_PRIMARY);week.add(weeklySummary);week.setAlignmentX(LEFT_ALIGNMENT);content.add(week);content.add(Box.createVerticalStrut(14));
        content.add(sectionTitle("Meal insights"));content.add(Box.createVerticalStrut(8));meals.setOpaque(false);meals.setAlignmentX(LEFT_ALIGNMENT);content.add(meals);content.add(Box.createVerticalStrut(18));
        JPanel analytics=new JPanel(new GridLayout(1,2,12,0));analytics.setOpaque(false);JPanel macro=card("Macronutrient distribution");JPanel mealChart=card("Meal-wise calories");analytics.add(macro);analytics.add(mealChart);analytics.setAlignmentX(LEFT_ALIGNMENT);content.add(analytics);content.add(Box.createVerticalStrut(12));JPanel weekly=card("Daily calorie consumption · last 7 days");weekly.add(new SevenDayChart());weekly.setPreferredSize(new Dimension(800,190));weekly.setAlignmentX(LEFT_ALIGNMENT);content.add(weekly);content.add(Box.createVerticalStrut(16));
        content.add(sectionTitle("What the recorded data shows"));content.add(Box.createVerticalStrut(8));insights.setLayout(new BoxLayout(insights,BoxLayout.Y_AXIS));insights.setOpaque(false);insights.setAlignmentX(LEFT_ALIGNMENT);content.add(insights);content.add(Box.createVerticalStrut(10));
        JScrollPane scroll=new JScrollPane(content);scroll.setBorder(null);scroll.getViewport().setBackground(UIConstants.BACKGROUND_COLOR);scroll.getVerticalScrollBar().setUnitIncrement(18);add(scroll,BorderLayout.CENTER);
        refresh(macro,mealChart);
    }
    private JLabel sectionTitle(String text){JLabel l=new JLabel(text);l.setFont(UIConstants.FONT_SUBTITLE);l.setForeground(UIConstants.PRIMARY_DARK);l.setAlignmentX(LEFT_ALIGNMENT);return l;}
    private JPanel card(String title){JPanel p=Theme.card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(14,16,14,16));JLabel h=new JLabel(title);h.setFont(UIConstants.FONT_BOLD);h.setForeground(UIConstants.PRIMARY_DARK);h.setHorizontalAlignment(SwingConstants.LEFT);h.setAlignmentX(LEFT_ALIGNMENT);h.setMaximumSize(new Dimension(Integer.MAX_VALUE,h.getPreferredSize().height));p.add(h);p.add(Box.createVerticalStrut(8));p.setAlignmentX(LEFT_ALIGNMENT);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,220));return p;}
    private void refresh(JPanel macroCard,JPanel mealChart){
        try{
            LocalDate today=LocalDate.now();Nutrition n=dao.getDailyNutrition(today);Nutrition week=dao.getNutritionBetween(today.minusDays(6),today);List<String> rows=dao.getDailyMealNutritionDescriptions(today);Map<String,Double> mealTotals=dao.getDailyMealCalories(today);
            weeklySummary.setText(String.format(java.util.Locale.ROOT,"Last 7 days · %.0f kcal · Protein %.1f g · Carbohydrates %.1f g · Fat %.1f g",week.getTotalCalories(),week.getTotalProtein(),week.getTotalCarbs(),week.getTotalFats()));
            renderMetric("Calories Consumed",n.getTotalCalories(),"kcal");renderMetric("Protein Intake",n.getTotalProtein(),"g");renderMetric("Carbohydrates Intake",n.getTotalCarbs(),"g");renderMetric("Fat Intake",n.getTotalFats(),"g");
            renderMeals(rows);renderMacro(macroCard,n);renderMealCalories(mealChart,mealTotals);
            insights.removeAll();if(rows.isEmpty())addInsight("No meals are recorded for today. Add a meal in Meal Builder to see nutrition patterns here.");
            else {addInsight(String.format(java.util.Locale.ROOT,"Recorded intake today: %.1f kcal, %.1f g protein, %.1f g carbohydrates and %.1f g fat.",n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()));
                double p=n.getTotalProtein()*4,c=n.getTotalCarbs()*4,f=n.getTotalFats()*9,t=p+c+f;if(t>0)addInsight(String.format(java.util.Locale.ROOT,"Energy split from recorded macros: %.0f%% protein, %.0f%% carbohydrates and %.0f%% fat.",p*100/t,c*100/t,f*100/t));
                for(String type:List.of("Breakfast","Lunch","Dinner","Snacks"))if(rows.stream().noneMatch(s->s.startsWith(type+" ·")))addInsight(type+" has no meal record today.");
            }
        }catch(RuntimeException ex){metrics.removeAll();meals.removeAll();weeklySummary.setText("No weekly nutrition records available.");macroCard.add(new JLabel("No nutrition analytics available."));mealChart.add(new JLabel("No meal analytics available."));insights.removeAll();addInsight("No nutrition records available. Add meals to begin seeing your nutrition patterns.");}
    }
    private void renderMetric(String name,double value,String unit){JPanel p=card(name);JLabel v=new JLabel(String.format(java.util.Locale.ROOT,"%.1f %s",value,unit));v.setFont(UIConstants.FONT_SUBTITLE);v.setForeground(UIConstants.PRIMARY_DARK);JLabel help=new JLabel("Actual saved meal total");help.setForeground(UIConstants.TEXT_MUTED);p.add(v);p.add(Box.createVerticalStrut(4));p.add(help);metrics.add(p);}
    private void renderMeals(List<String> descriptions){Map<String,List<String>> by=new LinkedHashMap<>();for(String k:List.of("Breakfast","Lunch","Dinner","Snacks"))by.put(k,new ArrayList<>());for(String s:descriptions){for(String k:by.keySet())if(s.startsWith(k+" ·")){by.get(k).add(s);break;}}
        meals.setLayout(new GridLayout(2,2,12,12));for(var entry:by.entrySet()){JPanel p=card(entry.getKey());if(entry.getValue().isEmpty()){JLabel empty=new JLabel("No record today");empty.setForeground(UIConstants.TEXT_MUTED);p.add(empty);}else for(String line:entry.getValue()){JLabel item=new JLabel("<html><div style='width:320px'>"+escape(line.replace(entry.getKey()+" · ",""))+"</div></html>");item.setForeground(UIConstants.TEXT_PRIMARY);p.add(item);p.add(Box.createVerticalStrut(4));}meals.add(p);}}
    private void renderMacro(JPanel panel,Nutrition n){double[] v={n.getTotalProtein()*4,n.getTotalCarbs()*4,n.getTotalFats()*9};String[] labels={"Protein","Carbohydrates","Fat"};Color[] colors={Theme.SUCCESS,Theme.PURPLE,Theme.WARNING};double total=v[0]+v[1]+v[2];if(total<=0){panel.add(new JLabel("Record meals with nutrition to view macro distribution."));return;}for(int i=0;i<3;i++){JProgressBar bar=new JProgressBar(0,100);bar.setValue((int)Math.round(v[i]*100/total));bar.setStringPainted(true);bar.setString(labels[i]+"  "+bar.getValue()+"%");bar.setForeground(colors[i]);panel.add(bar);panel.add(Box.createVerticalStrut(8));}}
    private void renderMealCalories(JPanel panel,Map<String,Double> totals){if(totals.isEmpty()){panel.add(new JLabel("No meal records to compare today."));return;}double max=totals.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);for(var e:totals.entrySet()){JProgressBar bar=new JProgressBar(0,100);bar.setValue((int)Math.round(e.getValue()*100/Math.max(max,1)));bar.setStringPainted(true);bar.setString(e.getKey()+"  "+String.format(java.util.Locale.ROOT,"%.0f kcal",e.getValue()));bar.setForeground(Theme.PURPLE);panel.add(bar);panel.add(Box.createVerticalStrut(8));}}
    private void addInsight(String text){JPanel p=Theme.card();p.setLayout(new BorderLayout());p.setBorder(new EmptyBorder(11,14,11,14));JTextArea body=new JTextArea(text);body.setLineWrap(true);body.setWrapStyleWord(true);body.setEditable(false);body.setOpaque(false);body.setColumns(90);body.setRows(2);p.add(body,BorderLayout.CENTER);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,76));p.setAlignmentX(LEFT_ALIGNMENT);insights.add(p);insights.add(Box.createVerticalStrut(7));}
    private String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}

    private static final class SevenDayChart extends JPanel {
        private java.util.List<nutritrack.model.DailyNutrition> days=List.of();private boolean available=true;
        SevenDayChart(){setOpaque(false);setPreferredSize(new Dimension(750,145));try{LocalDate end=LocalDate.now();days=new NutritionDAO().getDailySummaries(end.minusDays(6),end);}catch(RuntimeException ex){available=false;}}
        @Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int left=46,right=getWidth()-16,top=10,bottom=getHeight()-26,w=Math.max(1,right-left),h=Math.max(1,bottom-top);
            if(!available){g.setColor(UIConstants.TEXT_MUTED);g.drawString("Daily nutrition history is unavailable.",left,top+25);g.dispose();return;}double max=days.stream().mapToDouble(d->d.getNutrition().getTotalCalories()).max().orElse(0);if(max<=0){g.setColor(UIConstants.TEXT_MUTED);g.drawString("No calorie history recorded in the last seven days.",left,top+25);g.dispose();return;}max=Math.ceil(max/250.0)*250.0;
            g.setFont(new Font("Segoe UI",Font.PLAIN,10));for(int i=0;i<=3;i++){int y=bottom-h*i/3;g.setColor(UIConstants.BORDER_COLOR);g.drawLine(left,y,right,y);g.setColor(UIConstants.TEXT_MUTED);g.drawString(String.format(java.util.Locale.ROOT,"%.0f",max*i/3),4,y+3);}int n=Math.max(1,days.size()),slot=w/7;
            for(int i=0;i<7;i++){LocalDate d=LocalDate.now().minusDays(6-i);double v=days.stream().filter(x->x.getDate().equals(d)).mapToDouble(x->x.getNutrition().getTotalCalories()).findFirst().orElse(0);int bh=(int)Math.round(h*v/max),x=left+i*slot+Math.max(2,slot/4);g.setColor(Theme.PURPLE);g.fillRoundRect(x,bottom-bh,Math.max(6,slot/2),bh,7,7);g.setColor(UIConstants.TEXT_MUTED);g.drawString(d.getMonthValue()+"/"+d.getDayOfMonth(),x-2,bottom+15);}g.dispose();}
    }
}
