package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.database.NutritionDAO;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.DailyGoals;
import nutritrack.model.Nutrition;
import nutritrack.service.CalorieService;
import nutritrack.service.NutritionInsightsService;
import nutritrack.utils.UIConstants;

/** Rule-based messages derived from real meal rows. */
public class NutritionInsightsPanel extends JPanel {
    private final CurrentUserProvider user;private final NutritionDAO dao=new NutritionDAO();private final CalorieService goals=new CalorieService();private final NutritionInsightsService insights=new NutritionInsightsService();
    private final JPanel list=new JPanel();private final JLabel status=new JLabel(" ");
    public NutritionInsightsPanel(CurrentUserProvider user){this.user=user;setLayout(new BorderLayout(10,10));setBackground(UIConstants.BACKGROUND_COLOR);setBorder(new EmptyBorder(20,22,20,22));JLabel title=new JLabel("Nutrition Insights");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);add(title,BorderLayout.NORTH);
        list.setLayout(new BoxLayout(list,BoxLayout.Y_AXIS));list.setOpaque(false);add(new JScrollPane(list),BorderLayout.CENTER);status.setForeground(UIConstants.TEXT_MUTED);add(status,BorderLayout.SOUTH);refresh();}
    private void refresh(){list.removeAll();try{LocalDate today=LocalDate.now();Nutrition n=dao.getDailyNutrition(today);List<String> meals=dao.getDailyMealDescriptions(today);DailyGoals goal=null;
            if(user!=null&&mealsAreUserScoped())goal=goals.getGoals(user.getCurrentUserId());
            for(String message:insights.analyze(n,goal,meals,mealsAreUserScoped()))addCard(message);
            addCard("Meal totals are date-wide because meals currently has no user_id; personal goal comparisons are held back until records can be scoped safely.");
            status.setText("Generated from current MySQL records for "+today+".");
        }catch(RuntimeException ex){addCard("Insights unavailable: "+ex.getMessage());status.setText("No database values were substituted.");}list.revalidate();list.repaint();}
    private boolean mealsAreUserScoped(){return false;}
    private void addCard(String text){JPanel card=new JPanel(new BorderLayout());card.setBackground(Color.WHITE);card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(228,222,239)),new EmptyBorder(14,16,14,16)));card.add(new JLabel(text),BorderLayout.CENTER);card.setMaximumSize(new Dimension(Integer.MAX_VALUE,70));list.add(card);list.add(Box.createVerticalStrut(10));}
}
