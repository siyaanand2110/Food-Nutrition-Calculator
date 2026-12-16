package nutritrack.ui;

import nutritrack.model.FoodItem;
import nutritrack.model.FoodSearchResult;
import nutritrack.model.ProductSearchResult;
import nutritrack.service.FoodService;
import nutritrack.utils.UIConstants;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.ValidationUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.util.concurrent.ExecutionException;
import java.awt.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Swing Graphical User Interface for Food Management.
 * Provides food item registration, updates, deletion, catalog display,
 * real-time search, and multi-attribute sorting.
 *
 * Owned and maintained by: Member 1 (Food Management)
 */
public class FoodManagementPanel extends JPanel {

    private final FoodService foodService;

    // Form Input Fields
    private JTextField txtFoodId;
    private JTextField txtFoodName;
    private JComboBox<String> cmbBrandName;
    private JTextField txtBarcodeNumber;
    private JButton btnSearchOnline;
    private JTextArea lblOnlineStatus;
    private JComboBox<String> cmbServingUnit;
    private JComboBox<String> cmbFoodCategory;
    private JTextField txtDefaultServingSize;
    private JTextField txtServingQuantity;
    private JTextField txtCalories;
    private JTextField txtProtein;
    private JTextField txtCarbs;
    private JTextField txtFats;
    private JTextField txtFiber;
    private JTextField txtSugar;
    private JTextField txtSaturatedFat;
    private JTextField txtSodium;

    // Action Buttons
    private JButton btnAdd;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnClear;

    // Search and Sort Controls
    private JTextField txtSearch;
    private JComboBox<String> cmbSortCriterion;
    private JComboBox<String> cmbFilterCategory;
    private boolean reloadingCategoryOptions;
    private JCheckBox chkAscending;

    // Catalog Table
    private JTable tblFoods;
    private DefaultTableModel tableModel;
    private JLabel foodCountLabel;
    private JLabel compareResultLabel;
    private final Map<String, Double> nutritionBaseline = new LinkedHashMap<>();
    private double baselineServingSize;
    private boolean updatingNutritionFields;
    private boolean changingServingUnit;
    private String previousServingUnit = "grams";
    private boolean categoryManuallySelected;
    private boolean settingCategory;
    private String selectedNutritionSource = "MANUAL_ENTRY";

    // Table Column Headers
    private static final String[] COLUMN_NAMES = {
        "Compare", "ID", "Food Name", "Brand", "Category", "Serving", "Barcode",
        "Calories (kcal)", "Protein (g)", "Carbs (g)", "Fats (g)",
        "Fiber (g)", "Sugar (g)", "Saturated Fat (g)", "Sodium (mg)", "Actions"
    };

    /**
     * Default constructor initializing services and UI layout.
     */
    public FoodManagementPanel() {
        this(new FoodService());
    }

    /**
     * Constructor allowing dependency injection of FoodService.
     */
    public FoodManagementPanel(FoodService foodService) {
        Theme.install();
        this.foodService = foodService;
        initializeUI();
        configureServingCalculation();
        loadCategoryOptions();
        loadFoodTableData();
        Theme.styleTree(this);
    }

    private void initializeUI() {
        setLayout(new BorderLayout(15, 15));
        setBackground(UIConstants.BACKGROUND_COLOR);
        setBorder(new EmptyBorder(15, 15, 15, 15));

        // 1. Top Header Banner
        add(createHeaderPanel(), BorderLayout.NORTH);

        // 2. Center Content Split: Form Panel (West) + Table & Search (Center)
        JPanel contentPanel = new JPanel(new BorderLayout(15, 15));
        contentPanel.setOpaque(false);
        contentPanel.add(createFormPanel(), BorderLayout.WEST);
        contentPanel.add(createTablePanel(), BorderLayout.CENTER);

        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIConstants.PRIMARY_COLOR);
        header.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel title = new JLabel("Food Database & Nutrition Management");
        title.setFont(UIConstants.FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Add, search, sort and manage foods using MySQL and USDA FoodData Central.");
        subtitle.setFont(UIConstants.FONT_BODY);
        subtitle.setForeground(Color.WHITE);

        JPanel titles = new JPanel(new GridLayout(0, 1, 0, 4));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);
        JLabel library = new JLabel("Food Library");
        library.setForeground(Color.WHITE);
        library.setFont(UIConstants.FONT_BOLD);
        header.add(titles, BorderLayout.CENTER);
        header.add(library, BorderLayout.EAST);
        return header;
    }

    private JPanel createFormPanel() {
        JPanel formContainer = Theme.card();
        formContainer.setLayout(new BorderLayout(10, 10));
        formContainer.setPreferredSize(new Dimension(405, 0));
        formContainer.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel formTitle = new JLabel("Add Food");
        formTitle.setFont(UIConstants.FONT_SUBTITLE);
        formTitle.setForeground(UIConstants.TEXT_PRIMARY);
        formContainer.add(formTitle, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        fieldsPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        // Hidden / Read-only ID field
        txtFoodId = new JTextField();
        txtFoodId.setEditable(false);
        txtFoodId.setBackground(Theme.SECONDARY_BACKGROUND);
        txtFoodId.setVisible(false); // keep invisible or for internal tracking

        txtFoodName = new JTextField(15);
        txtFoodName.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { lookupFoodByName(); }
            @Override public void removeUpdate(DocumentEvent e) { lookupFoodByName(); }
            @Override public void changedUpdate(DocumentEvent e) { lookupFoodByName(); }
        });
        btnSearchOnline = new JButton("Search Products / USDA");
        btnSearchOnline.setFont(UIConstants.FONT_BODY);
        btnSearchOnline.addActionListener(e -> searchOnlineFoods());
        lblOnlineStatus = new JTextArea(2, 20);
        lblOnlineStatus.setFont(UIConstants.FONT_BODY.deriveFont(12f));
        lblOnlineStatus.setForeground(UIConstants.TEXT_MUTED);
        lblOnlineStatus.setEditable(false);
        lblOnlineStatus.setFocusable(false);
        lblOnlineStatus.setLineWrap(true);
        lblOnlineStatus.setWrapStyleWord(true);
        lblOnlineStatus.setOpaque(false);
        JPanel onlinePanel = new JPanel(new BorderLayout(0, 4));
        onlinePanel.setOpaque(false);
        onlinePanel.add(btnSearchOnline, BorderLayout.NORTH);
        onlinePanel.add(lblOnlineStatus, BorderLayout.CENTER);
        cmbServingUnit = new JComboBox<>(new String[]{"grams", "kg", "mg", "oz", "lb", "ml", "l", "cup", "pieces", "tablespoon", "teaspoon", "servings"});
        cmbServingUnit.setEditable(true);
        cmbFoodCategory = new JComboBox<>(new String[]{"Fruits", "Vegetables", "Dairy", "Grains", "Cereals",
                "Pulses and Legumes", "Meat", "Seafood", "Eggs", "Bakery", "Beverages", "Snacks",
                "Sweets and Desserts", "Spices and Condiments", "Other"});
        cmbFoodCategory.setEditable(true);
        cmbFoodCategory.setSelectedItem("Other");
        cmbBrandName = new JComboBox<>(new String[]{"Generic / No Brand", "Amul", "Mother Dairy", "Britannia", "Parle", "Haldiram's", "Pepsi", "Coca-Cola", "Real", "Kellogg's", "Quaker", "Fortune", "Tata", "Patanjali", "Horlicks", "Bournvita", "Ensure", "Other / Custom"});
        cmbBrandName.setEditable(true);
        txtBarcodeNumber = new JTextField(15);
        txtDefaultServingSize = new JTextField("100.0", 15);
        txtServingQuantity = new JTextField("1", 15);
        txtCalories = new JTextField(15);
        txtProtein = new JTextField(15);
        txtCarbs = new JTextField(15);
        txtFats = new JTextField(15);
        txtFiber = new JTextField(15);
        txtSugar = new JTextField(15);
        txtSaturatedFat = new JTextField(15);
        txtSodium = new JTextField(15);

        int row = 0;
        addFormField(fieldsPanel, gbc, row++, "Food Name*:", txtFoodName);
        addFormField(fieldsPanel, gbc, row++, "Search Products:", onlinePanel);
        addFormField(fieldsPanel, gbc, row++, "Brand:", cmbBrandName);
        addFormField(fieldsPanel, gbc, row++, "Category:", cmbFoodCategory);
        addFormField(fieldsPanel, gbc, row++, "Serving Quantity:", txtServingQuantity);
        addFormField(fieldsPanel, gbc, row++, "Product Barcode:", txtBarcodeNumber);
        addFormField(fieldsPanel, gbc, row++, "Serving Unit:", cmbServingUnit);
        addFormField(fieldsPanel, gbc, row++, "Default Serving Size*:", txtDefaultServingSize);
        addFormField(fieldsPanel, gbc, row++, "Calories (kcal)*:", txtCalories);
        addFormField(fieldsPanel, gbc, row++, "Protein (g)*:", txtProtein);
        addFormField(fieldsPanel, gbc, row++, "Carbohydrates (g)*:", txtCarbs);
        addFormField(fieldsPanel, gbc, row++, "Fats (g)*:", txtFats);
        addFormField(fieldsPanel, gbc, row++, "Fiber (g):", txtFiber);
        addFormField(fieldsPanel, gbc, row++, "Sugar (g):", txtSugar);
        addFormField(fieldsPanel, gbc, row++, "Saturated Fat (g):", txtSaturatedFat);
        addFormField(fieldsPanel, gbc, row++, "Sodium (mg):", txtSodium);

        // Buttons Panel
        JPanel buttonsPanel = new JPanel(new GridLayout(0, 1, 8, 8));
        buttonsPanel.setOpaque(false);
        buttonsPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        btnAdd = new JButton("Add Food");
        btnAdd.setFont(UIConstants.FONT_BOLD);
        btnAdd.setForeground(UIConstants.PRIMARY_DARK);
        btnAdd.setFocusPainted(false);
        btnAdd.addActionListener(e -> onAddFood());

        btnUpdate = new JButton("Update Food");
        btnUpdate.setFont(UIConstants.FONT_BOLD);
        btnUpdate.setForeground(UIConstants.PRIMARY_DARK);
        btnUpdate.setFocusPainted(false);
        btnUpdate.setEnabled(false);
        btnUpdate.addActionListener(e -> onUpdateFood());

        btnDelete = new JButton("Delete Food");
        btnDelete.setFont(UIConstants.FONT_BOLD);
        btnDelete.setForeground(UIConstants.PRIMARY_DARK);
        btnDelete.setFocusPainted(false);
        btnDelete.setEnabled(false);
        btnDelete.addActionListener(e -> onDeleteFood());

        btnClear = new JButton("Reset Form");
        btnClear.setFont(UIConstants.FONT_BOLD);
        btnClear.setForeground(UIConstants.PRIMARY_DARK);
        btnClear.setFocusPainted(false);
        btnClear.addActionListener(e -> clearFormFields());

        buttonsPanel.add(btnAdd);
        buttonsPanel.add(btnUpdate);
        buttonsPanel.add(btnDelete);
        buttonsPanel.add(btnClear);

        ScrollableFormPanel formContent = new ScrollableFormPanel();
        formContent.add(fieldsPanel, BorderLayout.NORTH);
        formContent.add(buttonsPanel, BorderLayout.SOUTH);
        JScrollPane formScroll = new JScrollPane(formContent,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        formContainer.add(formScroll, BorderLayout.CENTER);
        return formContainer;
    }

    private void addFormField(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.35;
        JLabel label = new JLabel(labelText);
        label.setFont(UIConstants.FONT_BODY);
        label.setForeground(UIConstants.TEXT_PRIMARY);
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        field.setFont(UIConstants.FONT_BODY);
        panel.add(field, gbc);
    }

    private void configureServingCalculation() {
        cmbFoodCategory.addActionListener(event -> {
            if (!settingCategory) categoryManuallySelected = true;
        });
        DocumentListener listener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { servingInputsChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { servingInputsChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { servingInputsChanged(); }
        };
        txtServingQuantity.getDocument().addDocumentListener(listener);
        txtDefaultServingSize.getDocument().addDocumentListener(listener);
        for (JTextField field : List.of(txtCalories, txtProtein, txtCarbs, txtFats,
                txtFiber, txtSugar, txtSaturatedFat, txtSodium)) {
            field.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { nutritionFieldChanged(); }
                @Override public void removeUpdate(DocumentEvent e) { nutritionFieldChanged(); }
                @Override public void changedUpdate(DocumentEvent e) { nutritionFieldChanged(); }
            });
        }
        cmbServingUnit.addActionListener(event -> {
            if (changingServingUnit) return;
            Object selected = cmbServingUnit.getSelectedItem();
            String requested = selected == null ? previousServingUnit : selected.toString();
            Double converted = convertSameFamily(parsePositiveOrNull(txtDefaultServingSize.getText()), previousServingUnit, requested);
            if (!previousServingUnit.equalsIgnoreCase(requested) && converted == null) {
                changingServingUnit = true;
                cmbServingUnit.setSelectedItem(previousServingUnit);
                changingServingUnit = false;
                lblOnlineStatus.setText("No reliable conversion from " + previousServingUnit + " to " + requested + " is available for this food.");
                return;
            }
            if (converted != null) {
                previousServingUnit = requested;
                double quantity = parsePositiveOrNull(txtServingQuantity.getText());
                baselineServingSize = converted * Math.max(1, quantity);
                updatingNutritionFields = true;
                txtDefaultServingSize.setText(String.valueOf(converted));
                updatingNutritionFields = false;
                lblOnlineStatus.setText("Serving unit converted within the same unit family; nutrition values were preserved.");
            }
        });
    }

    private void servingInputsChanged() {
        if (updatingNutritionFields) return;
        if (nutritionBaseline.isEmpty()) captureNutritionBaseline();
        if (baselineServingSize <= 0) return;
        double size = parsePositiveOrNull(txtDefaultServingSize.getText());
        double quantity = parsePositiveOrNull(txtServingQuantity.getText());
        if (size <= 0 || quantity <= 0) return;
        double ratio = size * quantity / baselineServingSize;
        updatingNutritionFields = true;
        try {
            for (Map.Entry<String, Double> entry : nutritionBaseline.entrySet()) {
                JTextField field = nutrientField(entry.getKey());
                Double value = entry.getValue();
                field.setText(value == null ? "" : String.valueOf(value * ratio));
            }
        } finally { updatingNutritionFields = false; }
    }

    private void nutritionFieldChanged() {
        if (updatingNutritionFields) return;
        selectedNutritionSource = "MANUAL_ENTRY";
        captureNutritionBaseline();
    }

    private void captureNutritionBaseline() {
        if (txtCalories == null) return;
        double serving = parsePositiveOrNull(txtDefaultServingSize.getText());
        double quantity = parsePositiveOrNull(txtServingQuantity.getText());
        if (serving <= 0 || quantity <= 0) return;
        baselineServingSize = serving * quantity;
        nutritionBaseline.clear();
        nutritionBaseline.put("calories", parseNullable(txtCalories.getText()));
        nutritionBaseline.put("protein", parseNullable(txtProtein.getText()));
        nutritionBaseline.put("carbohydrates", parseNullable(txtCarbs.getText()));
        nutritionBaseline.put("fats", parseNullable(txtFats.getText()));
        nutritionBaseline.put("fiber", parseNullable(txtFiber.getText()));
        nutritionBaseline.put("sugar", parseNullable(txtSugar.getText()));
        nutritionBaseline.put("saturatedFat", parseNullable(txtSaturatedFat.getText()));
        nutritionBaseline.put("sodium", parseNullable(txtSodium.getText()));
    }

    private JTextField nutrientField(String key) {
        return switch (key) {
            case "calories" -> txtCalories; case "protein" -> txtProtein; case "carbohydrates" -> txtCarbs;
            case "fats" -> txtFats; case "fiber" -> txtFiber; case "sugar" -> txtSugar;
            case "saturatedFat" -> txtSaturatedFat; default -> txtSodium;
        };
    }

    private static Double parseNullable(String text) {
        try { double value = Double.parseDouble(text.trim()); return Double.isFinite(value) && value >= 0 ? value : null; }
        catch (RuntimeException ignored) { return null; }
    }
    private static double parsePositiveOrNull(String text) {
        try { double value = Double.parseDouble(text.trim()); return Double.isFinite(value) && value > 0 ? value : 0; }
        catch (RuntimeException ignored) { return 0; }
    }

    private static Double convertSameFamily(double value, String from, String to) {
        if (value <= 0) return null;
        Map<String, Double> mass = Map.of("grams", 1d, "g", 1d, "kg", 1000d, "mg", .001d, "oz", 28.349523125d, "lb", 453.59237d);
        Map<String, Double> volume = Map.of("ml", 1d, "l", 1000d, "cup", 236.5882365d, "tablespoon", 14.7867648d, "teaspoon", 4.92892159d);
        String a = from.trim().toLowerCase(java.util.Locale.ROOT), b = to.trim().toLowerCase(java.util.Locale.ROOT);
        if (mass.containsKey(a) && mass.containsKey(b)) return value * mass.get(a) / mass.get(b);
        if (volume.containsKey(a) && volume.containsKey(b)) return value * volume.get(a) / volume.get(b);
        return a.equals(b) ? value : null;
    }

    private JPanel createTablePanel() {
        JPanel tableContainer = Theme.card();
        tableContainer.setLayout(new BorderLayout(10, 10));
        tableContainer.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Search & Filter Toolbar
        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setOpaque(false);
        GridBagConstraints controls = new GridBagConstraints();
        controls.insets = new Insets(3, 5, 3, 5);
        controls.fill = GridBagConstraints.HORIZONTAL;
        controls.gridy = 0;
        controls.gridx = 0;
        controls.weightx = 0;

        JLabel lblSearch = new JLabel("Search:");
        lblSearch.setFont(UIConstants.FONT_BOLD);
        txtSearch = new JTextField(12);
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onFilterOrSort(); }
            @Override public void removeUpdate(DocumentEvent e) { onFilterOrSort(); }
            @Override public void changedUpdate(DocumentEvent e) { onFilterOrSort(); }
        });

        JLabel lblSort = new JLabel("Sort By:");
        lblSort.setFont(UIConstants.FONT_BOLD);
        cmbSortCriterion = new JComboBox<>(new String[]{"Name", "Calories", "Protein", "Carbs", "Fats"});
        cmbSortCriterion.addActionListener(e -> onFilterOrSort());

        cmbFilterCategory = new JComboBox<>(new String[]{"All categories", "Fruits", "Vegetables", "Dairy", "Grains", "Cereals",
                "Pulses and Legumes", "Meat", "Seafood", "Eggs", "Bakery", "Beverages", "Snacks",
                "Sweets and Desserts", "Spices and Condiments", "Other"});
        cmbFilterCategory.addActionListener(e -> onFilterOrSort());

        chkAscending = new JCheckBox("Ascending", true);
        chkAscending.setOpaque(false);
        chkAscending.setFont(UIConstants.FONT_BODY);
        chkAscending.addActionListener(e -> onFilterOrSort());

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setFont(UIConstants.FONT_BODY);
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            loadFoodTableData();
        });
        JButton compareSelected = new JButton("Compare selected foods");
        compareSelected.addActionListener(event -> compareSelectedFoods());
        compareResultLabel = new JLabel(" ");
        compareResultLabel.setForeground(UIConstants.TEXT_MUTED);

        toolbar.add(lblSearch, controls);
        controls.gridx = 1;
        controls.weightx = 1;
        toolbar.add(txtSearch, controls);
        controls.gridx = 2;
        controls.weightx = 0;
        toolbar.add(new JLabel("Category:"), controls);
        controls.gridx = 3;
        controls.weightx = 1;
        toolbar.add(cmbFilterCategory, controls);
        controls.gridy = 1;
        controls.gridx = 0;
        controls.weightx = 0;
        toolbar.add(lblSort, controls);
        controls.gridx = 1;
        controls.weightx = 1;
        toolbar.add(cmbSortCriterion, controls);
        controls.gridx = 2;
        controls.weightx = 0;
        toolbar.add(chkAscending, controls);
        controls.gridx = 3;
        JPanel toolbarActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        toolbarActions.setOpaque(false);
        toolbarActions.add(compareSelected);
        toolbarActions.add(btnRefresh);
        toolbar.add(toolbarActions, controls);

        JLabel databaseTitle = new JLabel("Food Database");
        databaseTitle.setFont(UIConstants.FONT_SUBTITLE);
        databaseTitle.setForeground(UIConstants.PRIMARY_DARK);
        foodCountLabel = new JLabel("(0 items)");
        JPanel titleLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titleLine.setOpaque(false);
        titleLine.add(databaseTitle);
        titleLine.add(new JLabel(" "));
        titleLine.add(foodCountLabel);
        JPanel tableTop = new JPanel(new BorderLayout(0, 4));
        tableTop.setOpaque(false);
        tableTop.add(titleLine, BorderLayout.NORTH);
        tableTop.add(toolbar, BorderLayout.CENTER);
        tableTop.add(compareResultLabel, BorderLayout.SOUTH);
        tableContainer.add(tableTop, BorderLayout.NORTH);

        // Catalog Table
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
            @Override public boolean isCellEditable(int row, int col) { return col == 0 || col == COLUMN_NAMES.length - 1; }
            @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : Object.class; }
        };

        tblFoods = new JTable(tableModel);
        tblFoods.setFont(UIConstants.FONT_BODY);
        tblFoods.setRowHeight(32);
        tblFoods.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblFoods.getTableHeader().setFont(UIConstants.FONT_BOLD);
        tblFoods.getTableHeader().setBackground(UIConstants.BACKGROUND_COLOR);
        tblFoods.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] preferredColumnWidths = {58, 40, 180, 95, 85, 110, 110, 90, 75, 75, 65, 65, 65, 90, 75, 150};
        for (int i = 0; i < preferredColumnWidths.length; i++) {
            tblFoods.getColumnModel().getColumn(i).setPreferredWidth(preferredColumnWidths[i]);
        }

        // Center align numerical columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 7; i <= 14; i++) {
            tblFoods.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
        FoodActionsCell foodActions = new FoodActionsCell();
        int actionColumn = tblFoods.getColumnCount() - 1;
        tblFoods.getColumnModel().getColumn(actionColumn).setCellRenderer(foodActions);
        tblFoods.getColumnModel().getColumn(actionColumn).setCellEditor(foodActions);

        // Selection Listener: clicking row populates form
        tblFoods.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblFoods.getSelectedRow() != -1) {
                populateFormFromSelectedRow();
            }
        });

        JScrollPane scrollPane = new JScrollPane(tblFoods);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableContainer.add(scrollPane, BorderLayout.CENTER);

        return tableContainer;
    }

    private final class FoodActionsCell extends AbstractCellEditor
            implements javax.swing.table.TableCellRenderer, javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 2));
        private final JButton edit = Theme.whiteButton("Edit");
        private final JButton delete = Theme.button("Delete");
        private int row = -1;

        FoodActionsCell() {
            panel.setOpaque(true);
            edit.setFont(new Font("Segoe UI", Font.BOLD, 12));
            delete.setFont(new Font("Segoe UI", Font.BOLD, 12));
            edit.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.PURPLE),
                    new EmptyBorder(3, 7, 3, 7)));
            delete.setBorder(new EmptyBorder(4, 8, 4, 8));
            panel.add(edit);
            panel.add(delete);
            edit.addActionListener(event -> {
                selectRow();
                fireEditingStopped();
                populateFormFromSelectedRow();
            });
            delete.addActionListener(event -> {
                selectRow();
                fireEditingStopped();
                populateFormFromSelectedRow();
                onDeleteFood();
            });
        }

        private void selectRow() {
            if (row >= 0 && row < tblFoods.getRowCount()) tblFoods.setRowSelectionInterval(row, row);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            panel.setBackground(selected ? table.getSelectionBackground() : Color.WHITE);
            return panel;
        }

        @Override public Component getTableCellEditorComponent(JTable table, Object value, boolean selected,
                int row, int column) {
            this.row = row;
            panel.setBackground(selected ? table.getSelectionBackground() : Color.WHITE);
            return panel;
        }

        @Override public Object getCellEditorValue() { return ""; }
    }

    /** Keeps the form as wide as its viewport while allowing vertical scrolling. */
    private static final class ScrollableFormPanel extends JPanel implements Scrollable {
        ScrollableFormPanel() { super(new BorderLayout(8, 8)); setOpaque(false); }
        @Override public java.awt.Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, orientation == SwingConstants.VERTICAL ? visibleRect.height - 24 : visibleRect.width - 24);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    // --- Action Handler Methods ---

    private void onAddFood() {
        try {
            FoodItem food = extractFoodItemFromForm();
            boolean success = foodService.addFood(food);
            if (success) {
                JOptionPane.showMessageDialog(this, "Food item '" + food.getFoodName() + "' added successfully!",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                clearFormFields();
                loadFoodTableData();
            } else {
                JOptionPane.showMessageDialog(this, "Could not add food item. Verify database connection or check if food name already exists.",
                        "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onUpdateFood() {
        try {
            if (txtFoodId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Select a food item from the table to update.", "Selection Required", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int foodId = Integer.parseInt(txtFoodId.getText().trim());
            FoodItem food = extractFoodItemFromForm();
            food.setFoodId(foodId);

            boolean success = foodService.updateFood(food);
            if (success) {
                JOptionPane.showMessageDialog(this, "Food item updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                clearFormFields();
                loadFoodTableData();
            } else {
                JOptionPane.showMessageDialog(this, "Update failed. Food may have been modified or removed.", "Update Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onDeleteFood() {
        try {
            if (txtFoodId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Select a food item from the table to delete.", "Selection Required", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int foodId = Integer.parseInt(txtFoodId.getText().trim());
            String foodName = txtFoodName.getText().trim();

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete '" + foodName + "'?\nNote: If this food is logged in past meals, deletion may be restricted.",
                    "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

            if (confirm == JOptionPane.YES_OPTION) {
                boolean success = foodService.deleteFood(foodId);
                if (success) {
                    JOptionPane.showMessageDialog(this, "Food deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    clearFormFields();
                    loadFoodTableData();
                } else {
                    JOptionPane.showMessageDialog(this, "Cannot delete food item. It is currently referenced in one or more logged meals.",
                            "Referential Integrity Restriction", JOptionPane.ERROR_MESSAGE);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchOnlineFoods() {
        String query = txtFoodName.getText().trim();
        if (query.isEmpty()) {
            lblOnlineStatus.setText("Enter a food name first.");
            txtFoodName.requestFocusInWindow();
            return;
        }

        btnSearchOnline.setEnabled(false);
        lblOnlineStatus.setText("Searching Open Food Facts and USDA…");
        String requestedCategory = categoryManuallySelected && cmbFoodCategory.getSelectedItem() != null
                ? cmbFoodCategory.getSelectedItem().toString() : "";
        String requestedBrand = selectedBrand();
        new SwingWorker<OnlineMatches, Void>() {
            @Override
            protected OnlineMatches doInBackground() {
                List<ProductSearchResult> products = List.of();
                List<FoodSearchResult> usda = List.of();
                List<String> errors = new ArrayList<>();
                try { products = foodService.searchBrandedProducts(query, requestedCategory, requestedBrand); }
                catch (Exception error) { errors.add("Open Food Facts: " + errorMessage(error)); }
                try {
                    usda = foodService.searchOnline(query);
                    if (!requestedBrand.isBlank()) usda = usda.stream().filter(food -> requestedBrand.equalsIgnoreCase(
                            food.getBrandName() == null || food.getBrandName().isBlank() ? food.getBrandOwner() : food.getBrandName())).toList();
                    if (!requestedCategory.isBlank()) usda = usda.stream()
                            .filter(food -> requestedCategory.equalsIgnoreCase(inferCategory(food.getDescription()))).toList();
                }
                catch (Exception error) { errors.add("USDA: " + errorMessage(error)); }
                return new OnlineMatches(products, usda, errors);
            }

            @Override
            protected void done() {
                btnSearchOnline.setEnabled(true);
                try {
                    OnlineMatches matches = get();
                    List<OnlineChoice> options = new ArrayList<>();
                    matches.products().forEach(item -> options.add(new OnlineChoice(item)));
                    matches.usda().forEach(item -> options.add(new OnlineChoice(item)));
                    if (options.isEmpty()) {
                        lblOnlineStatus.setText(matches.errors().isEmpty()
                                ? "No relevant matches. You can enter nutrition manually."
                                : String.join(" ", matches.errors()));
                        return;
                    }
                    JComboBox<OnlineChoice> choices = new JComboBox<>(options.toArray(new OnlineChoice[0]));
                    Theme.styleTree(choices);
                    choices.setRenderer(new DefaultListCellRenderer() {
                        @Override
                        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                boolean isSelected, boolean cellHasFocus) {
                            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                            if (value instanceof OnlineChoice option) setText(option.displayName());
                            return this;
                        }
                    });
                    Theme.styleTree(choices);
                    JOptionPane prompt = new JOptionPane(choices, JOptionPane.PLAIN_MESSAGE,
                            JOptionPane.OK_CANCEL_OPTION);
                    JDialog dialog = prompt.createDialog(FoodManagementPanel.this, "Choose a USDA food match");
                    Theme.styleTree(dialog);
                    dialog.setVisible(true);
                    Object response = prompt.getValue();
                    int choice = response instanceof Integer value ? value : JOptionPane.CLOSED_OPTION;
                    if (choice == JOptionPane.OK_OPTION && choices.getSelectedItem() instanceof OnlineChoice selected) {
                        if (selected.product() != null) loadOpenFoodFactsProduct(selected.product());
                        else loadOnlineFoodDetails(selected.usda());
                    } else {
                        lblOnlineStatus.setText("Choose a match to load its nutrition.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showOnlineError("USDA search was interrupted. Try again.");
                } catch (ExecutionException e) {
                    showOnlineError(errorMessage(e.getCause()));
                }
            }
        }.execute();
    }

    private void loadOnlineFoodDetails(FoodSearchResult match) {
        btnSearchOnline.setEnabled(false);
        lblOnlineStatus.setText("Loading USDA nutrition…");
        new SwingWorker<FoodSearchResult, Void>() {
            @Override
            protected FoodSearchResult doInBackground() throws Exception {
                return foodService.getOnlineFoodDetails(match.getFdcId());
            }

            @Override
            protected void done() {
                btnSearchOnline.setEnabled(true);
                try {
                    FoodSearchResult details = get();
                    txtFoodName.setText(details.getDescription());
                    selectBrand(details.getBrandName());
                    txtBarcodeNumber.setText(details.getBarcodeNumber() == null ? "" : details.getBarcodeNumber());
                    setServingUnit(details.getServingUnit() == null ? "grams" : details.getServingUnit());
                    txtDefaultServingSize.setText(details.getServingSize() == null ? "" : details.getServingSize().toString());
                    txtCalories.setText(details.getCalories() == null ? "" : details.getCalories().toString());
                    txtProtein.setText(details.getProtein() == null ? "" : details.getProtein().toString());
                    txtCarbs.setText(details.getCarbohydrates() == null ? "" : details.getCarbohydrates().toString());
                    txtFats.setText(details.getFats() == null ? "" : details.getFats().toString());
                    txtFiber.setText(details.getFiber() == null ? "" : details.getFiber().toString());
                    txtSugar.setText(details.getSugar() == null ? "" : details.getSugar().toString());
                    txtSaturatedFat.setText(details.getSaturatedFat() == null ? "" : details.getSaturatedFat().toString());
                    txtSodium.setText(details.getSodium() == null ? "" : details.getSodium().toString());
                    setFoodCategory(inferCategory(details.getDescription()));
                    captureNutritionBaseline();
                    selectedNutritionSource = "USDA";

                    List<String> missing = new java.util.ArrayList<>();
                    if (details.getCalories() == null) missing.add("calories");
                    if (details.getProtein() == null) missing.add("protein");
                    if (details.getCarbohydrates() == null) missing.add("carbohydrates");
                    if (details.getFats() == null) missing.add("fats");
                    String basis = details.getServingSize() + " " + details.getServingUnit();
                    lblOnlineStatus.setText("USDA FoodData Central • per " + basis
                            + (missing.isEmpty() ? " • Review, then Add Food." : " • Missing " + String.join(", ", missing) + "; enter manually."));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showOnlineError("USDA lookup was interrupted. Try again.");
                } catch (ExecutionException e) {
                    showOnlineError(errorMessage(e.getCause()));
                }
            }
        }.execute();
    }

    private void loadOpenFoodFactsProduct(ProductSearchResult product) {
        txtFoodName.setText(product.getName());
        selectBrand(product.getBrand());
        setFoodCategory(product.getCategoryName() == null
                ? inferCategory(product.getName()) : product.getCategoryName());
        txtBarcodeNumber.setText(product.getBarcode() == null ? "" : product.getBarcode());
        setServingUnit("grams");
        txtDefaultServingSize.setText("100");
        txtServingQuantity.setText("1");
        setOptional(txtCalories, product.getCalories());
        setOptional(txtProtein, product.getProtein());
        setOptional(txtCarbs, product.getCarbohydrates());
        setOptional(txtFats, product.getFats());
        setOptional(txtFiber, product.getFiber());
        setOptional(txtSugar, product.getSugar());
        setOptional(txtSaturatedFat, product.getSaturatedFat());
        setOptional(txtSodium, product.getSodium());
        captureNutritionBaseline();
        selectedNutritionSource = "OPEN_FOOD_FACTS";
        List<String> missing = new ArrayList<>();
        if (product.getCalories() == null) missing.add("calories");
        if (product.getProtein() == null) missing.add("protein");
        if (product.getCarbohydrates() == null) missing.add("carbohydrates");
        if (product.getFats() == null) missing.add("fats");
        lblOnlineStatus.setText("Open Food Facts label values per 100 g. "
                + (missing.isEmpty() ? "Review, then Add Food." : "Unavailable: " + String.join(", ", missing) + ". Enter manually."));
    }

    private static void setOptional(JTextField field, Double value) {
        field.setText(value == null ? "" : value.toString());
    }

    private static String inferCategory(String description) {
        String text = description == null ? "" : description.toLowerCase(java.util.Locale.ROOT);
        if (text.matches(".*\\b(apple|banana|orange|fruit|berry|grape|mango)\\b.*")) return "Fruits";
        if (text.matches(".*\\b(vegetable|spinach|carrot|broccoli|tomato|lettuce|potato)\\b.*")) return "Vegetables";
        if (text.matches(".*\\b(milk|cheese|yogurt|yoghurt|dairy|butter)\\b.*")) return "Dairy";
        if (text.matches(".*\\b(chicken|beef|pork|turkey|meat)\\b.*")) return "Meat";
        if (text.matches(".*\\b(fish|salmon|tuna|shrimp|seafood)\\b.*")) return "Seafood";
        if (text.matches(".*\\b(bread|oat|rice|wheat|pasta|cereal|grain)\\b.*")) return "Grains";
        if (text.matches(".*\\b(egg|eggs)\\b.*")) return "Eggs";
        if (text.matches(".*\\b(juice|water|soda|beverage|drink)\\b.*")) return "Beverages";
        if (text.matches(".*\\b(cookie|chip|snack|cracker)\\b.*")) return "Snacks";
        return "Other";
    }

    private record OnlineMatches(List<ProductSearchResult> products, List<FoodSearchResult> usda, List<String> errors) { }
    private record OnlineChoice(ProductSearchResult product, FoodSearchResult usda) {
        OnlineChoice(ProductSearchResult product) { this(product, null); }
        OnlineChoice(FoodSearchResult usda) { this(null, usda); }
        String displayName() {
            return product != null ? "Open Food Facts · " + product.getDisplayName()
                    + (product.getBrand() == null || product.getBrand().isBlank() ? "" : " · " + product.getBrand())
                    : "USDA · " + usda.getDisplayName();
        }
    }

    private String errorMessage(Throwable error) {
        return error == null || error.getMessage() == null ? "USDA search failed." : error.getMessage();
    }

    private void showOnlineError(String message) {
        lblOnlineStatus.setText(message + " Manual entry is still available.");
    }

    private FoodItem extractFoodItemFromForm() {
        String name = txtFoodName.getText().trim();
        String unit = cmbServingUnit.getSelectedItem() != null ? cmbServingUnit.getSelectedItem().toString() : "grams";
        double servingSize = ValidationUtils.parsePositiveDouble(txtDefaultServingSize.getText(), "Default Serving Size");
        double servingQuantity = ValidationUtils.parsePositiveDouble(txtServingQuantity.getText(), "Serving Quantity");
        double calories = ValidationUtils.parseNonNegativeDouble(txtCalories.getText(), "Calories");
        double protein = ValidationUtils.parseNonNegativeDouble(txtProtein.getText(), "Protein");
        double carbs = ValidationUtils.parseNonNegativeDouble(txtCarbs.getText(), "Carbohydrates");
        double fats = ValidationUtils.parseNonNegativeDouble(txtFats.getText(), "Fats");

        String brand = selectedBrand();
        String category = cmbFoodCategory.getSelectedItem() == null
                ? "Other" : cmbFoodCategory.getSelectedItem().toString().trim();
        String barcode = txtBarcodeNumber.getText().trim();
        FoodItem food = new FoodItem(name, unit, servingSize * servingQuantity, calories, protein, carbs, fats,
                brand, category, barcode);
        food.setFiber(parseOptionalNutrient(txtFiber.getText(), "Fiber"));
        food.setSugar(parseOptionalNutrient(txtSugar.getText(), "Sugar"));
        food.setSaturatedFat(parseOptionalNutrient(txtSaturatedFat.getText(), "Saturated fat"));
        food.setSodium(parseOptionalNutrient(txtSodium.getText(), "Sodium"));
        food.setNutritionSource(selectedNutritionSource);
        return food;
    }

    private Double parseOptionalNutrient(String input, String label) {
        String value = input == null ? "" : input.trim();
        return value.isEmpty() ? null : ValidationUtils.parseNonNegativeDouble(value, label);
    }

    /** Reuse a saved catalog profile when the typed name exactly matches it. */
    private void lookupFoodByName() {
        if (txtFoodName == null || btnAdd == null) return;
        String typedName = txtFoodName.getText().trim();
        clearNutritionFields();
        if (typedName.isEmpty()) {
            txtFoodId.setText("");
            btnAdd.setEnabled(true);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
            return;
        }

        List<FoodItem> matches = foodService.searchFood(typedName);
        FoodItem exactMatch = matches.stream()
                .filter(food -> food.getFoodName().equalsIgnoreCase(typedName))
                .findFirst().orElse(null);
        if (exactMatch == null) {
            txtFoodId.setText("");
            selectBrand("");
            txtBarcodeNumber.setText("");
            btnAdd.setEnabled(true);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
            return;
        }

        txtFoodId.setText(String.valueOf(exactMatch.getFoodId()));
        setServingUnit(exactMatch.getServingUnit());
        txtDefaultServingSize.setText(String.valueOf(exactMatch.getDefaultServingSize()));
        txtServingQuantity.setText("1");
        selectBrand(exactMatch.getBrandName());
        setFoodCategory(exactMatch.getCategoryName());
        txtBarcodeNumber.setText(exactMatch.getBarcodeNumber() == null ? "" : exactMatch.getBarcodeNumber());
        txtCalories.setText(String.valueOf(exactMatch.getCalories()));
        txtProtein.setText(String.valueOf(exactMatch.getProtein()));
        txtCarbs.setText(String.valueOf(exactMatch.getCarbohydrates()));
        txtFats.setText(String.valueOf(exactMatch.getFats()));
        txtFiber.setText(exactMatch.getFiber() == null ? "" : exactMatch.getFiber().toString());
        txtSugar.setText(exactMatch.getSugar() == null ? "" : exactMatch.getSugar().toString());
        txtSaturatedFat.setText(exactMatch.getSaturatedFat() == null ? "" : exactMatch.getSaturatedFat().toString());
        txtSodium.setText(exactMatch.getSodium() == null ? "" : exactMatch.getSodium().toString());
        captureNutritionBaseline();
        selectedNutritionSource = exactMatch.getNutritionSource();
        btnAdd.setEnabled(false);
        btnUpdate.setEnabled(true);
        btnDelete.setEnabled(true);
    }

    private void clearNutritionFields() {
        setServingUnit("grams");
        txtDefaultServingSize.setText("100.0");
        txtServingQuantity.setText("1");
        txtCalories.setText("");
        txtProtein.setText("");
        txtCarbs.setText("");
        txtFats.setText("");
        txtFiber.setText("");
        txtSugar.setText("");
        txtSaturatedFat.setText("");
        txtSodium.setText("");
    }

    private void populateFormFromSelectedRow() {
        int row = tblFoods.getSelectedRow();
        if (row != -1) {
            txtFoodId.setText(tableModel.getValueAt(row, 1).toString());
            txtFoodName.setText(tableModel.getValueAt(row, 2).toString());
            selectBrand(tableModel.getValueAt(row, 3).toString());
            setFoodCategory(tableModel.getValueAt(row, 4).toString());
            setServingUnit(tableModel.getValueAt(row, 5).toString());
            String serving = tableModel.getValueAt(row, 5).toString();
            int separator = serving.indexOf(' ');
            if (separator > 0) {
                txtDefaultServingSize.setText(serving.substring(0, separator));
                setServingUnit(serving.substring(separator + 1));
            }
            txtServingQuantity.setText("1");
            String shownBarcode = tableModel.getValueAt(row, 6).toString();
            txtBarcodeNumber.setText(shownBarcode.startsWith("Internal ") ? "" : shownBarcode);
            txtCalories.setText(tableModel.getValueAt(row, 7).toString());
            txtProtein.setText(tableModel.getValueAt(row, 8).toString());
            txtCarbs.setText(tableModel.getValueAt(row, 9).toString());
            txtFats.setText(tableModel.getValueAt(row, 10).toString());
            txtFiber.setText(tableModel.getValueAt(row, 11) == null ? "" : tableModel.getValueAt(row, 11).toString());
            txtSugar.setText(tableModel.getValueAt(row, 12) == null ? "" : tableModel.getValueAt(row, 12).toString());
            txtSaturatedFat.setText(tableModel.getValueAt(row, 13) == null ? "" : tableModel.getValueAt(row, 13).toString());
            txtSodium.setText(tableModel.getValueAt(row, 14) == null ? "" : tableModel.getValueAt(row, 14).toString());
            previousServingUnit = cmbServingUnit.getSelectedItem().toString();
            captureNutritionBaseline();
            FoodItem selectedFood = foodService.getFoodById(Integer.parseInt(txtFoodId.getText()));
            if (selectedFood != null) selectedNutritionSource = selectedFood.getNutritionSource();

            btnAdd.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnDelete.setEnabled(true);
        }
    }

    private void clearFormFields() {
        txtFoodId.setText("");
        txtFoodName.setText("");
        cmbBrandName.setSelectedItem("Generic / No Brand");
        txtBarcodeNumber.setText("");
        setFoodCategory("Other");
        setServingUnit("grams");
        txtDefaultServingSize.setText("100.0");
        txtServingQuantity.setText("1");
        txtCalories.setText("");
        txtProtein.setText("");
        txtCarbs.setText("");
        txtFats.setText("");
        txtFiber.setText("");
        txtSugar.setText("");
        txtSaturatedFat.setText("");
        txtSodium.setText("");

        tblFoods.clearSelection();
        btnAdd.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);
    }

    public void loadFoodTableData() {
        onFilterOrSort();
    }

    private void onFilterOrSort() {
        if (reloadingCategoryOptions) return;

        String keyword = (txtSearch != null) ? txtSearch.getText().trim() : "";
        Object selectedCategory = cmbFilterCategory == null ? null : cmbFilterCategory.getSelectedItem();
        String category = selectedCategory == null || "All categories".equals(selectedCategory.toString())
                ? "" : selectedCategory.toString();
        List<FoodItem> items = category.isEmpty()
                ? foodService.searchFood(keyword) : foodService.filterFoodsByCategory(category);
        if (!category.isEmpty() && !keyword.isEmpty()) {
            String normalized = keyword.toLowerCase();
            items.removeIf(item -> !item.getFoodName().toLowerCase().contains(normalized));
        }

        Object selectedCriterion = cmbSortCriterion == null ? null : cmbSortCriterion.getSelectedItem();
        String criterion = selectedCriterion == null ? "Name" : selectedCriterion.toString();
        boolean ascending = (chkAscending == null) || chkAscending.isSelected();

        List<FoodItem> sorted = foodService.getSortedFoods(items, criterion, ascending);

        tableModel.setRowCount(0);
        for (FoodItem item : sorted) {
            tableModel.addRow(new Object[]{
                Boolean.FALSE,
                item.getFoodId(),
                item.getFoodName(),
                item.getBrandName(),
                item.getCategoryName(),
                item.getDefaultServingSize() + " " + item.getServingUnit(),
                item.getBarcodeNumber() != null ? item.getBarcodeNumber()
                        : item.getInternalBarcode() == null ? "" : "Internal " + item.getInternalBarcode(),
                item.getCalories(),
                item.getProtein(),
                item.getCarbohydrates(),
                item.getFats(),
                item.getFiber(),
                item.getSugar(),
                item.getSaturatedFat(),
                item.getSodium(),
                ""
            });
        }
        foodCountLabel.setText("(" + sorted.size() + " items)");
    }

    private String selectedBrand() {
        Object value = cmbBrandName == null ? null : cmbBrandName.getSelectedItem();
        String brand = value == null ? "" : value.toString().trim();
        return "Generic / No Brand".equalsIgnoreCase(brand) || "Other / Custom".equalsIgnoreCase(brand) ? "" : brand;
    }

    private void selectBrand(String brand) {
        String value = brand == null || brand.isBlank() ? "Generic / No Brand" : brand.trim();
        cmbBrandName.setSelectedItem(value);
    }

    private void setServingUnit(String unit) {
        changingServingUnit = true;
        cmbServingUnit.setSelectedItem(unit);
        previousServingUnit = unit;
        changingServingUnit = false;
    }

    private void setFoodCategory(String category) {
        settingCategory = true;
        cmbFoodCategory.setSelectedItem(category);
        settingCategory = false;
    }

    private void compareSelectedFoods() {
        List<FoodItem> selected = new ArrayList<>();
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if (Boolean.TRUE.equals(tableModel.getValueAt(row, 0))) {
                int id = ((Number) tableModel.getValueAt(row, 1)).intValue();
                FoodItem food = foodService.getFoodById(id);
                if (food != null) selected.add(food);
            }
        }
        try {
            List<nutritrack.model.FoodComparison.NutrientResult> results = foodService.compareFoods(selected);
            StringBuilder text = new StringBuilder("Compared per catalog serving: ");
            for (var result : results) {
                if (text.length() > 33) text.append("  |  ");
                text.append(result.getNutrient()).append(" low: ").append(result.getLowestFood())
                        .append(" (").append(String.format(java.util.Locale.ROOT, "%.1f", result.getLowestValue()))
                        .append("), high: ").append(result.getHighestFood()).append(" (")
                        .append(String.format(java.util.Locale.ROOT, "%.1f", result.getHighestValue())).append(')');
            }
            compareResultLabel.setText(text.toString());
        } catch (RuntimeException error) {
            compareResultLabel.setText(error.getMessage());
        }
    }

    private void loadCategoryOptions() {
        List<String> categories = new ArrayList<>(List.of("Fruits", "Vegetables", "Dairy", "Grains", "Cereals",
                "Pulses and Legumes", "Meat", "Seafood", "Eggs", "Bakery", "Beverages", "Snacks",
                "Sweets and Desserts", "Spices and Condiments", "Other"));
        for (String category : foodService.getFoodCategories()) {
            if (categories.stream().noneMatch(existing -> existing.equalsIgnoreCase(category))) categories.add(category);
        }
        categories.sort(String.CASE_INSENSITIVE_ORDER);
        Object selectedFoodCategory = cmbFoodCategory.getSelectedItem();
        Object selectedFilter = cmbFilterCategory.getSelectedItem();
        reloadingCategoryOptions = true;
        settingCategory = true;
        try {
            cmbFoodCategory.removeAllItems();
            cmbFoodCategory.setEditable(true);
            cmbFilterCategory.removeAllItems();
            cmbFilterCategory.addItem("All categories");
            for (String category : categories) {
                cmbFoodCategory.addItem(category);
                cmbFilterCategory.addItem(category);
            }
            cmbFoodCategory.setSelectedItem(selectedFoodCategory == null ? "Other" : selectedFoodCategory);
            cmbFilterCategory.setSelectedItem(selectedFilter == null ? "All categories" : selectedFilter);
        } finally {
            settingCategory = false;
            reloadingCategoryOptions = false;
        }
        onFilterOrSort();
    }

    /**
     * Standalone main runner allowing Member 1 to test this panel in an independent window.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }

            JFrame frame = new JFrame("NutriTrack - Food Management Module (Member 1 Test)");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(950, 600);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(new FoodManagementPanel());
            frame.setVisible(true);
        });
    }
}
