package nutritrack.ui;

import nutritrack.model.FoodItem;
import nutritrack.service.FoodService;
import nutritrack.utils.UIConstants;
import nutritrack.usermanagement.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

/** Manual barcode lookup and saved-product management; no camera is used. */
public class BarcodePanel extends JPanel {
    private final FoodService foodService;
    private final JTextField barcodeField = new JTextField(22);
    private final JLabel status = new JLabel("Enter a barcode number to search the local food database.");
    private final JTextArea productDetails = new JTextArea(5, 50);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Food", "Brand", "Barcode", "Serving", "Food ID"}, 0);
    private final JTable savedProducts = new JTable(tableModel);
    private FoodItem currentFood;
    private boolean idColumnHidden;

    public BarcodePanel() {
        this(new FoodService());
    }

    public BarcodePanel(FoodService foodService) {
        Theme.install();
        this.foodService = foodService == null ? new FoodService() : foodService;
        initializeUI();
        refreshSavedProducts();
        Theme.styleTree(this);
    }

    private void initializeUI() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UIConstants.BACKGROUND_COLOR);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel lookupPanel = new JPanel(new BorderLayout(8, 8));
        lookupPanel.setBackground(UIConstants.PANEL_BACKGROUND);
        lookupPanel.setBorder(BorderFactory.createTitledBorder("Manual barcode lookup"));
        JPanel controls = new JPanel(new BorderLayout(8, 0));
        controls.setOpaque(false);
        controls.add(barcodeField, BorderLayout.CENTER);
        JButton lookupButton = new JButton("Look up");
        lookupButton.addActionListener(event -> lookupBarcode());
        controls.add(lookupButton, BorderLayout.EAST);
        lookupPanel.add(controls, BorderLayout.NORTH);

        productDetails.setEditable(false);
        productDetails.setLineWrap(true);
        productDetails.setWrapStyleWord(true);
        productDetails.setBackground(UIConstants.PANEL_BACKGROUND);
        lookupPanel.add(productDetails, BorderLayout.CENTER);
        lookupPanel.add(status, BorderLayout.SOUTH);
        add(lookupPanel, BorderLayout.NORTH);

        savedProducts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel savedPanel = new JPanel(new BorderLayout(8, 8));
        savedPanel.setBackground(UIConstants.PANEL_BACKGROUND);
        savedPanel.setBorder(BorderFactory.createTitledBorder("Previously saved products"));
        savedPanel.add(new JScrollPane(savedProducts), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        JButton saveButton = new JButton("Save lookup");
        saveButton.addActionListener(event -> saveCurrentProduct());
        JButton addButton = new JButton("Add missing product");
        addButton.addActionListener(event -> addMissingProduct());
        JButton removeButton = new JButton("Remove selected");
        removeButton.addActionListener(event -> removeSelectedProduct());
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshSavedProducts());
        actions.add(saveButton);
        actions.add(addButton);
        actions.add(removeButton);
        actions.add(refreshButton);
        savedPanel.add(actions, BorderLayout.SOUTH);
        add(savedPanel, BorderLayout.CENTER);
    }

    private void lookupBarcode() {
        try {
            currentFood = foodService.searchFoodByBarcode(barcodeField.getText());
            if (currentFood == null) {
                productDetails.setText("");
                status.setText("No product was found. Add the product with this barcode to the catalog.");
                return;
            }
            productDetails.setText(formatFood(currentFood));
            status.setText("Product found in the local database.");
        } catch (IllegalArgumentException error) {
            currentFood = null;
            productDetails.setText("");
            status.setText(error.getMessage());
        }
    }

    private void saveCurrentProduct() {
        if (currentFood == null) {
            status.setText("Look up an existing product before saving it.");
            return;
        }
        try {
            if (foodService.saveScannedProduct(currentFood.getFoodId())) {
                status.setText("Product saved to your scanned products.");
                refreshSavedProducts();
            } else {
                status.setText("The product could not be saved.");
            }
        } catch (IllegalArgumentException error) {
            status.setText(error.getMessage());
        }
    }

    private void addMissingProduct() {
        if (barcodeField.getText().trim().isEmpty()) {
            status.setText("Enter a barcode before adding a product.");
            return;
        }
        JPanel fields = new JPanel(new GridLayout(0, 2, 6, 6));
        JTextField name = addField(fields, "Food name*");
        JTextField brand = addField(fields, "Brand");
        JTextField category = addField(fields, "Category", "Other");
        JTextField servingUnit = addField(fields, "Serving unit", "grams");
        JTextField servingSize = addField(fields, "Serving size*", "100");
        JTextField calories = addField(fields, "Calories*", "0");
        JTextField protein = addField(fields, "Protein*", "0");
        JTextField carbs = addField(fields, "Carbohydrates*", "0");
        JTextField fats = addField(fields, "Fat*", "0");
        Theme.styleTree(fields);
        int choice = JOptionPane.showConfirmDialog(this, fields, "Add product with barcode",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        try {
            FoodItem food = new FoodItem(name.getText(), servingUnit.getText(),
                    Double.parseDouble(servingSize.getText()),
                    Double.parseDouble(calories.getText()),
                    Double.parseDouble(protein.getText()),
                    Double.parseDouble(carbs.getText()),
                    Double.parseDouble(fats.getText()),
                    brand.getText(), category.getText(), barcodeField.getText());
            if (!foodService.addFood(food)) {
                status.setText("Product could not be added. Check database availability and duplicate values.");
                return;
            }
            currentFood = food;
            productDetails.setText(formatFood(food));
            if (foodService.saveScannedProduct(food.getFoodId())) {
                status.setText("Product added and saved to scanned products.");
            } else {
                status.setText("Product added, but could not be saved to scanned products.");
            }
            refreshSavedProducts();
        } catch (NumberFormatException error) {
            status.setText("Enter valid numeric serving and nutrition values.");
        } catch (IllegalArgumentException error) {
            status.setText(error.getMessage());
        }
    }

    private JTextField addField(JPanel fields, String label) {
        return addField(fields, label, "");
    }

    private JTextField addField(JPanel fields, String label, String defaultValue) {
        fields.add(new JLabel(label));
        JTextField field = new JTextField(defaultValue, 18);
        fields.add(field);
        return field;
    }

    private void removeSelectedProduct() {
        int row = savedProducts.getSelectedRow();
        if (row < 0) {
            status.setText("Select a saved product to remove.");
            return;
        }
        int foodId = (Integer) tableModel.getValueAt(row, 4);
        if (foodService.removeSavedScannedProduct(foodId)) {
            status.setText("Saved product removed.");
            refreshSavedProducts();
        } else {
            status.setText("The saved product was not found or could not be removed.");
        }
    }

    public void refreshSavedProducts() {
        tableModel.setRowCount(0);
        List<FoodItem> foods = foodService.getSavedScannedProducts();
        for (FoodItem food : foods) {
            tableModel.addRow(new Object[]{food.getFoodName(), food.getBrandName(),
                    food.getBarcodeNumber(), food.getDefaultServingSize() + " " + food.getServingUnit(),
                    food.getFoodId()});
        }
        if (!idColumnHidden) {
            savedProducts.removeColumn(savedProducts.getColumnModel().getColumn(4));
            idColumnHidden = true;
        }
    }

    private String formatFood(FoodItem food) {
        return food.getFoodName() + (food.getBrandName().isEmpty() ? "" : " - " + food.getBrandName())
                + "\nCategory: " + food.getCategoryName()
                + "\nBarcode: " + food.getBarcodeNumber()
                + "\nServing: " + food.getDefaultServingSize() + " " + food.getServingUnit()
                + "\nCalories: " + food.getCalories() + " kcal | Protein: " + food.getProtein()
                + " g | Carbohydrates: " + food.getCarbohydrates() + " g | Fat: " + food.getFats() + " g";
    }
}
