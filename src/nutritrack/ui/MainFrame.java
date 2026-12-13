package nutritrack.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.utils.UIConstants;

/** Main application frame that keeps the four member modules available together. */
public class MainFrame extends JFrame {
    public MainFrame() { this(null); }

    /** Supply Member 1's current-user adapter when authentication is available. */
    public MainFrame(CurrentUserProvider currentUser) {
        super("NutriTrack - Food & Nutrition Calculator");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(900, 650));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UIConstants.BACKGROUND_COLOR);
        setLayout(new BorderLayout());

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UIConstants.FONT_BODY);
        tabs.setBackground(UIConstants.BACKGROUND_COLOR);

        FoodManagementPanel foodPanel = new FoodManagementPanel();
        MealCreationPanel mealPanel = new MealCreationPanel();
        NutritionDashboardPanel nutritionPanel = new NutritionDashboardPanel(currentUser);
        MealHistoryPanel historyPanel = new MealHistoryPanel();
        mealPanel.addPropertyChangeListener("mealSaved", event -> {
            nutritionPanel.refreshDashboard();
            historyPanel.refreshHistory();
        });

        tabs.addTab("Food Catalog", foodPanel);
        tabs.addTab("Meal Builder", mealPanel);
        tabs.addTab("Nutrition Dashboard", nutritionPanel);
        tabs.addTab("Meal History", historyPanel);
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == mealPanel) mealPanel.refreshCatalog();
        });
        add(tabs, BorderLayout.CENTER);
    }
}
