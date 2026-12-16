package nutritrack.ui;

import java.awt.*;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.util.ArrayList;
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
import nutritrack.usermanagement.ui.Theme;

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
    private final JLabel calorieCardValue = new JLabel("0 kcal"), proteinCardValue = new JLabel("0 g"), carbsCardValue = new JLabel("0 g"), fatsCardValue = new JLabel("0 g");
    private final JLabel calorieCardDetail = new JLabel("Daily goal not set"), proteinCardDetail = new JLabel("Daily goal not set"), carbsCardDetail = new JLabel("Daily goal not set"), fatsCardDetail = new JLabel("Daily goal not set");
    private final JLabel goalSaveStatus = new JLabel(" ");
    private final WeeklyCalorieChart weeklyCalorieChart = new WeeklyCalorieChart();
    private final MacroDistributionChart macroDistributionChart = new MacroDistributionChart();
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JProgressBar proteinProgress = new JProgressBar(0, 100);
    private final JProgressBar carbsProgress = new JProgressBar(0, 100);
    private final JProgressBar fatsProgress = new JProgressBar(0, 100);
    private final JTextField calorieGoal = new JTextField(10), proteinGoal = new JTextField(10), carbsGoal = new JTextField(10), fatGoal = new JTextField(10);
    private final JComboBox<FoodItem> foodBox = new JComboBox<>();
    private final JTextField quantity = new JTextField("100", 6);
    private final JLabel portionResult = new JLabel("Choose food and quantity to calculate.");
    private final JLabel calculatorTotals = new JLabel("Combined totals: 0.0 kcal  |  Protein 0.0g  |  Carbs 0.0g  |  Fat 0.0g  |  Fiber 0.0g  |  Sugar 0.0g");
    private final List<CalculatorItem> calculatorItems = new ArrayList<>();
    private final javax.swing.table.DefaultTableModel calculatorModel = new javax.swing.table.DefaultTableModel(
            new Object[]{"Food", "Quantity", "Unit", "Calories", "Protein", "Carbs", "Fats", "Fiber", "Sugar"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable calculatorTable = new JTable(calculatorModel);
    private final JTextField height = new JTextField(12), weight = new JTextField(12), age = new JTextField(8);
    private final JLabel bmiResult = new JLabel("BMI is a screening measure, not a diagnosis.");
    private final JLabel healthyRange = new JLabel("A healthy-weight reference will appear after an adult BMI calculation.");
    private final JLabel calculatorUnit = new JLabel("—");
    private final JLabel[] calculatorMetricValues = {new JLabel("0 kcal"),new JLabel("0.0 g"),new JLabel("0.0 g"),new JLabel("0.0 g")};
    private final BMICategoryScale bmiScale = new BMICategoryScale();
    private final String initialPage;

    public NutritionDashboardPanel() { this(null); }

    public NutritionDashboardPanel(CurrentUserProvider currentUser) {
        this(currentUser, "overview", true);
    }

    /** Build a focused tool page for use in the application's top-level navigation. */
    public NutritionDashboardPanel(CurrentUserProvider currentUser, String initialPage, boolean showToolNavigation) {
        this.currentUser = currentUser;
        this.initialPage = initialPage;
        setLayout(new BorderLayout(0, 0)); setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel content = new JPanel(new BorderLayout()); content.setOpaque(false);
        if (showToolNavigation) {
            add(buildHeader(), BorderLayout.NORTH);
            content.add(buildSidebar(), BorderLayout.WEST);
        }
        pages.setOpaque(false);
        if (showToolNavigation) {
            pages.add(buildOverview(), "overview");
            pages.add(buildCalculatorPage(), "calculator");
            pages.add(buildBMIPage(), "bmi");
            pages.add(new WeightHistoryPanel(currentUser), "weight");
            pages.add(new NutritionGoalsPanel(currentUser), "goals");
            pages.add(new NutritionInsightsPanel(currentUser), "insights");
            pages.add(new NutritionAnalyticsPanel(), "analytics");
            pages.add(new FoodComparisonPanel(), "comparison");
        } else if ("health".equals(initialPage)) {
            pages.add(buildHealthPage(currentUser), initialPage);
        } else if ("calculator".equals(initialPage)) {
            pages.add(buildCalculatorPage(), initialPage);
        } else {
            pages.add(buildOverview(), "overview");
        }
        content.add(pages, BorderLayout.CENTER); add(content, BorderLayout.CENTER);
        pageLayout.show(pages, initialPage);
        if (showToolNavigation || "calculator".equals(initialPage)) loadFoods();
        if (showToolNavigation || "overview".equals(initialPage)) {
            loadGoals();
            refreshSummary();
        }
    }

    private JPanel buildHealthPage(CurrentUserProvider user) {
        JPanel content = new ResponsivePagePanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(22, 26, 26, 26));
        JPanel header = new JPanel(new BorderLayout(12, 4)); header.setOpaque(false);
        JLabel heading = new JLabel("BMI & Health Tracker");
        heading.setFont(UIConstants.FONT_TITLE);
        heading.setForeground(UIConstants.PRIMARY_DARK);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        JLabel badge = new JLabel(" HEALTH "); badge.setOpaque(true); badge.setBackground(Theme.PALE); badge.setForeground(Theme.PURPLE); badge.setBorder(new EmptyBorder(7,10,7,10));
        JPanel headingBlock=new JPanel();headingBlock.setOpaque(false);headingBlock.setLayout(new BoxLayout(headingBlock,BoxLayout.Y_AXIS));headingBlock.add(heading);headingBlock.add(Box.createVerticalStrut(4));headingBlock.add(sectionCaption("Monitor your body measurements, BMI and weight progress in one place."));
        header.add(headingBlock,BorderLayout.WEST);header.add(badge,BorderLayout.EAST);header.setAlignmentX(LEFT_ALIGNMENT);content.add(header);
        content.add(Box.createVerticalStrut(14));

        JPanel top = new JPanel(new GridLayout(1,2,14,0));top.setOpaque(false);top.setAlignmentX(LEFT_ALIGNMENT);top.add(buildBMICalculatorSection());top.add(buildBMIResultSection());content.add(top);content.add(Box.createVerticalStrut(12));
        content.add(buildBMISection("BMI category scale", bmiScale));
        content.add(Box.createVerticalStrut(12));

        WeightHistoryPanel weightPanel = new WeightHistoryPanel(user);
        weightPanel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(weightPanel);

        JScrollPane scroll = new JScrollPane(content,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIConstants.BACKGROUND_COLOR);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UIConstants.BACKGROUND_COLOR);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JLabel sectionCaption(String text) {
        JLabel caption = new JLabel(text);
        caption.setForeground(UIConstants.TEXT_MUTED);
        caption.setAlignmentX(LEFT_ALIGNMENT);
        return caption;
    }

    private JPanel buildBMISection(String title, JComponent child) {
        JPanel section = Theme.card(); section.setLayout(new BorderLayout(0,8));
        section.setBorder(new EmptyBorder(15,17,15,17));
        JLabel heading = new JLabel(title);
        heading.setFont(UIConstants.FONT_SUBTITLE);
        heading.setForeground(UIConstants.PRIMARY_DARK);
        section.add(heading, BorderLayout.NORTH);
        section.add(child, BorderLayout.CENTER);
        section.setAlignmentX(LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE,390));
        return section;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(Color.WHITE); header.setBorder(new EmptyBorder(17, 22, 17, 22));
        JLabel title = new JLabel("NutriTrack  /  Nutrition & BMI"); title.setFont(UIConstants.FONT_TITLE); title.setForeground(UIConstants.PRIMARY_DARK);
        header.add(title, BorderLayout.WEST); header.add(new JLabel(LocalDate.now().toString()), BorderLayout.EAST);
        return header;
    }
    private JPanel buildSidebar() {
        JPanel side = new JPanel(); side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setBackground(Theme.SIDEBAR); side.setBorder(new EmptyBorder(20, 12, 20, 12));
        side.setPreferredSize(new Dimension(180, 100));
        side.add(navButton("Dashboard", "overview")); side.add(Box.createVerticalStrut(8));
        side.add(navButton("Nutrition Calculator", "calculator")); side.add(Box.createVerticalStrut(8));
        side.add(navButton("BMI Calculator", "bmi")); side.add(Box.createVerticalStrut(8));
        side.add(navButton("Weight History", "weight"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Nutrition Goals", "goals"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Nutrition Insights", "insights"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Weekly Analytics", "analytics"));
        side.add(Box.createVerticalStrut(8)); side.add(navButton("Food Comparison", "comparison"));
        return side;
    }
    private JButton navButton(String label, String page) {
        JButton b = new JButton(label); b.setAlignmentX(LEFT_ALIGNMENT); b.setMaximumSize(new Dimension(160, 38));
        b.setFont(UIConstants.FONT_BODY);b.setForeground(Color.WHITE);b.setBackground(Theme.SIDEBAR);b.setOpaque(true);b.setBorderPainted(false);b.setFocusPainted(false);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(Theme.SIDEBAR_HOVER); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(Theme.SIDEBAR); }
        });
        b.addActionListener(e -> pageLayout.show(pages, page)); return b;
    }
    private JPanel buildOverview() {
        JPanel content = new DashboardContent(); content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false); content.setBorder(new EmptyBorder(24, 26, 28, 26));
        JPanel heading = new JPanel(new BorderLayout(12, 4)); heading.setOpaque(false);
        JPanel headingText = new JPanel(); headingText.setOpaque(false); headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Nutrition Dashboard"); title.setFont(UIConstants.FONT_TITLE); title.setForeground(UIConstants.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Track your nutrition and monitor your daily health goals."); subtitle.setForeground(UIConstants.TEXT_MUTED);
        headingText.add(title); headingText.add(Box.createVerticalStrut(3)); headingText.add(subtitle);
        JPanel dateUser = new JPanel(); dateUser.setOpaque(false); dateUser.setLayout(new BoxLayout(dateUser, BoxLayout.Y_AXIS));
        JLabel today = new JLabel(LocalDate.now().toString()); today.setFont(UIConstants.FONT_BOLD); today.setAlignmentX(RIGHT_ALIGNMENT);
        JLabel user = new JLabel(currentUser instanceof nutritrack.usermanagement.model.User u ? u.getFullName() : "Guest");
        user.setForeground(UIConstants.TEXT_MUTED); user.setAlignmentX(RIGHT_ALIGNMENT);
        dateUser.add(today); dateUser.add(user); heading.add(headingText, BorderLayout.WEST); heading.add(dateUser, BorderLayout.EAST);
        heading.setAlignmentX(LEFT_ALIGNMENT); content.add(heading); content.add(Box.createVerticalStrut(20));

        JPanel metrics = buildTracker(); metrics.setAlignmentX(LEFT_ALIGNMENT); content.add(metrics); content.add(Box.createVerticalStrut(16));
        JPanel charts = new JPanel(new GridLayout(1, 2, 16, 0)); charts.setOpaque(false); charts.setAlignmentX(LEFT_ALIGNMENT);
        JPanel trend = card("Daily calorie consumption");
        JLabel weekCaption = new JLabel("Last seven days · logged meal data"); weekCaption.setForeground(UIConstants.TEXT_MUTED); weekCaption.setAlignmentX(LEFT_ALIGNMENT);
        trend.add(weekCaption); trend.add(Box.createVerticalStrut(6)); trend.add(weeklyCalorieChart);
        JPanel macrosCard = card("Macronutrient distribution");
        JLabel macroCaption = new JLabel("Today's calories from protein, carbohydrates and fat"); macroCaption.setForeground(UIConstants.TEXT_MUTED); macroCaption.setAlignmentX(LEFT_ALIGNMENT);
        macrosCard.add(macroCaption); macrosCard.add(Box.createVerticalStrut(6)); macrosCard.add(macroDistributionChart);
        charts.add(trend); charts.add(macrosCard); content.add(charts); content.add(Box.createVerticalStrut(16));

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0)); lower.setOpaque(false); lower.setAlignmentX(LEFT_ALIGNMENT);
        JPanel meals = card("Today's meals"); mealList.setVisibleRowCount(4); mealList.setFixedCellHeight(66); mealList.setBackground(Color.WHITE);
        mealList.setCellRenderer(new MealCardRenderer());
        JScrollPane mealScroll = new JScrollPane(mealList); mealScroll.setBorder(BorderFactory.createEmptyBorder());
        mealScroll.setPreferredSize(new Dimension(420, 250)); mealScroll.getVerticalScrollBar().setUnitIncrement(16);
        meals.add(mealScroll); meals.add(Box.createVerticalStrut(8)); integrationNote.setForeground(UIConstants.TEXT_MUTED); meals.add(integrationNote);
        lower.add(meals); lower.add(buildGoalsCard()); content.add(lower);
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null); scroll.getViewport().setBackground(UIConstants.BACKGROUND_COLOR); scroll.getVerticalScrollBar().setUnitIncrement(20);
        JPanel page = new JPanel(new BorderLayout()); page.setBackground(UIConstants.BACKGROUND_COLOR); page.add(scroll, BorderLayout.CENTER); return page;
    }
    private JPanel card(String heading) {
        JPanel p = Theme.card(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(17, 18, 17, 18));
        JLabel h = new JLabel(heading); h.setFont(UIConstants.FONT_SUBTITLE); h.setForeground(UIConstants.PRIMARY_DARK); h.setAlignmentX(LEFT_ALIGNMENT);
        p.add(h); p.add(Box.createVerticalStrut(12)); return p;
    }
    private JPanel buildTracker() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 0)); row.setOpaque(false);
        row.add(metricCard("Calories Consumed", calorieCardValue, calorieCardDetail, progress, Theme.PURPLE));
        row.add(metricCard("Protein", proteinCardValue, proteinCardDetail, proteinProgress, Theme.SUCCESS));
        row.add(metricCard("Carbohydrates", carbsCardValue, carbsCardDetail, carbsProgress, Theme.WARNING));
        row.add(metricCard("Fat", fatsCardValue, fatsCardDetail, fatsProgress, Theme.DANGER));
        return row;
    }

    private JPanel metricCard(String title, JLabel value, JLabel detail, JProgressBar bar, Color accent) {
        JPanel p = Theme.card(); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(14,15,14,15));
        JLabel heading = new JLabel(title,new DashboardMetricIcon(title,accent),SwingConstants.LEFT); heading.setIconTextGap(8);
        heading.setFont(UIConstants.FONT_BOLD); heading.setForeground(UIConstants.TEXT_PRIMARY); heading.setAlignmentX(LEFT_ALIGNMENT); p.add(heading); p.add(Box.createVerticalStrut(12));
        value.setFont(UIConstants.FONT_METRIC_VALUE); value.setForeground(accent); value.setAlignmentX(LEFT_ALIGNMENT);
        detail.setForeground(UIConstants.TEXT_MUTED); detail.setAlignmentX(LEFT_ALIGNMENT);
        bar.setStringPainted(false); bar.setForeground(accent); bar.setBackground(UIConstants.BACKGROUND_COLOR); bar.setBorderPainted(false); bar.setAlignmentX(LEFT_ALIGNMENT);
        p.add(value); p.add(Box.createVerticalStrut(5)); p.add(detail); p.add(Box.createVerticalStrut(12)); p.add(bar);
        p.setPreferredSize(new Dimension(205, 145)); return p;
    }

    private JPanel buildGoalsCard() {
        JPanel p = card("Daily Goals"); JPanel fields = new JPanel(new GridLayout(2,2,12,10)); fields.setOpaque(false);
        fields.add(goalField("Calories (kcal)",calorieGoal)); fields.add(goalField("Protein (g)",proteinGoal));
        fields.add(goalField("Carbohydrates (g)",carbsGoal)); fields.add(goalField("Fat (g)",fatGoal));
        p.add(fields); p.add(Box.createVerticalStrut(12));
        JButton save = new JButton("Save Goals"); save.addActionListener(e -> saveGoals());
        JButton refresh = new JButton("Refresh data"); refresh.addActionListener(e -> refreshSummary());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); actions.setOpaque(false); actions.add(save); actions.add(refresh);
        p.add(actions); p.add(Box.createVerticalStrut(5)); goalSaveStatus.setForeground(UIConstants.TEXT_MUTED); p.add(goalSaveStatus);
        if (currentUser == null) { save.setEnabled(false); goalSaveStatus.setText("Sign in to save personal daily goals."); }
        return p;
    }

    private JPanel goalField(String label, JTextField field) {
        JPanel p = new JPanel(new BorderLayout(0,4)); p.setOpaque(false); JLabel title = new JLabel(label); title.setForeground(UIConstants.TEXT_MUTED);
        p.add(title,BorderLayout.NORTH); field.setPreferredSize(new Dimension(120,36)); p.add(field,BorderLayout.CENTER); return p;
    }

    private static final class DashboardMetricIcon implements Icon {
        private final String title; private final Color color;
        DashboardMetricIcon(String title,Color color){this.title=title;this.color=color;}
        @Override public int getIconWidth(){return 22;} @Override public int getIconHeight(){return 22;}
        @Override public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.setColor(color);g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            String t=title.toLowerCase(java.util.Locale.ROOT);
            if(t.contains("calorie")){Path2D p=new Path2D.Double();p.moveTo(11,2);p.curveTo(15,7,18,9,16,15);p.curveTo(14,21,5,21,4,14);p.curveTo(3,10,7,7,8,4);p.curveTo(9,8,12,9,11,2);g.draw(p);}
            else if(t.contains("protein")){g.drawLine(4,11,18,11);g.drawLine(7,6,7,16);g.drawLine(5,6,9,6);g.drawLine(5,16,9,16);g.drawLine(15,6,15,16);g.drawLine(13,6,17,6);g.drawLine(13,16,17,16);}
            else if(t.contains("carbo")){g.drawLine(11,20,11,3);g.drawLine(11,8,6,5);g.drawLine(11,12,16,8);g.drawLine(11,16,6,13);g.drawLine(11,6,15,3);}
            else {Path2D p=new Path2D.Double();p.moveTo(11,2);p.curveTo(8,7,4,11,5,15);p.curveTo(6,21,16,21,17,15);p.curveTo(18,11,14,7,11,2);g.draw(p);}
            g.dispose();}
    }

    private static final class DashboardContent extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction){return 20;}
        @Override public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction){return Math.max(20,(orientation==SwingConstants.VERTICAL?visible.height:visible.width)-20);}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return false;}
    }
    private JPanel buildCalculatorPage() {
        ResponsivePagePanel p = new ResponsivePagePanel(); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); p.setOpaque(false); p.setBorder(new EmptyBorder(22,26,24,26));
        JLabel title=new JLabel("Nutrition Calculator");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel subtitle=new JLabel("Calculate the nutritional value of your selected foods and portions.");subtitle.setForeground(UIConstants.TEXT_MUTED);subtitle.setAlignmentX(LEFT_ALIGNMENT);p.add(title);p.add(Box.createVerticalStrut(4));p.add(subtitle);p.add(Box.createVerticalStrut(16));
        JPanel form = calculatorCard("Add food to your calculation");
        JPanel inputs=new JPanel(new GridBagLayout());inputs.setOpaque(false);GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(4,5,4,10);c.fill=GridBagConstraints.HORIZONTAL;c.gridy=0;c.weightx=.55;c.gridx=0;inputs.add(labeledInput("Food selection",foodBox),c);c.gridx=1;c.weightx=.25;inputs.add(labeledInput("Quantity",quantity),c);c.gridx=2;c.weightx=.20;inputs.add(labeledInput("Serving unit",calculatorUnit),c);form.add(inputs);
        JButton add = new JButton("Add Food"); add.setPreferredSize(new Dimension(145,38));add.addActionListener(e -> addCalculatorFood()); JPanel addRow=new JPanel(new FlowLayout(FlowLayout.LEFT,0,4));addRow.setOpaque(false);addRow.add(add);form.add(addRow);
        JButton update = new JButton("Update Selected Quantity"); update.addActionListener(e -> updateCalculatorFood());
        JButton remove = new JButton("Remove Selected"); remove.addActionListener(e -> removeCalculatorFood());
        JButton clear = new JButton("Clear All"); clear.addActionListener(e -> { calculatorItems.clear(); refreshCalculatorItems(); });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setOpaque(false);
        actions.add(update); actions.add(remove); actions.add(clear); form.add(actions);
        form.setAlignmentX(LEFT_ALIGNMENT);form.setMaximumSize(new Dimension(Integer.MAX_VALUE,250));p.add(form);p.add(Box.createVerticalStrut(14));
        quantity.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){calculatePortionQuietly();}public void removeUpdate(javax.swing.event.DocumentEvent e){calculatePortionQuietly();}public void changedUpdate(javax.swing.event.DocumentEvent e){calculatePortionQuietly();}});
        foodBox.addActionListener(e->{FoodItem f=(FoodItem)foodBox.getSelectedItem();calculatorUnit.setText(f==null?"—":f.getServingUnit());calculatePortionQuietly();});
        calculatorTable.setRowHeight(28);
        calculatorTable.setFillsViewportHeight(true);calculatorTable.getTableHeader().setReorderingAllowed(false);calculatorTable.setAutoCreateRowSorter(true);
        calculatorTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = calculatorTable.getSelectedRow();
            if(row>=0)row=calculatorTable.convertRowIndexToModel(row);
            if (row >= 0 && row < calculatorItems.size()) {
                CalculatorItem item = calculatorItems.get(row);
                foodBox.setSelectedItem(item.food());
                quantity.setText(String.valueOf(item.quantity()));
            }
        });
        JPanel selected=calculatorCard("Selected foods");JScrollPane tableScroll=new JScrollPane(calculatorTable);tableScroll.setPreferredSize(new Dimension(850,245));tableScroll.getViewport().setBackground(Color.WHITE);
        JPanel empty=new JPanel(new GridBagLayout());empty.setBackground(Color.WHITE);JLabel emptyText=new JLabel("No foods added yet. Choose a food and add a portion above.");emptyText.setForeground(UIConstants.TEXT_MUTED);empty.add(emptyText);
        JPanel tableStack=new JPanel(new CardLayout());tableStack.add(tableScroll,"rows");tableStack.add(empty,"empty");tableStack.setPreferredSize(new Dimension(850,245));selected.add(tableStack);selected.setAlignmentX(LEFT_ALIGNMENT);p.add(selected);p.add(Box.createVerticalStrut(12));
        JPanel totals=calculatorCard("Total nutrition");JPanel metricRow=new JPanel(new GridLayout(1,4,10,0));metricRow.setOpaque(false);String[] names={"Calories","Protein","Carbohydrates","Fats"};for(int i=0;i<4;i++)metricRow.add(calculatorMetricCard(names[i],calculatorMetricValues[i]));totals.add(metricRow);totals.setAlignmentX(LEFT_ALIGNMENT);totals.setMaximumSize(new Dimension(Integer.MAX_VALUE,150));p.add(totals);
        Runnable showState=()->((CardLayout)tableStack.getLayout()).show(tableStack,calculatorModel.getRowCount()==0?"empty":"rows");showState.run();
        calculatorModel.addTableModelListener(e->showState.run());
        return p;
    }

    private JPanel labeledInput(String label,JComponent input){JPanel p=new JPanel(new BorderLayout(0,5));p.setOpaque(false);JLabel caption=new JLabel(label);caption.setForeground(UIConstants.TEXT_MUTED);p.add(caption,BorderLayout.NORTH);if(input instanceof JTextField f)f.setPreferredSize(new Dimension(120,38));else input.setPreferredSize(new Dimension(180,38));p.add(input,BorderLayout.CENTER);return p;}
    private JPanel calculatorCard(String heading){JPanel p=card(heading);if(p.getComponentCount()>0&&p.getComponent(0) instanceof JLabel title){title.setHorizontalAlignment(SwingConstants.CENTER);title.setAlignmentX(Component.CENTER_ALIGNMENT);title.setMaximumSize(new Dimension(Integer.MAX_VALUE,title.getPreferredSize().height));}return p;}
    private JPanel calculatorMetricCard(String label,JLabel value){JPanel p=Theme.card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(10,12,10,12));JLabel h=new JLabel(label);h.setForeground(UIConstants.TEXT_MUTED);value.setFont(UIConstants.FONT_SUBTITLE);value.setForeground(UIConstants.PRIMARY_DARK);p.add(h);p.add(Box.createVerticalStrut(5));p.add(value);return p;}

    private void addCalculatorFood() {
        try {
            FoodItem food = (FoodItem) foodBox.getSelectedItem();
            double amount = ValidationUtils.parsePositiveDouble(quantity.getText(), "Quantity");
            calculatorItems.add(new CalculatorItem(food, amount, nutrition.calculate(food, amount)));
            refreshCalculatorItems();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void updateCalculatorFood() {
        int row = calculatorTable.getSelectedRow();
        if(row>=0)row=calculatorTable.convertRowIndexToModel(row);
        if (row < 0 || row >= calculatorItems.size()) {
            JOptionPane.showMessageDialog(this, "Select a food row to update.", "No Food Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            CalculatorItem old = calculatorItems.get(row);
            double amount = ValidationUtils.parsePositiveDouble(quantity.getText(), "Quantity");
            calculatorItems.set(row, new CalculatorItem(old.food(), amount, nutrition.calculate(old.food(), amount)));
            refreshCalculatorItems();
            calculatorTable.setRowSelectionInterval(row, row);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void removeCalculatorFood() {
        int row = calculatorTable.getSelectedRow();
        if(row>=0)row=calculatorTable.convertRowIndexToModel(row);
        if (row < 0 || row >= calculatorItems.size()) {
            JOptionPane.showMessageDialog(this, "Select a food row to remove.", "No Food Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        calculatorItems.remove(row);
        refreshCalculatorItems();
    }

    private void refreshCalculatorItems() {
        calculatorModel.setRowCount(0);
        double caloriesTotal = 0, proteinTotal = 0, carbsTotal = 0, fatsTotal = 0, fiberTotal = 0, sugarTotal = 0;
        boolean missingFiber = false, missingSugar = false;
        for (CalculatorItem item : calculatorItems) {
            Nutrition n = item.nutrition();
            caloriesTotal += n.getTotalCalories(); proteinTotal += n.getTotalProtein();
            carbsTotal += n.getTotalCarbs(); fatsTotal += n.getTotalFats();
            Double fiber = scaleOptional(item.food().getFiber(), item.food(), item.quantity());
            Double sugar = scaleOptional(item.food().getSugar(), item.food(), item.quantity());
            if (fiber == null) missingFiber = true; else fiberTotal += fiber;
            if (sugar == null) missingSugar = true; else sugarTotal += sugar;
            calculatorModel.addRow(new Object[]{item.food().getFoodName(), item.quantity(), item.food().getServingUnit(),
                    n.getTotalCalories(), n.getTotalProtein(), n.getTotalCarbs(), n.getTotalFats(),
                    fiber == null ? "—" : String.format(java.util.Locale.ROOT, "%.2f", fiber),
                    sugar == null ? "—" : String.format(java.util.Locale.ROOT, "%.2f", sugar)});
        }
        calculatorMetricValues[0].setText(String.format(java.util.Locale.ROOT,"%.1f kcal",caloriesTotal));
        calculatorMetricValues[1].setText(String.format(java.util.Locale.ROOT,"%.1f g",proteinTotal));
        calculatorMetricValues[2].setText(String.format(java.util.Locale.ROOT,"%.1f g",carbsTotal));
        calculatorMetricValues[3].setText(String.format(java.util.Locale.ROOT,"%.1f g",fatsTotal));
        calculatorTotals.setText(String.format(java.util.Locale.ROOT,
                "Combined total: %.1f kcal  |  Protein %.1fg  |  Carbs %.1fg  |  Fat %.1fg  |  Fiber %s  |  Sugar %s",
                caloriesTotal, proteinTotal, carbsTotal, fatsTotal,
                missingFiber ? String.format(java.util.Locale.ROOT, "%.1fg*", fiberTotal) : String.format(java.util.Locale.ROOT, "%.1fg", fiberTotal),
                missingSugar ? String.format(java.util.Locale.ROOT, "%.1fg*", sugarTotal) : String.format(java.util.Locale.ROOT, "%.1fg", sugarTotal))
                + (missingFiber || missingSugar ? "  (* known values only)" : ""));
    }

    private static Double scaleOptional(Double value, FoodItem food, double quantity) {
        if (value == null || food == null) return null;
        double serving = food.getDefaultServingSize() > 0 ? food.getDefaultServingSize() : 100.0;
        return Math.round(value * quantity / serving * 100.0) / 100.0;
    }

    private record CalculatorItem(FoodItem food, double quantity, Nutrition nutrition) { }
    private JPanel buildBMICalculatorSection() {
        JPanel form = new JPanel(new GridBagLayout());form.setOpaque(false);GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(7,8,7,8);c.fill=GridBagConstraints.HORIZONTAL;c.weightx=.5;
        height.setPreferredSize(new Dimension(150,38));weight.setPreferredSize(new Dimension(150,38));age.setPreferredSize(new Dimension(150,38));
        c.gridx=0;c.gridy=0;form.add(bmiInput("Height (cm)",height),c);c.gridx=1;form.add(bmiInput("Weight (kg)",weight),c);c.gridx=0;c.gridy=1;form.add(bmiInput("Age (years)",age),c);
        JButton calculate = new JButton("Calculate BMI");
        calculate.setPreferredSize(new Dimension(170,40));
        calculate.addActionListener(e -> calculateBMI());
        JPanel action=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));action.setOpaque(false);action.add(calculate);c.gridx=1;c.gridy=1;form.add(action,c);
        JPanel section=buildBMISection("Calculate your BMI",form);section.setMaximumSize(new Dimension(Integer.MAX_VALUE,260));return section;
    }

    private JPanel buildBMIResultSection() {
        JPanel result=Theme.card();result.setLayout(new BorderLayout(0,10));result.setBorder(new EmptyBorder(16,18,16,18));
        JLabel heading=new JLabel("Your BMI result");heading.setFont(UIConstants.FONT_SUBTITLE);heading.setForeground(UIConstants.PRIMARY_DARK);result.add(heading,BorderLayout.NORTH);
        JPanel body=new JPanel();body.setOpaque(false);body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));bmiResult.setText("Enter your height and weight to discover your BMI.");bmiResult.setFont(UIConstants.FONT_BODY);bmiResult.setForeground(UIConstants.TEXT_MUTED);body.add(bmiResult);body.add(Box.createVerticalStrut(12));JLabel refTitle=new JLabel("Healthy weight reference");refTitle.setFont(UIConstants.FONT_BOLD);refTitle.setForeground(UIConstants.PRIMARY_DARK);body.add(refTitle);body.add(Box.createVerticalStrut(4));healthyRange.setForeground(UIConstants.TEXT_MUTED);body.add(healthyRange);JLabel caveat=new JLabel("BMI is a screening measure, not a medical diagnosis.");caveat.setForeground(UIConstants.TEXT_MUTED);body.add(Box.createVerticalStrut(7));body.add(caveat);result.add(body,BorderLayout.CENTER);result.setMaximumSize(new Dimension(Integer.MAX_VALUE,260));return result;
    }

    private JPanel bmiInput(String label,JTextField field){JPanel p=new JPanel(new BorderLayout(0,5));p.setOpaque(false);JLabel title=new JLabel(label);title.setForeground(UIConstants.TEXT_PRIMARY);p.add(title,BorderLayout.NORTH);p.add(field,BorderLayout.CENTER);return p;}

    /** Kept for the existing nutrition tools navigation; the main health page uses these same sections inline. */
    private JPanel buildBMIPage() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setOpaque(false);
        page.add(buildBMICalculatorSection());
        page.add(Box.createVerticalStrut(12));
        page.add(buildBMISection("BMI category scale", bmiScale));
        page.add(Box.createVerticalStrut(12));
        page.add(buildBMIResultSection());
        return page;
    }
    private JPanel line(String label,JComponent input){JPanel r=new JPanel(new FlowLayout(FlowLayout.LEFT,5,5));r.setOpaque(false);r.setAlignmentX(LEFT_ALIGNMENT);r.add(new JLabel(label));r.add(input);return r;}
    private void loadFoods(){try(java.sql.Connection ignored=DBConnection.getConnection()){for(FoodItem f:foods.getAllFoods())foodBox.addItem(f);}catch(Exception ex){portionResult.setText("Could not load foods from MySQL: "+ex.getMessage());}}
    private int userId(){if(currentUser==null)return 0;int id=currentUser.getCurrentUserId();return id>0?id:0;}
    private void loadGoals(){if(userId()<=0)return;try{DailyGoals g=caloriesService.getGoals(userId());if(g!=null){calorieGoal.setText(String.valueOf(g.getCalories()));proteinGoal.setText(String.valueOf(g.getProtein()));carbsGoal.setText(String.valueOf(g.getCarbohydrates()));fatGoal.setText(String.valueOf(g.getFats()));}}catch(RuntimeException ex){integrationNote.setText(ex.getMessage());}}
    private void saveGoals(){try{if(userId()<=0)throw new IllegalStateException("Sign in to save personal daily goals.");DailyGoals g=new DailyGoals(userId(),readGoal(calorieGoal,"Calorie"),readGoal(proteinGoal,"Protein"),readGoal(carbsGoal,"Carbohydrate"),readGoal(fatGoal,"Fat"));caloriesService.saveGoals(g);goalSaveStatus.setForeground(UIConstants.ACCENT_COLOR);goalSaveStatus.setText("Daily goals saved.");refreshSummary();}catch(RuntimeException ex){goalSaveStatus.setForeground(UIConstants.DANGER_COLOR);goalSaveStatus.setText(ex.getMessage());}}
    private double readGoal(JTextField f,String label){return ValidationUtils.parseNonNegativeDouble(f.getText(),label+" goal");}
    public void refreshDashboard(){refreshSummary();}
    private void refreshSummary(){try{
        LocalDate today=LocalDate.now(); Nutrition n=caloriesService.getDailyTotals(today);
        calories.setText(String.format("%.1f kcal consumed",n.getTotalCalories()));
        macros.setText(String.format("Protein %.1fg     Carbs %.1fg     Fat %.1fg",n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()));
        loadMealSummary();
        DailyGoals goals=userId()>0?caloriesService.getGoals(userId()):null;
        updateMetric(calorieCardValue,calorieCardDetail,progress,n.getTotalCalories(),goals==null?0:goals.getCalories(),"kcal");
        updateMetric(proteinCardValue,proteinCardDetail,proteinProgress,n.getTotalProtein(),goals==null?0:goals.getProtein(),"g");
        updateMetric(carbsCardValue,carbsCardDetail,carbsProgress,n.getTotalCarbs(),goals==null?0:goals.getCarbohydrates(),"g");
        updateMetric(fatsCardValue,fatsCardDetail,fatsProgress,n.getTotalFats(),goals==null?0:goals.getFats(),"g");
        if(goals!=null){Nutrition left=nutrition.remainingTargets(goals,n);remaining.setText(String.format("Remaining: %.1f kcal · P %.1fg · C %.1fg · F %.1fg",left.getTotalCalories(),left.getTotalProtein(),left.getTotalCarbs(),left.getTotalFats()));}
        weeklyCalorieChart.load(today);
        macroDistributionChart.setNutrition(n);
        if(goals!=null) integrationNote.setText("Goal intake is personal; meal totals are app-wide because meal records are not user-linked.");
        else integrationNote.setText("Meal totals are app-wide because meal records are not user-linked.");
    }catch(RuntimeException ex){calories.setText("Daily nutrition unavailable");macros.setText(ex.getMessage());remaining.setText("Database query failed; no totals were assumed.");progress.setValue(0);proteinProgress.setValue(0);carbsProgress.setValue(0);fatsProgress.setValue(0);mealModel.clear();weeklyCalorieChart.setUnavailable();macroDistributionChart.setUnavailable();}}

    private void updateMetric(JLabel value,JLabel detail,JProgressBar bar,double consumed,double goal,String unit){
        value.setText(String.format(java.util.Locale.ROOT,"%.1f %s",consumed,unit));
        if(goal>0){double left=Math.max(0,goal-consumed);detail.setText(String.format(java.util.Locale.ROOT,"Target %.1f %s · %.1f remaining",goal,unit,left));setGoalProgress(bar,consumed,goal,"");}
        else{detail.setText("Daily target not set");bar.setValue(0);}
    }
    private void loadMealSummary(){mealModel.clear();for(String meal:new NutritionDAO().getDailyMealNutritionDescriptions(LocalDate.now()))mealModel.addElement(meal);if(mealModel.isEmpty())mealModel.addElement("No meals recorded today.");}
    private static void setMacroProgress(JProgressBar bar,double consumed,double goal,String nutrient){
        if(goal<=0){bar.setValue(0);bar.setString(nutrient+": goal not set");return;}
        setGoalProgress(bar,consumed,goal,String.format("%s %.1f / %.1f g · app-wide intake",nutrient,consumed,goal));
    }
    private static void setGoalProgress(JProgressBar bar,double consumed,double goal,String label){
        int percentage=(int)Math.min(100,Math.round(consumed*100.0/goal));
        bar.setValue(percentage);bar.setString(label+" ("+percentage+"%)");
    }
    private void calculatePortionQuietly(){try{FoodItem selected=(FoodItem)foodBox.getSelectedItem();String q=quantity.getText().trim();if(selected==null||q.isEmpty())return;double amount=Double.parseDouble(q);if(amount<=0)return;Nutrition n=nutrition.calculate(selected,amount);portionResult.setText(String.format("Selected portion: %.1f kcal  |  Protein %.1fg  |  Carbs %.1fg  |  Fat %.1fg  |  Fiber %s  |  Sugar %s",n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats(),formatOptional(scaleOptional(selected.getFiber(),selected,amount)),formatOptional(scaleOptional(selected.getSugar(),selected,amount))));}catch(RuntimeException ignored){portionResult.setText("Enter a positive quantity to calculate.");}}
    private void calculatePortion(){try{double amount=ValidationUtils.parsePositiveDouble(quantity.getText(),"Quantity");FoodItem selected=(FoodItem)foodBox.getSelectedItem();Nutrition n=nutrition.calculate(selected,amount);portionResult.setText(String.format("%.1f kcal  |  Protein %.1fg  |  Carbs %.1fg  |  Fat %.1fg  |  Fiber %s  |  Sugar %s",n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats(),formatOptional(scaleOptional(selected.getFiber(),selected,amount)),formatOptional(scaleOptional(selected.getSugar(),selected,amount))));}catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Invalid input",JOptionPane.WARNING_MESSAGE);}}
    private static String formatOptional(Double value){return value==null?"not available":String.format(java.util.Locale.ROOT,"%.1fg",value);}
    private void calculateBMI(){
        try {
            double h=ValidationUtils.parsePositiveDouble(height.getText(),"Height");
            double w=ValidationUtils.parsePositiveDouble(weight.getText(),"Weight");
            int years=Integer.parseInt(age.getText().trim());
            double value=bmi.calculate(w,h);
            String category=bmi.explanation(value,years);
            double[] range=bmi.adultReferenceRange(h,years);
            if(range==null)healthyRange.setText("<html><div style='width:360px'>Adult categories do not apply under age 20. Age- and sex-specific BMI-for-age interpretation is needed.</div></html>");
            else healthyRange.setText(String.format(java.util.Locale.ROOT,"<html><div style='width:360px'>Estimated adult reference: %.1f–%.1f kg at %.1f cm.</div></html>",range[0],range[1],h));
            String resultCategory=years<20?"Age-specific interpretation needed":category.replace("Adult screening category: ","");
            double boundaryDelta=value<18.5?18.5-value:value>=25?value-24.9:0;
            String delta=years<20?"Adult category distance is not shown for people under 20.":boundaryDelta==0?"Within the adult normal BMI range.":String.format(java.util.Locale.ROOT,"%.1f BMI points from the nearest normal-range boundary.",boundaryDelta);
            Color categoryColor=years<20?UIConstants.TEXT_MUTED:value<18.5?Theme.WARNING:value<25?Theme.SUCCESS:value<30?Theme.WARNING:Theme.DANGER;
            bmiResult.setForeground(categoryColor);String categoryHex=String.format(java.util.Locale.ROOT,"#%02X%02X%02X",categoryColor.getRed(),categoryColor.getGreen(),categoryColor.getBlue());bmiResult.setText(String.format(java.util.Locale.ROOT,"<html><div style='width:360px'><span style='font-size:26pt;color:%s'><b>BMI %.1f</b></span><br><b style='color:%s'>%s</b><br>Current weight %.1f kg · Height %.1f cm<br>%s</div></html>",categoryHex,value,categoryHex,resultCategory,w,h,delta));
            bmiScale.setBMI(value,years>=20);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,"Enter age as a whole number from 1 to 120.","Invalid input",JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,ex.getMessage(),"Invalid input",JOptionPane.WARNING_MESSAGE);
        }
    }

    private final class MealCardRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){
            JLabel label=(JLabel)super.getListCellRendererComponent(list,value,index,selected,focus);
            String clean=value==null?"":value.toString();
            int split=clean.indexOf(" · ");
            String first=split<0?clean:clean.substring(0,split);
            String rest=split<0?"":java.util.Arrays.stream(clean.substring(split+3).split(" · "))
                    .map(this::escapeHtml).collect(java.util.stream.Collectors.joining("<br>"));
            label.setText("<html><b>"+escapeHtml(first)+"</b>"+(rest.isEmpty()?"":"<br><span style='color:#777080'>"+rest+"</span>")+"</html>");
            label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,UIConstants.BORDER_COLOR),new EmptyBorder(7,9,7,9)));
            label.setOpaque(true);label.setBackground(selected?UIConstants.BACKGROUND_COLOR:Color.WHITE);label.setForeground(UIConstants.TEXT_PRIMARY);return label;
        }
        private String escapeHtml(String value){return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
    }

    private static final class WeeklyCalorieChart extends JPanel {
        private final LocalDate[] dates=new LocalDate[7]; private final double[] values=new double[7]; private boolean available; private String status="Loading nutrition history..."; private int requestToken;
        WeeklyCalorieChart(){setOpaque(false);setPreferredSize(new Dimension(420,210));setMinimumSize(new Dimension(260,190));}
        void load(LocalDate end){int token=++requestToken;available=false;status="Loading nutrition history...";repaint();LocalDate[] requestedDates=new LocalDate[7];for(int i=0;i<7;i++)requestedDates[i]=end.minusDays(6-i);new SwingWorker<double[],Void>(){
            @Override protected double[] doInBackground(){double[] result=new double[7];for(var day:new NutritionDAO().getDailySummaries(requestedDates[0],requestedDates[6])){int index=(int)java.time.temporal.ChronoUnit.DAYS.between(requestedDates[0],day.getDate());if(index>=0&&index<7)result[index]=day.getNutrition().getTotalCalories();}return result;}
            @Override protected void done(){if(token!=requestToken)return;try{double[] result=get();System.arraycopy(result,0,values,0,7);System.arraycopy(requestedDates,0,dates,0,7);available=true;repaint();}catch(Exception ex){setUnavailable();}}
        }.execute();}
        void setUnavailable(){available=false;status="Nutrition history unavailable";repaint();}
        @Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int left=38,top=18,right=getWidth()-14,bottom=getHeight()-32,w=right-left,h=bottom-top;
            if(!available){g.setColor(UIConstants.TEXT_MUTED);g.drawString(status,left,top+25);g.dispose();return;}
            double max=0;for(double v:values)max=Math.max(max,v);if(max<=0){g.setColor(UIConstants.TEXT_MUTED);g.drawString("No meals logged in the last seven days",left,top+25);g.dispose();return;}
            max=Math.ceil(max/250.0)*250.0;g.setFont(new Font("Segoe UI",Font.PLAIN,11));
            for(int tick=0;tick<=4;tick++){int y=bottom-(h*tick/4);g.setColor(UIConstants.BORDER_COLOR);g.drawLine(left,y,right,y);g.setColor(UIConstants.TEXT_MUTED);g.drawString(String.valueOf((int)(max*tick/4)),2,y+4);}
            int slot=w/7;for(int i=0;i<7;i++){int bh=(int)Math.round(h*values[i]/max);int x=left+i*slot+Math.max(3,slot/5);g.setColor(Theme.SECONDARY_PURPLE);g.fillRoundRect(x,bottom-bh,Math.max(8,slot*3/5),bh,8,8);g.setColor(UIConstants.TEXT_MUTED);g.drawString(dates[i].getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,java.util.Locale.getDefault()),x-2,bottom+17);}
            g.dispose();}
    }

    private static final class MacroDistributionChart extends JPanel {
        private Nutrition nutrition=new Nutrition(); private boolean available=true;
        MacroDistributionChart(){setOpaque(false);setPreferredSize(new Dimension(420,210));setMinimumSize(new Dimension(260,190));}
        void setNutrition(Nutrition value){nutrition=value==null?new Nutrition():value;available=true;repaint();}
        void setUnavailable(){available=false;repaint();}
        @Override protected void paintComponent(Graphics graphics){super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int left=16,top=34,width=getWidth()-32;
            if(!available){g.setColor(UIConstants.TEXT_MUTED);g.drawString("Nutrition totals unavailable",left,top);g.dispose();return;}
            double p=nutrition.getTotalProtein()*4,c=nutrition.getTotalCarbs()*4,f=nutrition.getTotalFats()*9,total=p+c+f;
            if(total<=0){g.setColor(UIConstants.TEXT_MUTED);g.drawString("No meal data recorded today",left,top);g.dispose();return;}
            int x=left;double[] values={p,c,f};Color[] colors={Theme.SUCCESS,Theme.SECONDARY_PURPLE,Theme.WARNING};String[] names={"Protein","Carbohydrates","Fat"};
            for(int i=0;i<values.length;i++){int segment=(int)Math.round(width*values[i]/total);g.setColor(colors[i]);g.fillRoundRect(x,top,Math.max(0,segment),22,10,10);x+=segment;}
            g.setFont(new Font("Segoe UI",Font.PLAIN,13));int y=top+57;for(int i=0;i<values.length;i++){double grams=i==0?nutrition.getTotalProtein():i==1?nutrition.getTotalCarbs():nutrition.getTotalFats();double pct=values[i]*100/total;g.setColor(colors[i]);g.fillOval(left,y-10,10,10);g.setColor(UIConstants.TEXT_PRIMARY);g.drawString(String.format(java.util.Locale.ROOT,"%s  %.1f g  ·  %.0f%%",names[i],grams,pct),left+18,y);y+=35;}
            g.dispose();}
    }

    /** Adult BMI reference bands; the marker is disabled for under-20 results. */
    private static final class BMICategoryScale extends JPanel {
        private double bmiValue;
        private boolean showMarker;
        BMICategoryScale(){setOpaque(false);setPreferredSize(new Dimension(700,78));setMinimumSize(new Dimension(300,78));}
        void setBMI(double value,boolean adult){bmiValue=value;showMarker=adult;repaint();}
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int left=12,top=20,width=Math.max(1,getWidth()-24),barHeight=24;
            Color[] colors={Theme.PURPLE,Theme.SUCCESS,Theme.WARNING,Theme.DANGER};
            String[] labels={"Underweight <18.5","Normal 18.5–24.9","Overweight 25–29.9","Obesity ≥30"};
            double[] spans={8.5,6.5,5.0,10.0};
            int x=left;
            for(int i=0;i<spans.length;i++){
                int segment=(int)Math.round(width*spans[i]/30.0);
                g.setColor(colors[i]);g.fillRect(x,top,segment,barHeight);
                g.setColor(Color.DARK_GRAY);g.drawString(labels[i],x+3,top+barHeight+18);
                x+=segment;
            }
            if(showMarker){
                double normalized=Math.max(0,Math.min(30,bmiValue-10));
                int markerX=left+(int)Math.round(width*normalized/30.0);
                g.setColor(UIConstants.PRIMARY_DARK);g.fillPolygon(new int[]{markerX,markerX-7,markerX+7},new int[]{top-2,top-12,top-12},3);
                g.drawString(String.format(java.util.Locale.ROOT,"BMI %.1f",bmiValue),Math.max(left,Math.min(markerX-25,getWidth()-72)),top-14);
            } else if(bmiValue>0){
                g.setColor(UIConstants.TEXT_MUTED);g.drawString(String.format(java.util.Locale.ROOT,"BMI %.1f · age-specific interpretation needed",bmiValue),left,top-3);
            } else {
                g.setColor(UIConstants.TEXT_MUTED);g.drawString("Adult reference scale · calculate BMI to show your marker",left,top-3);
            }
            g.dispose();
        }
    }
}
