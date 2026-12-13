package nutritrack.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.service.UserSession;
import nutritrack.usermanagement.ui.AdminPanel;
import nutritrack.usermanagement.ui.LoginFrame;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.usermanagement.ui.UserProfilePanel;
import nutritrack.utils.UIConstants;

/** Main desktop window and integration point for the team's feature panels. */
public class MainFrame extends JFrame {
    private static final Color SIDEBAR = Theme.PURPLE;
    private static final String HOME = "dashboard";

    private final User signedInUser;
    private final CardLayout screenLayout = new CardLayout();
    private final JPanel screens = new JPanel(screenLayout);
    private final JPanel navigation = new JPanel();
    private final Map<String, JComponent> modules = new LinkedHashMap<>();
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final JLabel notification = new JLabel("Notifications: You're all caught up.");
    private JLabel identityLabel;
    private UserProfilePanel profilePanel;
    private NutritionDashboardPanel nutritionPanel;
    private MealHistoryPanel reportsPanel;
    private BarcodePanel barcodePanel;
    private MealCreationPanel mealPanel;

    /** Retained for standalone team UI entry points. */
    public MainFrame() { this(UserSession.getCurrentUser()); }

    public MainFrame(User signedInUser) {
        super("NutriTrack - Food & Nutrition Calculator");
        this.signedInUser = signedInUser;
        if (signedInUser != null) UserSession.start(signedInUser);
        Theme.install();
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(900, 650));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UIConstants.BACKGROUND_COLOR);
        setLayout(new BorderLayout());

        buildScreens();
        add(createSidebar(), BorderLayout.WEST);
        add(createWorkspace(), BorderLayout.CENTER);
        Theme.styleTree(this);
        showScreen(HOME);
    }

    private void buildScreens() {
        FoodManagementPanel foodPanel = new FoodManagementPanel();
        barcodePanel = new BarcodePanel();
        mealPanel = new MealCreationPanel();
        nutritionPanel = new NutritionDashboardPanel();
        reportsPanel = new MealHistoryPanel();
        mealPanel.addPropertyChangeListener("mealSaved", event -> {
            nutritionPanel.refreshDashboard();
            reportsPanel.refreshHistory();
            showNotification("Meal saved. Nutrition and report views were refreshed.");
        });

        addScreen(HOME, createDashboard(), "Dashboard");
        addScreen("food", foodPanel, "Food Database");
        addScreen("barcode", barcodePanel, "Barcode Scanner");
        addScreen("nutrition", nutritionPanel, "Nutrition Calculator");
        addScreen("bmi", placeholder("BMI & Health Tracker",
                "This panel is ready for the health-tracking team's BMI and weight-history screen."), "BMI & Health Tracker");
        addScreen("meals", mealPanel, "Meal Planner");
        addScreen("recommendations", placeholder("Recommendations",
                "Connect the recommendations panel here when that team module is available."), "Recommendations");
        addScreen("reports", reportsPanel, "Reports");

        if (signedInUser != null) {
            profilePanel = new UserProfilePanel(signedInUser);
            profilePanel.addPropertyChangeListener("profileUpdated", event -> refreshIdentity());
            addScreen("profile", profilePanel, "Profile");
            if (UserSession.isAdmin()) addScreen("admin", new AdminPanel(signedInUser), "Admin Dashboard");
        } else {
            addScreen("profile", placeholder("Profile", "Sign in to view and update your profile."), "Profile");
        }
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("NutriTrack");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("Segoe UI", Font.BOLD, 23));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(brand);
        JLabel caption = new JLabel("  FOOD & WELLNESS");
        caption.setForeground(new Color(211, 203, 232));
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        caption.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(caption);
        sidebar.add(Box.createVerticalStrut(24));

        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        sidebar.add(navigation);
        sidebar.add(Box.createVerticalGlue());

        if (signedInUser != null) {
            JButton logout = createNavigationButton("Logout");
            logout.addActionListener(event -> logout());
            sidebar.add(logout);
        }
        return sidebar;
    }

    private JPanel createWorkspace() {
        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("NutriTrack Dashboard");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Theme.DARK);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        if (signedInUser != null) {
            identityLabel = new JLabel(signedInUser.getFullName() + "  |  " + signedInUser.getRole());
            identityLabel.setForeground(Theme.DARK);
            identityLabel.setAlignmentX(RIGHT_ALIGNMENT);
            right.add(identityLabel);
        }
        notification.setForeground(Theme.MUTED);
        notification.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        notification.setAlignmentX(RIGHT_ALIGNMENT);
        right.add(notification);
        header.add(right, BorderLayout.EAST);

        screens.setBackground(UIConstants.BACKGROUND_COLOR);
        workspace.add(header, BorderLayout.NORTH);
        workspace.add(screens, BorderLayout.CENTER);
        return workspace;
    }

    private JPanel createDashboard() {
        JPanel page = new JPanel(new BorderLayout(18, 18));
        page.setBackground(UIConstants.BACKGROUND_COLOR);
        page.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));
        JPanel greeting = new JPanel(new BorderLayout(6, 6));
        greeting.setOpaque(false);
        String name = signedInUser == null ? "there" : signedInUser.getFullName();
        JLabel welcome = Theme.title("Welcome, " + name);
        greeting.add(welcome, BorderLayout.NORTH);
        JLabel subtitle = new JLabel("Your food and nutrition workspace");
        subtitle.setForeground(Theme.MUTED);
        greeting.add(subtitle, BorderLayout.SOUTH);
        page.add(greeting, BorderLayout.NORTH);

        JPanel sections = new JPanel(new java.awt.GridLayout(2, 2, 16, 16));
        sections.setOpaque(false);
        sections.add(dashboardCard("Today's Calories", "Open your saved nutrition summary.", "View Nutrition", "nutrition"));
        sections.add(dashboardCard("Food Database", "Search the shared food catalog.", "Explore Foods", "food"));
        sections.add(dashboardCard("Meal Planner", "Build and save a meal.", "Plan Meals", "meals"));
        sections.add(dashboardCard("Health Profile", "Review or update your profile.", "View Health", "profile"));
        page.add(sections, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(8, 8));
        lower.setOpaque(false);
        JLabel recentTitle = Theme.sectionTitle("Recent activity");
        lower.add(recentTitle, BorderLayout.NORTH);
        JPanel activity = Theme.card();
        activity.setLayout(new BorderLayout());
        JLabel activityText = new JLabel("Your saved meal history is available in Reports.");
        activityText.setForeground(Theme.MUTED);
        activity.add(activityText, BorderLayout.CENTER);
        JButton openReports = Theme.button("View Reports");
        openReports.addActionListener(event -> showScreen("reports"));
        activity.add(openReports, BorderLayout.EAST);
        lower.add(activity, BorderLayout.CENTER);
        page.add(lower, BorderLayout.SOUTH);
        return page;
    }

    private JPanel dashboardCard(String title, String detail, String action, String destination) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(8, 10));
        card.add(Theme.sectionTitle(title), BorderLayout.NORTH);
        JLabel description = new JLabel("<html><div style='width:280px'>" + detail + "</div></html>");
        description.setForeground(Theme.MUTED);
        card.add(description, BorderLayout.CENTER);
        JButton open = Theme.button(action);
        open.addActionListener(event -> showScreen(destination));
        card.add(open, BorderLayout.SOUTH);
        return card;
    }

    private JPanel placeholder(String title, String message) {
        JPanel page = new JPanel(new BorderLayout(12, 12));
        page.setBackground(UIConstants.BACKGROUND_COLOR);
        page.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));
        page.add(Theme.title(title), BorderLayout.NORTH);
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout());
        JLabel text = new JLabel("<html><div style='text-align:center;width:480px'>" + message + "</div></html>", SwingConstants.CENTER);
        text.setForeground(Theme.MUTED);
        card.add(text, BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private void addScreen(String key, JComponent panel, String navigationLabel) {
        JComponent previous = modules.put(key, panel);
        if (previous != null) screens.remove(previous);
        screens.add(panel, key);
        if (navigationLabel != null && !navigationButtons.containsKey(key)) {
            JButton button = createNavigationButton(navigationLabel);
            button.addActionListener(event -> showScreen(key));
            navigationButtons.put(key, button);
            navigation.add(button);
            navigation.add(Box.createVerticalStrut(5));
        }
        screens.revalidate();
        screens.repaint();
    }

    private JButton createNavigationButton(String label) {
        JButton button = Theme.navButton(label);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        Theme.styleTree(button);
        return button;
    }

    /** Integration hook for a teammate's panel; replacing a key swaps its screen. */
    public void registerModule(String key, String navigationLabel, JComponent panel) {
        if (key == null || key.isBlank() || panel == null)
            throw new IllegalArgumentException("A module key and panel are required.");
        if (HOME.equals(key) || "profile".equals(key) || "admin".equals(key))
            throw new IllegalArgumentException("This key is reserved by the main application.");
        addScreen(key, panel, navigationLabel);
        Theme.styleTree(panel);
    }

    public void showScreen(String key) {
        if (!modules.containsKey(key)) {
            showNotification("That module is not available in this account.");
            return;
        }
        if ("profile".equals(key) && profilePanel != null) profilePanel.refreshProfile();
        if ("barcode".equals(key) && barcodePanel != null) barcodePanel.refreshSavedProducts();
        if ("meals".equals(key) && mealPanel != null) mealPanel.refreshCatalog();
        screenLayout.show(screens, key);
        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            boolean selected = entry.getKey().equals(key);
            entry.getValue().putClientProperty("nutritrack.selected", selected);
            Theme.styleTree(entry.getValue());
        }
        Theme.styleTree(modules.get(key));
        showNotification("Opened " + navigationLabel(key) + ".");
    }

    private String navigationLabel(String key) {
        JButton button = navigationButtons.get(key);
        return button == null ? "module" : button.getText();
    }

    private void showNotification(String message) { notification.setText("Notifications: " + message); }

    private void refreshIdentity() {
        if (identityLabel != null && signedInUser != null)
            identityLabel.setText(signedInUser.getFullName() + "  |  " + signedInUser.getRole());
    }

    private void logout() {
        UserSession.end();
        new LoginFrame().setVisible(true);
        dispose();
    }
}
