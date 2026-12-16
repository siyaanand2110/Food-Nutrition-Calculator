package nutritrack.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import nutritrack.database.FoodDAO;
import nutritrack.database.MealDAO;
import nutritrack.model.FoodItem;
import nutritrack.model.Meal;
import nutritrack.service.MealService;
import nutritrack.utils.UIConstants;
import nutritrack.usermanagement.ui.Theme;

/**
 * Swing GUI Panel for Member 2 – Meal Management & Meal Builder.
 * Allows users to select food items, enter serving quantities,
 * scale nutrients dynamically, and assemble complete meals.
 *
 * Owned and maintained by: Member 2
 */
public class MealCreationPanel extends JPanel {

    private JTextField mealNameField;
    private JComboBox<String> foodDropdown;
    private JTextField quantityField;
    private DefaultTableModel tableModel;
    private JLabel totalCaloriesLabel;
    private JLabel totalMacrosLabel;
    private JTextField mealDateField;
    private JLabel statusLabel;

    // In-memory food catalog for immediate demo & standalone run
    private final List<CatalogFood> foodCatalog = new ArrayList<>();
    private final List<ActiveMealItem> currentMealItems = new ArrayList<>();
    private final FoodDAO foodDAO = new FoodDAO();
    private final MealDAO mealDAO = new MealDAO();
    private final MealService mealService = new MealService();

    public MealCreationPanel() {
        Theme.install();
        initCatalog();
        initUI();
        Theme.styleTree(this);
    }

    private void initCatalog() {
        for (FoodItem food : foodDAO.findAll()) {
            foodCatalog.add(new CatalogFood(food));
        }
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UIConstants.BACKGROUND_COLOR);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // 1. Top Header Banner
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 8));
        header.setBackground(UIConstants.PRIMARY_COLOR);
        JLabel title = new JLabel("Meal Builder & Portion Scaling");
        title.setFont(UIConstants.FONT_TITLE);
        title.setForeground(Color.WHITE);
        header.add(title);

        // 2. Control Bar (Meal Name, Food Dropdown, Quantity Input)
        JPanel controlPanel = Theme.card();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBorder(new EmptyBorder(10, 15, 10, 15));

        // Row 1: Meal Name
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        row1.setOpaque(false);
        styleLabels(row1);
        row1.add(new JLabel("Meal Name:"));
        mealNameField = new JTextField("Breakfast", 12);
        row1.add(mealNameField);
        row1.add(new JLabel("Date (YYYY-MM-DD):"));
        mealDateField = new JTextField(LocalDate.now().toString(), 10);
        row1.add(mealDateField);

        // Row 2: Food Select & Serving Quantity
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        row2.setOpaque(false);
        styleLabels(row2);
        row2.add(new JLabel("Select Food:"));

        foodDropdown = new JComboBox<>();
        for (CatalogFood f : foodCatalog) {
            foodDropdown.addItem(f.name + " (" + f.defaultServing + f.unit + " = " + f.calories + " kcal)");
        }
        row2.add(foodDropdown);

        row2.add(new JLabel("Quantity (g/unit):"));
        quantityField = new JTextField("100", 6);
        row2.add(quantityField);

        JButton addBtn = new JButton("+ Add to Meal");
        addBtn.setFont(UIConstants.FONT_BOLD);
        addBtn.setForeground(UIConstants.PRIMARY_DARK);
        addBtn.addActionListener(e -> addItemToMeal());
        row2.add(addBtn);

        JButton clearBtn = new JButton("Clear Meal");
        clearBtn.setFont(UIConstants.FONT_BOLD);
        clearBtn.setForeground(UIConstants.PRIMARY_DARK);
        clearBtn.addActionListener(e -> clearMeal());
        row2.add(clearBtn);

        JButton saveBtn = new JButton("Save Meal to MySQL");
        saveBtn.setFont(UIConstants.FONT_BOLD);
        saveBtn.addActionListener(e -> saveMeal());
        row2.add(saveBtn);

        controlPanel.add(row1);
        controlPanel.add(row2);
        JPanel topPanel = new JPanel(new BorderLayout(0, 8));
        topPanel.setOpaque(false);
        topPanel.add(header, BorderLayout.NORTH);
        topPanel.add(controlPanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // 3. Center Table (Active Meal Items)
        String[] columns = {"Food Name", "Portion Qty", "Scaled Calories (kcal)", "Protein (g)", "Carbs (g)", "Fats (g)"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(tableModel);
        table.setRowHeight(32);
        table.setFont(UIConstants.FONT_BODY);
        table.getTableHeader().setFont(UIConstants.FONT_BOLD);
        table.getTableHeader().setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel itemPanel = Theme.card();
        itemPanel.setLayout(new BorderLayout(0, 8));
        itemPanel.setBorder(new EmptyBorder(10, 12, 10, 12));
        itemPanel.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton removeItemButton = new JButton("Remove Selected Item");
        removeItemButton.addActionListener(event -> {
            int selected = table.getSelectedRow();
            if (selected < 0) {
                JOptionPane.showMessageDialog(this, "Select a food row to remove.", "No Item Selected", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            currentMealItems.remove(selected);
            refreshTable();
        });
        JPanel itemActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        itemActions.setOpaque(false);
        itemActions.add(removeItemButton);
        itemPanel.add(itemActions, BorderLayout.SOUTH);
        add(itemPanel, BorderLayout.CENTER);

        // 4. Bottom Total Bar
        JPanel footer = Theme.card();
        footer.setLayout(new BorderLayout(10, 5));
        footer.setBorder(new EmptyBorder(10, 15, 10, 15));

        totalCaloriesLabel = new JLabel("Total Calories: 0.0 kcal");
        totalCaloriesLabel.setFont(UIConstants.FONT_SUBTITLE);
        totalCaloriesLabel.setForeground(UIConstants.PRIMARY_DARK);

        totalMacrosLabel = new JLabel("Protein: 0.0g  |  Carbs: 0.0g  |  Fats: 0.0g");
        totalMacrosLabel.setFont(UIConstants.FONT_BODY);
        totalMacrosLabel.setForeground(UIConstants.TEXT_PRIMARY);

        footer.add(totalCaloriesLabel, BorderLayout.WEST);
        footer.add(totalMacrosLabel, BorderLayout.EAST);
        statusLabel = new JLabel(foodCatalog.isEmpty()
                ? "No catalog foods loaded. Check MySQL and refresh the Food Catalog."
                : "Ready. Meal data will be saved to MySQL.");
        footer.add(statusLabel, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);
    }

    private void styleLabels(JPanel panel) {
        for (Component component : panel.getComponents()) {
            if (component instanceof JLabel) component.setFont(UIConstants.FONT_BODY);
        }
    }

    public void refreshCatalog() {
        foodCatalog.clear();
        for (FoodItem food : foodDAO.findAll()) foodCatalog.add(new CatalogFood(food));
        foodDropdown.removeAllItems();
        for (CatalogFood food : foodCatalog) {
            foodDropdown.addItem(food.name + " (" + food.defaultServing + " " + food.unit + " = " + food.calories + " kcal)");
        }
        statusLabel.setText(foodCatalog.isEmpty() ? "No foods available. Check the database." : "Food catalog refreshed.");
    }

    private void saveMeal() {
        if (mealNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a meal name before saving.", "Meal Name Required", JOptionPane.WARNING_MESSAGE);
            mealNameField.requestFocusInWindow();
            return;
        }
        if (currentMealItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one food item before saving.", "Empty Meal", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Meal meal = mealService.createNewMeal(mealNameField.getText());
            meal.setMealDate(LocalDate.parse(mealDateField.getText().trim()));
            for (ActiveMealItem active : currentMealItems) {
                mealService.addFoodToMeal(meal, active.food.source, active.quantity);
            }
            if (!mealDAO.saveCompleteMeal(meal)) {
                throw new IllegalStateException("Meal could not be saved. Check MySQL and the database schema.");
            }
            clearMeal();
            statusLabel.setText("Meal saved successfully (ID " + meal.getMealId() + ").");
            firePropertyChange("mealSaved", false, true);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Save Meal Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addItemToMeal() {
        try {
            int selectedIndex = foodDropdown.getSelectedIndex();
            if (selectedIndex < 0) return;

            CatalogFood food = foodCatalog.get(selectedIndex);
            double qty = Double.parseDouble(quantityField.getText().trim());
            if (!Double.isFinite(qty) || qty <= 0 || qty > 999999) {
                JOptionPane.showMessageDialog(this, "Enter a quantity greater than 0 and no more than 999,999.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // Keep repeated foods as separate draft lines, matching the web builder.
            currentMealItems.add(new ActiveMealItem(food, qty));

            refreshTable();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric quantity.", "Input Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearMeal() {
        currentMealItems.clear();
        refreshTable();
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        double totalCal = 0.0, totalP = 0.0, totalC = 0.0, totalF = 0.0;

        for (ActiveMealItem item : currentMealItems) {
            double ratio = item.quantity / item.food.defaultServing;
            double cal = item.food.calories * ratio;
            double p   = item.food.protein * ratio;
            double c   = item.food.carbs * ratio;
            double f   = item.food.fats * ratio;

            totalCal += cal;
            totalP   += p;
            totalC   += c;
            totalF   += f;

            tableModel.addRow(new Object[]{
                item.food.name,
                item.quantity + " " + item.food.unit,
                String.format("%.1f", cal),
                String.format("%.1f", p),
                String.format("%.1f", c),
                String.format("%.1f", f)
            });
        }

        totalCaloriesLabel.setText(String.format("Total Calories: %.1f kcal", totalCal));
        totalMacrosLabel.setText(String.format("Protein: %.1fg  |  Carbs: %.1fg  |  Fats: %.1fg", totalP, totalC, totalF));
    }

    // --- Data Holder Classes ---
    static class CatalogFood {
        int id;
        String name, unit;
        double defaultServing, calories, protein, carbs, fats;
        FoodItem source;

        CatalogFood(FoodItem food) {
            this(food.getFoodId(), food.getFoodName(), food.getServingUnit(), food.getDefaultServingSize(),
                    food.getCalories(), food.getProtein(), food.getCarbohydrates(), food.getFats());
            this.source = food;
        }

        CatalogFood(int id, String name, String unit, double defaultServing, double calories, double protein, double carbs, double fats) {
            this.id = id;
            this.name = name;
            this.unit = unit;
            this.defaultServing = defaultServing;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fats = fats;
        }
    }

    static class ActiveMealItem {
        CatalogFood food;
        double quantity;

        ActiveMealItem(CatalogFood food, double quantity) {
            this.food = food;
            this.quantity = quantity;
        }
    }

    // Standalone Runner for Member 2
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            JFrame frame = new JFrame("NutriTrack – Meal Creation Panel (Member 2)");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(850, 550);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(new MealCreationPanel());
            frame.setVisible(true);
        });
    }
}
