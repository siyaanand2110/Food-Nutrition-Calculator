package nutritrack.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.geom.Path2D;
import javax.swing.Icon;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.ui.AdminPanel;
import nutritrack.usermanagement.ui.LoginFrame;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.usermanagement.ui.UserProfilePanel;

/** Main application frame with persistent navigation and a workspace for each module. */
public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel workspace = new JPanel(cards);
    private final JPanel navigation = new JPanel(new GridLayout(0, 1, 0, 6));
    private final List<JButton> navigationButtons = new ArrayList<>();
    private final JLabel pageTitle = new JLabel("Food Catalog");
    private final JLabel notification = new JLabel("Welcome to NutriTrack");
    private JPanel sidebar;
    private boolean compactNavigation = SettingsPanel.isCompactPreferred();

    public MainFrame() { this(null); }

    /** Supply Member 1's current-user adapter when authentication is available. */
    public MainFrame(CurrentUserProvider currentUser) {
        super("NutriTrack - Food & Nutrition Calculator");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1440, 900);
        setMinimumSize(new Dimension(1080, 720));
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());
        workspace.setBackground(Theme.BG);

        FoodManagementPanel food = new FoodManagementPanel();
        MealCreationPanel meals = new MealCreationPanel();
        NutritionDashboardPanel dashboard = new NutritionDashboardPanel(currentUser, "overview", false);
        NutritionDashboardPanel calculator = new NutritionDashboardPanel(currentUser, "calculator", false);
        NutritionDashboardPanel health = new NutritionDashboardPanel(currentUser, "health", false);
        MealHistoryPanel history = new MealHistoryPanel();
        PlannerPanel planner = new PlannerPanel();
        meals.addPropertyChangeListener("mealSaved", event -> {
            dashboard.refreshDashboard();
            history.refreshHistory();
        });

        // Primary modules requested for the desktop application.
        addPage("Dashboard", dashboard);
        addPage("Food Database", food);
        addPage("Barcode Scanner", new BarcodePanel());
        addPage("Nutrition Calculator", calculator);
        addPage("BMI & Health Tracker", health);
        addPage("Meal Planner", planner);
        addPage("Recommendations", new RecommendationsPanel(currentUser));
        addPage("Water Tracker", new WaterTrackerPanel());
        addPage("Nutrition Reports", new NutritionReportsPanel());
        if (currentUser instanceof User user) addPage("My Profile", new UserProfilePanel(user));
        addPage("Settings", new SettingsPanel(currentUser, this::setCompactNavigation));

        // Existing specialized tools remain available in the same sidebar.
        addPage("Meal Builder", meals);
        addPage("Meal History", history);
        addPage("Nutrition Goals", new NutritionGoalsPanel(currentUser));
        addPage("Nutrition Insights", new NutritionInsightsPanel(currentUser));
        JPanel analyticsPage = new JPanel(new BorderLayout());
        analyticsPage.add(new JScrollPane(new NutritionAnalyticsPanel(currentUser)), BorderLayout.CENTER);
        addPage("Weekly Analytics", analyticsPage);
        addPage("Food Comparison", new FoodComparisonPanel());
        if (currentUser instanceof User user) {
            if ("ADMIN".equals(user.getRole())) addPage("Account Management", new AdminPanel(user));
        }

        sidebar = createSidebar(currentUser);
        JPanel rightSide = new JPanel(new BorderLayout());
        rightSide.setBackground(Theme.BG);
        rightSide.add(createTopBar(currentUser), BorderLayout.NORTH);
        rightSide.add(workspace, BorderLayout.CENTER);
        add(sidebar, BorderLayout.WEST);
        add(rightSide, BorderLayout.CENTER);
        showPage("Dashboard");
    }

    private JPanel createSidebar(CurrentUserProvider currentUser) {
        JPanel sidebar = new JPanel(new BorderLayout(0, 18)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.setColor(Theme.SIDEBAR);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(compactNavigation ? 208 : 230, 0));
        sidebar.setBorder(new EmptyBorder(26, 12, 18, 12));

        JPanel brand = new JPanel(new BorderLayout(0, 4));
        brand.setOpaque(false);
        JLabel name = new JLabel("NutriTrack", new SidebarIcon("brand", Color.WHITE, 32), SwingConstants.LEFT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 28));
        name.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("Food & Health Suite");
        tagline.setForeground(Color.WHITE);
        tagline.setBorder(new EmptyBorder(0, 8, 10, 0));
        brand.add(name, BorderLayout.NORTH);
        brand.add(tagline, BorderLayout.CENTER);

        navigation.setOpaque(false);
        navigation.setBorder(new EmptyBorder(6, 0, 0, 0));
        JScrollPane navScroll = new JScrollPane(navigation,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.setBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.getVerticalScrollBar().setUnitIncrement(18);

        JButton logout = navButton("Logout", navIconFor("Logout"));
        logout.setForeground(Color.WHITE);
        logout.setBackground(Theme.PURPLE);
        logout.putClientProperty("nutritrack.variant", "navigation");
        logout.addActionListener(event -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navScroll, BorderLayout.CENTER);
        sidebar.add(logout, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createTopBar(CurrentUserProvider currentUser) {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(15, 24, 12, 24));
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        pageTitle.setForeground(Theme.DARK);
        header.add(pageTitle, BorderLayout.WEST);

        JPanel details = new JPanel(new GridLayout(0, 1, 0, 2));
        details.setOpaque(false);
        details.setBorder(new EmptyBorder(0, 0, 0, 0));
        JLabel identity = new JLabel(currentUser instanceof User user
                ? user.getFullName() + "  |  " + user.getRole()
                : "Guest  |  STUDENT", SwingConstants.RIGHT);
        identity.setForeground(Theme.DARK);
        notification.setHorizontalAlignment(SwingConstants.RIGHT);
        notification.setForeground(Theme.MUTED);
        details.add(identity);
        details.add(notification);
        header.add(details, BorderLayout.EAST);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(15, 24, 12, 24)));
        return header;
    }

    private void addPage(String name, JPanel panel) {
        panel.setName(name);
        workspace.add(panel, name);
        Theme.styleTree(panel);
        JButton button = navButton(name, navIconFor(name));
        button.putClientProperty("nutritrack.page", name);
        button.addActionListener(event -> showPage(name));
        navigationButtons.add(button);
        navigation.add(button);
    }

    private JButton navButton(String text, Icon icon) {
        JButton button = new JButton(text);
        button.setIcon(icon);
        button.setIconTextGap(12);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setPreferredSize(new Dimension(compactNavigation ? 182 : 205, compactNavigation ? 38 : 44));
        button.setBorder(new EmptyBorder(9, 14, 9, 12));
        button.putClientProperty("nutritrack.variant", "navigation");
        Theme.styleTree(button);
        return button;
    }

    private void showPage(String name) {
        cards.show(workspace, name);
        pageTitle.setText("Dashboard".equals(name) ? "NutriTrack Dashboard" : name);
        notification.setText("Opened " + name + ".");
        for (JButton button : navigationButtons) {
            boolean selected = name.equals(button.getClientProperty("nutritrack.page"));
            button.putClientProperty("nutritrack.selected", selected);
            Theme.styleTree(button);
        }
        workspace.revalidate();
        workspace.repaint();
    }

    private void setCompactNavigation(boolean compact) {
        compactNavigation = compact;
        if (sidebar != null) sidebar.setPreferredSize(new Dimension(compact ? 208 : 230, 0));
        for (JButton button : navigationButtons)
            button.setPreferredSize(new Dimension(compact ? 182 : 205, compact ? 38 : 44));
        if (sidebar != null) { sidebar.revalidate(); sidebar.repaint(); }
    }

    private static Icon navIconFor(String name) {
        String kind = switch (name) {
            case "Food Catalog", "Food Database" -> "food";
            case "Meal Builder" -> "meal";
            case "Nutrition Calculator" -> "calculator";
            case "Nutrition Dashboard", "Dashboard", "Weekly Analytics" -> "chart";
            case "Meal History" -> "history";
            case "Weekly Planner", "Meal Planner" -> "calendar";
            case "BMI & Health Tracker" -> "health";
            case "Recommendations" -> "bulb";
            case "Nutrition Insights" -> "insights";
            case "Reports", "Nutrition Reports", "Reports & Analytics" -> "report";
            case "Barcode Scanner" -> "barcode";
            case "Nutrition Goals" -> "target";
            case "Food Comparison" -> "compare";
            case "Water Tracker" -> "target";
            case "My Profile", "Profile" -> "health";
            case "Settings" -> "target";
            case "Logout" -> "logout";
            default -> "chart";
        };
        return new SidebarIcon(kind, Color.WHITE, 18);
    }

    private static final class SidebarIcon implements Icon {
        private final String kind;
        private final Color color;
        private final int size;
        SidebarIcon(String kind, Color color, int size) { this.kind=kind; this.color=color; this.size=size; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g=(Graphics2D)graphics.create(); g.translate(x,y); g.scale(size/20.0,size/20.0);
            g.setColor(color); g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(kind) {
                case "food" -> {g.drawLine(5,3,5,9);g.drawLine(3,3,3,6);g.drawLine(7,3,7,6);g.drawLine(5,9,5,18);g.drawLine(14,3,14,18);g.drawArc(11,3,6,8,260,180);}
                case "meal" -> {g.drawOval(4,5,12,12);g.drawOval(7,8,6,6);g.drawLine(2,5,2,16);g.drawLine(18,5,18,16);}
                case "calculator" -> {g.drawRoundRect(4,2,12,16,2,2);g.drawRect(7,5,6,3);for(int r=0;r<2;r++)for(int c=0;c<3;c++)g.fillOval(7+c*3,10+r*3,1,1);}
                case "chart","compare" -> {g.drawLine(3,17,18,17);g.drawLine(4,16,4,4);g.fillRoundRect(7,10,3,6,1,1);g.fillRoundRect(12,6,3,10,1,1);}
                case "history" -> {g.drawOval(3,3,14,14);g.drawLine(10,5,10,10);g.drawLine(10,10,14,12);}
                case "calendar" -> {g.drawRoundRect(3,4,14,13,2,2);g.drawLine(3,8,17,8);g.drawLine(7,2,7,6);g.drawLine(13,2,13,6);g.fillRect(6,10,2,2);g.fillRect(11,10,2,2);}
                case "health" -> {Path2D h=new Path2D.Double();h.moveTo(10,17);h.curveTo(8,15,2,11,3,7);h.curveTo(4,3,8,4,10,7);h.curveTo(13,3,17,4,17,8);h.curveTo(17,12,12,15,10,17);g.draw(h);g.drawLine(3,10,7,10);g.drawLine(7,10,9,7);g.drawLine(9,7,11,13);g.drawLine(11,13,13,10);g.drawLine(13,10,17,10);}
                case "bulb" -> {g.drawOval(5,2,10,11);g.drawLine(7,13,7,16);g.drawLine(13,13,13,16);g.drawLine(7,16,13,16);g.drawLine(8,18,12,18);}
                case "report" -> {g.drawRoundRect(4,2,12,16,1,1);g.drawLine(7,7,13,7);g.drawLine(7,10,13,10);g.drawLine(7,13,11,13);}
                case "barcode" -> {int[] widths={1,2,1,1,3,1,2,1};int at=3;for(int w:widths){g.fillRect(at,4,w,12);at+=w+1;}}
                case "target" -> {g.drawOval(3,3,14,14);g.drawOval(6,6,8,8);g.fillOval(9,9,3,3);}
                case "insights" -> {g.drawOval(4,3,12,13);g.drawLine(7,17,13,17);g.drawLine(8,19,12,19);g.drawLine(8,7,10,9);g.drawLine(10,9,12,7);}
                case "logout" -> {g.drawRoundRect(3,2,9,16,1,1);g.drawLine(9,10,18,10);g.drawLine(14,6,18,10);g.drawLine(14,14,18,10);}
                case "brand" -> {g.drawOval(3,3,14,14);g.drawLine(7,14,13,6);g.drawLine(8,11,6,8);g.drawLine(10,9,14,10);}
                default -> g.drawOval(4,4,12,12);
            }
            g.dispose();
        }
    }


}
