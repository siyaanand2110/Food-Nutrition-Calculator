package nutritrack.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.DailyGoals;
import nutritrack.service.CalorieService;
import nutritrack.utils.UIConstants;
import nutritrack.utils.ValidationUtils;

/** Screen for reading and saving the signed-in user's nutrition goals. */
public class NutritionGoalsPanel extends JPanel {
    private final CurrentUserProvider user; private final CalorieService service=new CalorieService();
    private final JTextField[] fields={new JTextField(8),new JTextField(8),new JTextField(8),new JTextField(8)};
    private final JLabel status=new JLabel(" ");
    public NutritionGoalsPanel(CurrentUserProvider user){this.user=user;setLayout(new BorderLayout());setBackground(UIConstants.BACKGROUND_COLOR);setBorder(new EmptyBorder(22,24,22,24));
        JPanel card=new JPanel();card.setLayout(new BoxLayout(card,BoxLayout.Y_AXIS));card.setBackground(Color.WHITE);card.setBorder(new EmptyBorder(20,24,20,24));
        JLabel title=new JLabel("Nutrition Goals");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);card.add(title);card.add(Box.createVerticalStrut(12));
        String[] labels={"Calories (kcal)","Protein (g)","Carbohydrates (g)","Fat (g)"};for(int i=0;i<fields.length;i++)card.add(row(labels[i],fields[i]));
        JButton save=new JButton("Save goals");save.addActionListener(e->save());card.add(save);status.setForeground(UIConstants.TEXT_MUTED);card.add(status);
        JLabel note=new JLabel("Goals are user-configured references, not medical or weight-loss prescriptions.");note.setForeground(UIConstants.TEXT_MUTED);card.add(note);
        if(user==null){save.setEnabled(false);status.setText("Member 1 login integration is required for user-specific goals.");}
        add(card,BorderLayout.NORTH);load();
    }
    private JPanel row(String label,JTextField field){JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT));p.setOpaque(false);p.add(new JLabel(label));p.add(field);return p;}
    private int userId(){if(user==null||user.getCurrentUserId()<=0)throw new IllegalStateException("No authenticated user ID is available.");return user.getCurrentUserId();}
    private void load(){if(user==null)return;try{DailyGoals g=service.getGoals(userId());if(g!=null){fields[0].setText(Double.toString(g.getCalories()));fields[1].setText(Double.toString(g.getProtein()));fields[2].setText(Double.toString(g.getCarbohydrates()));fields[3].setText(Double.toString(g.getFats()));status.setText("Goals loaded from MySQL.");}}catch(RuntimeException ex){status.setText(ex.getMessage());}}
    private void save(){try{DailyGoals g=new DailyGoals(userId(),ValidationUtils.parseNonNegativeDouble(fields[0].getText(),"Calories"),ValidationUtils.parseNonNegativeDouble(fields[1].getText(),"Protein"),ValidationUtils.parseNonNegativeDouble(fields[2].getText(),"Carbohydrates"),ValidationUtils.parseNonNegativeDouble(fields[3].getText(),"Fats"));service.saveGoals(g);status.setText("Goals saved to MySQL.");}catch(RuntimeException ex){status.setText(ex.getMessage());JOptionPane.showMessageDialog(this,ex.getMessage(),"Could not save goals",JOptionPane.ERROR_MESSAGE);}}
}
