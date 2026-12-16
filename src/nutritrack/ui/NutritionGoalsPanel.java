package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.database.NutritionDAO;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.DailyGoals;
import nutritrack.model.Nutrition;
import nutritrack.service.CalorieService;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.UIConstants;
import nutritrack.utils.ValidationUtils;

/** Personal daily goal editor with a real intake snapshot. Meal totals remain explicitly date-wide. */
public class NutritionGoalsPanel extends JPanel {
    private final CurrentUserProvider user;
    private final CalorieService service = new CalorieService();
    private final JTextField[] fields = {new JTextField(12), new JTextField(12), new JTextField(12), new JTextField(12)};
    private final JLabel status = new JLabel(" ");
    private final JPanel progressCards = new JPanel(new GridLayout(2, 2, 14, 12));
    private DailyGoals saved;
    private Nutrition intake = new Nutrition();

    public NutritionGoalsPanel(CurrentUserProvider user) {
        this.user = user;
        setLayout(new BorderLayout()); setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel content = new ResponsivePagePanel(); content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false); content.setBorder(new EmptyBorder(26, 30, 28, 30));
        JLabel title = new JLabel("Nutrition Goals"); title.setFont(UIConstants.FONT_TITLE); title.setForeground(UIConstants.PRIMARY_DARK);
        JLabel subtitle = new JLabel("Set your daily nutrition targets and track your progress."); subtitle.setForeground(UIConstants.TEXT_MUTED);
        title.setAlignmentX(LEFT_ALIGNMENT); subtitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title); content.add(Box.createVerticalStrut(4)); content.add(subtitle); content.add(Box.createVerticalStrut(20));

        JPanel form = card("Set your daily targets");
        String[] names = {"Daily Calories", "Protein", "Carbohydrates", "Fat"};
        String[] units = {"kcal", "g", "g", "g"};
        String[] help = {"Energy target for each day", "Daily protein target", "Daily carbohydrate target", "Daily fat target"};
        JPanel fieldsGrid = new JPanel(new GridLayout(2, 2, 16, 14)); fieldsGrid.setOpaque(false);
        for (int i=0;i<4;i++) {
            JPanel field = new JPanel(new BorderLayout(8,5)); field.setOpaque(false);
            JLabel label = new JLabel(names[i]); label.setFont(UIConstants.FONT_BOLD); field.add(label, BorderLayout.NORTH);
            fields[i].setPreferredSize(new Dimension(170, 38));
            JPanel entry = new JPanel(new BorderLayout(8,0)); entry.setOpaque(false); entry.add(fields[i], BorderLayout.CENTER);
            JLabel unit = new JLabel(units[i]); unit.setForeground(UIConstants.TEXT_MUTED); entry.add(unit, BorderLayout.EAST);
            field.add(entry, BorderLayout.CENTER); JLabel hint = new JLabel(help[i]); hint.setForeground(UIConstants.TEXT_MUTED); field.add(hint, BorderLayout.SOUTH);
            fieldsGrid.add(field);
        }
        form.add(fieldsGrid); form.add(Box.createVerticalStrut(16));
        JButton save = new JButton("Save Goals"); save.setBackground(Theme.BUTTON_PURPLE); save.setForeground(Color.WHITE); save.setPreferredSize(new Dimension(150,40)); save.addActionListener(e -> save());
        JPanel action = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); action.setOpaque(false); action.add(save); action.add(Box.createHorizontalStrut(14)); status.setForeground(UIConstants.TEXT_MUTED); action.add(status); form.add(action);
        content.add(form); content.add(Box.createVerticalStrut(18));
        JLabel progressTitle = new JLabel("Today's progress"); progressTitle.setFont(UIConstants.FONT_SUBTITLE); progressTitle.setForeground(UIConstants.PRIMARY_DARK); progressTitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(progressTitle); content.add(Box.createVerticalStrut(10)); progressCards.setOpaque(false); progressCards.setAlignmentX(LEFT_ALIGNMENT); progressCards.setMaximumSize(new Dimension(Integer.MAX_VALUE,320)); content.add(progressCards);
        content.add(Box.createVerticalStrut(14));
        JTextArea note = new JTextArea("Goals are user-configured tracking references, not medical prescriptions. Meal records are currently app-wide, so intake comparisons are not represented as personal recommendations.");
        note.setLineWrap(true); note.setWrapStyleWord(true); note.setEditable(false); note.setOpaque(false); note.setColumns(90); note.setRows(2); note.setForeground(UIConstants.TEXT_MUTED); note.setAlignmentX(LEFT_ALIGNMENT); content.add(note);
        JScrollPane scroll = new JScrollPane(content); scroll.setBorder(null); scroll.getViewport().setBackground(UIConstants.BACKGROUND_COLOR); add(scroll, BorderLayout.CENTER);
        if (user == null || user.getCurrentUserId() <= 0) { save.setEnabled(false); status.setText("Sign in to save personal goals."); }
        load();
    }
    private JPanel card(String title) {
        JPanel panel = Theme.card(); panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(18,20,18,20));
        JLabel heading = new JLabel(title); heading.setFont(UIConstants.FONT_SUBTITLE); heading.setForeground(UIConstants.PRIMARY_DARK); heading.setAlignmentX(LEFT_ALIGNMENT); heading.setMaximumSize(new Dimension(Integer.MAX_VALUE,heading.getPreferredSize().height));
        panel.add(heading); panel.add(Box.createVerticalStrut(16)); panel.setAlignmentX(LEFT_ALIGNMENT); panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,360)); return panel;
    }
    private int userId() { if(user==null || user.getCurrentUserId()<=0) throw new IllegalStateException("Sign in to manage personal goals."); return user.getCurrentUserId(); }
    private void load() {
        try { intake=new NutritionDAO().getDailyNutrition(LocalDate.now()); } catch(RuntimeException ex) { status.setText("Intake unavailable: "+ex.getMessage()); }
        try { saved=service.getGoals(userId()); if(saved!=null){fields[0].setText(Double.toString(saved.getCalories()));fields[1].setText(Double.toString(saved.getProtein()));fields[2].setText(Double.toString(saved.getCarbohydrates()));fields[3].setText(Double.toString(saved.getFats()));status.setText("Saved goals loaded.");} }
        catch(RuntimeException ex) { if(user!=null)status.setText(ex.getMessage()); }
        renderProgress();
    }
    private void save() {
        try { DailyGoals next=new DailyGoals(userId(), ValidationUtils.parseNonNegativeDouble(fields[0].getText(),"Calories"), ValidationUtils.parseNonNegativeDouble(fields[1].getText(),"Protein"), ValidationUtils.parseNonNegativeDouble(fields[2].getText(),"Carbohydrates"), ValidationUtils.parseNonNegativeDouble(fields[3].getText(),"Fat"));
            service.saveGoals(next); saved=next; status.setForeground(UIConstants.ACCENT_COLOR); status.setText("Goals saved successfully."); renderProgress();
        } catch(RuntimeException ex) { status.setForeground(UIConstants.DANGER_COLOR); status.setText(ex.getMessage()); }
    }
    private void renderProgress() {
        progressCards.removeAll(); String[] names={"Calories","Protein","Carbohydrates","Fat"}; String[] units={"kcal","g","g","g"};
        double[] actual={intake.getTotalCalories(),intake.getTotalProtein(),intake.getTotalCarbs(),intake.getTotalFats()};
        double[] goals=saved==null?new double[4]:new double[]{saved.getCalories(),saved.getProtein(),saved.getCarbohydrates(),saved.getFats()};
        for(int i=0;i<4;i++) { JPanel p=Theme.card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(14,15,14,15));
            JLabel n=new JLabel(names[i]);n.setForeground(UIConstants.TEXT_MUTED);JLabel value=new JLabel(String.format(java.util.Locale.ROOT,"%.1f %s",actual[i],units[i]));value.setFont(UIConstants.FONT_SUBTITLE);value.setForeground(UIConstants.PRIMARY_DARK);
            JLabel detail=new JLabel(goals[i]>0?String.format(java.util.Locale.ROOT,"Saved target %.1f · intake comparison unavailable",goals[i]):"No target configured");detail.setForeground(UIConstants.TEXT_MUTED);
            JProgressBar bar=new JProgressBar(0,100);bar.setForeground(Theme.PURPLE);bar.setValue(0);bar.setStringPainted(true);bar.setString("Personal comparison unavailable");bar.setToolTipText("Meal records are not linked to a user, so personal progress cannot be calculated safely.");
            p.add(n);p.add(Box.createVerticalStrut(8));p.add(value);p.add(Box.createVerticalStrut(4));p.add(detail);p.add(Box.createVerticalStrut(10));p.add(bar);progressCards.add(p);
        }
        progressCards.revalidate();progressCards.repaint();
    }
}
