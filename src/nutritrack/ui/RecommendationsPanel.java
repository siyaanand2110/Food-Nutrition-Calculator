package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.database.NutritionDAO;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.FoodItem;
import nutritrack.model.Nutrition;
import nutritrack.service.FoodService;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.UIConstants;

/** Separate recommendations page. It avoids personal claims while meals have no user ownership. */
public class RecommendationsPanel extends JPanel {
    private final CurrentUserProvider user;
    private final JPanel suggestions = new JPanel(new GridLayout(0,1,0,10));
    private final JLabel status = new JLabel("Loading recommendations…");
    public RecommendationsPanel(CurrentUserProvider user) {
        this.user=user; setLayout(new BorderLayout()); setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel content=new ResponsivePagePanel();content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));content.setOpaque(false);content.setBorder(new EmptyBorder(26,30,28,30));
        JLabel title=new JLabel("Personalized Recommendations");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);
        JLabel subtitle=new JLabel("Discover nutrition suggestions based on recorded meals and nutrition goals.");subtitle.setForeground(UIConstants.TEXT_MUTED);
        title.setAlignmentX(LEFT_ALIGNMENT);subtitle.setAlignmentX(LEFT_ALIGNMENT);content.add(title);content.add(Box.createVerticalStrut(4));content.add(subtitle);content.add(Box.createVerticalStrut(18));
        JPanel daily=card("Today's recorded nutrition");JLabel intake=new JLabel("Loading…");daily.add(intake);content.add(daily);content.add(Box.createVerticalStrut(14));
        JLabel foodHeading=new JLabel("Food suggestions from your catalog");foodHeading.setFont(UIConstants.FONT_SUBTITLE);foodHeading.setForeground(UIConstants.PRIMARY_DARK);foodHeading.setAlignmentX(LEFT_ALIGNMENT);content.add(foodHeading);content.add(Box.createVerticalStrut(8));
        suggestions.setOpaque(false);suggestions.setAlignmentX(LEFT_ALIGNMENT);content.add(suggestions);content.add(Box.createVerticalStrut(12));status.setForeground(UIConstants.TEXT_MUTED);status.setAlignmentX(LEFT_ALIGNMENT);content.add(status);
        JScrollPane scroll=new JScrollPane(content);scroll.setBorder(null);scroll.getViewport().setBackground(UIConstants.BACKGROUND_COLOR);add(scroll,BorderLayout.CENTER);
        load(intake);
    }
    private JPanel card(String title){JPanel p=Theme.card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(16,18,16,18));JLabel h=new JLabel(title);h.setFont(UIConstants.FONT_SUBTITLE);h.setForeground(UIConstants.PRIMARY_DARK);h.setAlignmentX(LEFT_ALIGNMENT);p.add(h);p.add(Box.createVerticalStrut(10));p.setAlignmentX(LEFT_ALIGNMENT);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,250));return p;}
    private void load(JLabel intakeLabel){
        try { Nutrition n=new NutritionDAO().getDailyNutrition(LocalDate.now());intakeLabel.setText(String.format(java.util.Locale.ROOT,"%.1f kcal · Protein %.1f g · Carbohydrates %.1f g · Fat %.1f g (date-wide recorded totals)",n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats())); }
        catch(RuntimeException ex){intakeLabel.setText("Today's recorded totals are unavailable: "+ex.getMessage());}
        try { List<FoodItem> foods=new FoodService().getAllFoods(); if(foods.isEmpty()){status.setText("Your food catalog is empty. Add catalog foods to see nutrient facts here.");return;}
            foods.stream().limit(8).forEach(food->{JPanel p=card(food.getFoodName());JLabel serving=new JLabel(String.format(java.util.Locale.ROOT,"Per %.1f %s",food.getDefaultServingSize(),food.getServingUnit()));serving.setForeground(UIConstants.TEXT_MUTED);JLabel macro=new JLabel(String.format(java.util.Locale.ROOT,"%.0f kcal  ·  P %.1f g  ·  C %.1f g  ·  F %.1f g",food.getCalories(),food.getProtein(),food.getCarbohydrates(),food.getFats()));p.add(serving);p.add(Box.createVerticalStrut(5));p.add(macro);suggestions.add(p);});
            status.setText("Catalog nutrient values are factual food information, not individualized meal prescriptions.");
        }catch(RuntimeException ex){status.setText("Food catalog suggestions could not be loaded: "+ex.getMessage());}
        suggestions.revalidate();suggestions.repaint();
    }
}
