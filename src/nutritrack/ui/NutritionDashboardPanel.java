package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.database.NutritionDAO;
import nutritrack.database.DBConnection;
import nutritrack.model.DailyGoals;
import nutritrack.model.FoodItem;
import nutritrack.model.Nutrition;
import nutritrack.service.BMIService;
import nutritrack.service.CalorieService;
import nutritrack.service.FoodService;
import nutritrack.service.NutritionService;
import nutritrack.utils.UIConstants;
import nutritrack.utils.ValidationUtils;

/** Member 3 dashboard and navigation for its nutrition tools. */
public class NutritionDashboardPanel extends JPanel {
    private final CurrentUserProvider currentUser;
    private final CalorieService caloriesService = new CalorieService();
    private final FoodService foods = new FoodService();
    private final NutritionService nutrition = new NutritionService();
    private final BMIService bmi = new BMIService();
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = new JPanel(pageLayout);
    private final DefaultListModel<String> mealModel = new DefaultListModel<>();
    private final JList<String> mealList = new JList<>(mealModel);
    private final JLabel calories = new JLabel("Loading…"), macros = new JLabel(" "), remaining = new JLabel(" ");
    private final JLabel integrationNote = new JLabel(" ");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JTextField calorieGoal = new JTextField(7), proteinGoal = new JTextField(5), carbsGoal = new JTextField(5), fatGoal = new JTextField(5);
    private final JComboBox<FoodItem> foodBox = new JComboBox<>();
    private final JTextField quantity = new JTextField("100", 6);
    private final JLabel portionResult = new JLabel("Choose food and quantity to calculate.");
    private final JTextField height = new JTextField(6), weight = new JTextField(6), age = new JTextField(4);
    private final JLabel bmiResult = new JLabel("BMI is a screening measure, not a diagnosis.");

    public NutritionDashboardPanel() { this(null); }

    public NutritionDashboardPanel(CurrentUserProvider currentUser) {
        this.currentUser = currentUser;
        setLayout(new BorderLayout(0, 0)); setBackground(UIConstants.BACKGROUND_COLOR);
        add(buildHeader(), BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout()); content.setOpaque(false);
        content.add(buildSidebar(), BorderLayout.WEST);
        pages.setOpaque(false);
        pages.add(buildOverview(), "overview");
        pages.add(buildCalculatorPage(), "calculator");
        pages.add(buildBMIPage(), "bmi");
        pages.add(new WeightHistoryPanel(currentUser), "weight");
        pages.add(new NutritionGoalsPanel(currentUser), "goals");
        pages.add(new NutritionInsightsPanel(currentUser), "insights");
        pages.add(new NutritionAnalyticsPanel(), "analytics");
        pages.add(new FoodComparisonPanel(), "comparison");
        pages.add(new NutritionReportsPanel(), "reports");
        content.add(pages, BorderLayout.CENTER); add(content, BorderLayout.CENTER);
        loadFoods(); loadGoals(); refreshSummary();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(Color.WHITE); header.setBorder(new EmptyBorder(17, 22, 17, 22));
        JLabel title = new JLabel("NutriTrack  /  Nutrition & BMI"); title.setFont(UIConstants.FONT_TITLE); title.setForeground(UIConstants.PRIMARY_DARK);
        header.add(title, BorderLayout.WEST); header.add(new JLabel(LocalDate.now().toString()), BorderLayout.EAST);
        return header;
    }
    private JPanel buildSidebar() {
        JPanel side = new JPanel(); side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setBackground(UIConstants.PRIMARY_DARK); side.setBorder(new EmptyBorder(20, 12, 20, 12));
        side.setPreferredSize(new Dimension(180, 100));
        side.add(navButton("Dashboard", "overview")); side.add(Box.createVerticalStrut(8));
        side.add(navButton("Nutrition Calculator", "calculator")); side.add(Box.createVerticalStrut(8));
        side.add(navButton("BMI Calculator", "bmi")); side.add(Box.createVerticalStrut(8));
        side.add(navButton("Weight History", "weight"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Nutrition Goals", "goals"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Nutrition Insights", "insights"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Weekly Analytics", "analytics"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Food Comparison", "comparison"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Nutrition Reports", "reports"));
        return side;
    }
    private JButton navButton(String label, String page) {
        JButton b = new JButton(label); b.setAlignmentX(LEFT_ALIGNMENT); b.setMaximumSize(new Dimension(160, 38));
        b.setFont(UIConstants.FONT_BODY);b.setForeground(Color.WHITE);b.setBackground(new Color(105,75,160));b.setOpaque(true);b.setBorderPainted(false);b.setFocusPainted(false);
        b.addActionListener(e -> pageLayout.show(pages, page)); return b;
    }
    private JPanel buildOverview() {
        JPanel p = new JPanel(new GridLayout(2, 1, 14, 14)); p.setOpaque(false); p.setBorder(new EmptyBorder(20, 22, 20, 22));
        p.add(buildTracker());
        JPanel note = card("Data connection");
        note.add(new JLabel("Daily totals query meals and meal_items from MySQL, grouped by date."));
        note.add(Box.createVerticalStrut(5));
        note.add(new JLabel("The current meals schema has no user_id, so these totals are app-wide for that date."));
        note.add(Box.createVerticalStrut(8));
        integrationNote.setForeground(UIConstants.TEXT_MUTED); note.add(integrationNote);
        note.add(Box.createVerticalStrut(10));
        JLabel mealsHeading=new JLabel("Today's meals");mealsHeading.setFont(UIConstants.FONT_BOLD);mealsHeading.setAlignmentX(LEFT_ALIGNMENT);note.add(mealsHeading);
        mealList.setVisibleRowCount(3);mealList.setAlignmentX(LEFT_ALIGNMENT);note.add(new JScrollPane(mealList));
        p.add(note); return p;
    }
    private JPanel card(String heading) {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(228, 222, 239)), new EmptyBorder(16, 18, 16, 18)));
        JLabel h = new JLabel(heading); h.setFont(UIConstants.FONT_SUBTITLE); h.setForeground(UIConstants.PRIMARY_DARK); h.setAlignmentX(LEFT_ALIGNMENT);
        p.add(h); p.add(Box.createVerticalStrut(12)); return p;
    }
    private JPanel buildTracker() {
        JPanel p = card("Today's nutrition"); calories.setFont(UIConstants.FONT_METRIC_VALUE); macros.setFont(UIConstants.FONT_BODY);
        calories.setAlignmentX(LEFT_ALIGNMENT); macros.setAlignmentX(LEFT_ALIGNMENT); remaining.setAlignmentX(LEFT_ALIGNMENT);
        progress.setStringPainted(true); progress.setForeground(UIConstants.PRIMARY_COLOR); progress.setAlignmentX(LEFT_ALIGNMENT);
        p.add(calories); p.add(macros); p.add(Box.createVerticalStrut(8));
        p.add(goalRow("Goal kcal", calorieGoal)); p.add(goalRow("Protein g", proteinGoal));
        p.add(goalRow("Carbohydrates g", carbsGoal)); p.add(goalRow("Fat g", fatGoal));
        JButton save = new JButton("Save daily goals"); save.setAlignmentX(LEFT_ALIGNMENT); save.addActionListener(e -> saveGoals());
        JButton refresh = new JButton("Refresh today's totals"); refresh.setAlignmentX(LEFT_ALIGNMENT); refresh.addActionListener(e -> refreshSummary());
        p.add(Box.createVerticalStrut(8)); p.add(save); p.add(Box.createVerticalStrut(5)); p.add(refresh); p.add(progress); p.add(remaining);
        if (currentUser == null) { save.setEnabled(false); integrationNote.setText("Goals and weight history need Member 1's authenticated-user integration."); }
        return p;
    }
    private JPanel goalRow(String label, JTextField field) { JPanel r=new JPanel(new FlowLayout(FlowLayout.LEFT,5,1));r.setOpaque(false);r.setAlignmentX(LEFT_ALIGNMENT);r.add(new JLabel(label));r.add(field);return r; }
    private JPanel buildCalculatorPage() {
        JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false); p.setBorder(new EmptyBorder(22,22,22,22));
        JPanel form = card("Nutrition Calculator");
        form.add(line("Food",foodBox)); form.add(line("Consumed quantity (in serving unit)",quantity));
        JButton calculate=new JButton("Calculate nutrition");calculate.setAlignmentX(LEFT_ALIGNMENT);calculate.addActionListener(e->calculatePortion());form.add(calculate);
        portionResult.setAlignmentX(LEFT_ALIGNMENT);form.add(Box.createVerticalStrut(10));form.add(portionResult);
        quantity.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){calculatePortionQuietly();}public void removeUpdate(javax.swing.event.DocumentEvent e){calculatePortionQuietly();}public void changedUpdate(javax.swing.event.DocumentEvent e){calculatePortionQuietly();}});
        foodBox.addActionListener(e->calculatePortionQuietly());
        p.add(form,BorderLayout.NORTH);return p;
    }
    private JPanel buildBMIPage() {
        JPanel p=new JPanel(new BorderLayout());p.setOpaque(false);p.setBorder(new EmptyBorder(22,22,22,22));
        JPanel form=card("BMI Calculator");
        form.add(line("Height (cm)",height));form.add(line("Weight (kg)",weight));form.add(line("Age (years)",age));
        JButton calculate=new JButton("Calculate BMI");calculate.setAlignmentX(LEFT_ALIGNMENT);calculate.addActionListener(e->calculateBMI());form.add(calculate);
        bmiResult.setAlignmentX(LEFT_ALIGNMENT);form.add(Box.createVerticalStrut(10));form.add(bmiResult);
        JLabel note=new JLabel("BMI is a screening measure. For people under 20, assessment requires age- and sex-specific BMI-for-age methods.");note.setForeground(UIConstants.TEXT_MUTED);note.setAlignmentX(LEFT_ALIGNMENT);form.add(note);
        p.add(form,BorderLayout.NORTH);return p;
    }
    private JPanel line(String label,JComponent input){JPanel r=new JPanel(new FlowLayout(FlowLayout.LEFT,5,5));r.setOpaque(false);r.setAlignmentX(LEFT_ALIGNMENT);r.add(new JLabel(label));r.add(input);return r;}
    private void loadFoods(){try(java.sql.Connection ignored=DBConnection.getConnection()){for(FoodItem f:foods.getAllFoods())foodBox.addItem(f);}catch(Exception ex){portionResult.setText("Could not load foods from MySQL: "+ex.getMessage());}}
    private int userId(){if(currentUser==null)return 0;int id=currentUser.getCurrentUserId();return id>0?id:0;}
    private void loadGoals(){if(userId()<=0)return;try{DailyGoals g=caloriesService.getGoals(userId());if(g!=null){calorieGoal.setText(String.valueOf(g.getCalories()));proteinGoal.setText(String.valueOf(g.getProtein()));carbsGoal.setText(String.valueOf(g.getCarbohydrates()));fatGoal.setText(String.valueOf(g.getFats()));}}catch(RuntimeException ex){integrationNote.setText(ex.getMessage());}}
    private void saveGoals(){try{if(userId()<=0)throw new IllegalStateException("Member 1 login integration did not provide a valid user ID.");DailyGoals g=new DailyGoals(userId(),readGoal(calorieGoal,"Calorie"),readGoal(proteinGoal,"Protein"),readGoal(carbsGoal,"Carbohydrate"),readGoal(fatGoal,"Fat"));caloriesService.saveGoals(g);JOptionPane.showMessageDialog(this,"Daily goals saved.");refreshSummary();}catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Could not save goals",JOptionPane.ERROR_MESSAGE);}}
    private double readGoal(JTextField f,String label){return ValidationUtils.parseNonNegativeDouble(f.getText(),label+" goal");}
    public void refreshDashboard(){refreshSummary();}
    private void refreshSummary(){try{Nutrition n=caloriesService.getDailyTotals(LocalDate.now());calories.setText(String.format("%.1f kcal consumed",n.getTotalCalories()));macros.setText(String.format("Protein %.1fg     Carbs %.1fg     Fat %.1fg",n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()));loadMealSummary();
        DailyGoals goals=userId()>0&&mealsAreUserScoped()?caloriesService.getGoals(userId()):null;
        double target=goals==null?0:goals.getCalories();
        if(target>0){double left=caloriesService.remainingCalories(target,n.getTotalCalories());remaining.setText(String.format("Goal %.1f kcal   |   %.1f kcal remaining",target,left));int pct=(int)Math.min(100,Math.round(n.getTotalCalories()*100/target));progress.setValue(pct);progress.setString(pct+"% of goal");}
        else{remaining.setText("Personal goal progress unavailable until meal records are user-scoped.");progress.setValue(0);progress.setString("User link required");}
    }catch(RuntimeException ex){calories.setText("Daily nutrition unavailable");macros.setText(ex.getMessage());remaining.setText("Database query failed; no totals were assumed.");progress.setValue(0);progress.setString("Unavailable");mealModel.clear();}}
    private void loadMealSummary(){mealModel.clear();for(String meal:new NutritionDAO().getDailyMealDescriptions(LocalDate.now()))mealModel.addElement(meal);if(mealModel.isEmpty())mealModel.addElement("No meals recorded today.");}
    private boolean mealsAreUserScoped(){return false;}
    private void calculatePortionQuietly(){try{FoodItem selected=(FoodItem)foodBox.getSelectedItem();String q=quantity.getText().trim();if(selected==null||q.isEmpty())return;double amount=Double.parseDouble(q);if(amount<=0)return;Nutrition n=nutrition.calculate(selected,amount);portionResult.setText(String.format("%.1f kcal  |  Protein %.1fg  |  Carbs %.1fg  |  Fat %.1fg",n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()));}catch(RuntimeException ignored){portionResult.setText("Enter a positive quantity to calculate.");}}
    private void calculatePortion(){try{double amount=ValidationUtils.parsePositiveDouble(quantity.getText(),"Quantity");Nutrition n=nutrition.calculate((FoodItem)foodBox.getSelectedItem(),amount);portionResult.setText(String.format("%.1f kcal  |  Protein %.1fg  |  Carbs %.1fg  |  Fat %.1fg",n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()));}catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Invalid input",JOptionPane.WARNING_MESSAGE);}}
    private void calculateBMI(){try{double h=ValidationUtils.parsePositiveDouble(height.getText(),"Height"),w=ValidationUtils.parsePositiveDouble(weight.getText(),"Weight");int years=Integer.parseInt(age.getText().trim());double val=bmi.calculate(w,h);String text=String.format("BMI %.1f. %s",val,bmi.explanation(val,years));double[] range=bmi.adultReferenceRange(h,years);if(range!=null)text+=String.format(" Approximate adult BMI 18.5–24.9 reference range: %.1f–%.1f kg (informational only).",range[0],range[1]);bmiResult.setText("<html><div style='width:520px'>"+text+"</div></html>");}catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Invalid input",JOptionPane.WARNING_MESSAGE);}}
}
