package nutritrack.ui;

import nutritrack.model.FoodItem;
import nutritrack.model.FoodSearchResult;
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
    private JTextField txtBrandName;
    private JTextField txtBarcodeNumber;
    private JButton btnSearchOnline;
    private JTextArea lblOnlineStatus;
    private JComboBox<String> cmbServingUnit;
    private JComboBox<String> cmbFoodCategory;
    private JTextField txtDefaultServingSize;
    private JTextField txtCalories;
    private JTextField txtProtein;
    private JTextField txtCarbs;
    private JTextField txtFats;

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

    // Table Column Headers
    private static final String[] COLUMN_NAMES = {
        "ID", "Food Name", "Brand", "Category", "Unit", "Serving Size", "Barcode",
        "Calories (kcal)", "Protein (g)", "Carbs (g)", "Fats (g)", "Actions"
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

        JLabel title = new JLabel("Food Catalog Management");
        title.setFont(UIConstants.FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Manage nutritional food profiles, portions, and baseline macros");
        subtitle.setFont(UIConstants.FONT_BODY);
        subtitle.setForeground(new Color(232, 237, 242));

        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        return header;
    }

    private JPanel createFormPanel() {
        JPanel formContainer = new JPanel(new BorderLayout(10, 10));
        formContainer.setPreferredSize(new Dimension(390, 0));
        formContainer.setBackground(UIConstants.PANEL_BACKGROUND);
        formContainer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UIConstants.BORDER_COLOR, 1),
            new EmptyBorder(12, 12, 12, 12)
        ));

        JLabel formTitle = new JLabel("Food Item Details");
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
        txtFoodId.setBackground(new Color(245, 245, 245));
        txtFoodId.setVisible(false); // keep invisible or for internal tracking

        txtFoodName = new JTextField(15);
        txtFoodName.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { lookupFoodByName(); }
            @Override public void removeUpdate(DocumentEvent e) { lookupFoodByName(); }
            @Override public void changedUpdate(DocumentEvent e) { lookupFoodByName(); }
        });
        btnSearchOnline = new JButton("Search USDA");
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
        cmbServingUnit = new JComboBox<>(new String[]{"grams", "ml", "cup", "pieces", "tablespoon"});
        cmbServingUnit.setEditable(true);
        cmbFoodCategory = new JComboBox<>(new String[]{"Fruits", "Vegetables", "Dairy", "Grains",
                "Protein", "Snacks", "Beverages", "Fast Food", "Other"});
        cmbFoodCategory.setEditable(true);
        txtBrandName = new JTextField(15);
        txtBarcodeNumber = new JTextField(15);
        txtDefaultServingSize = new JTextField("100.0", 15);
        txtCalories = new JTextField(15);
        txtProtein = new JTextField(15);
        txtCarbs = new JTextField(15);
        txtFats = new JTextField(15);

        int row = 0;
        addFormField(fieldsPanel, gbc, row++, "Food Name*:", txtFoodName);
        addFormField(fieldsPanel, gbc, row++, "Brand:", txtBrandName);
        addFormField(fieldsPanel, gbc, row++, "Category:", cmbFoodCategory);
        addFormField(fieldsPanel, gbc, row++, "Barcode:", txtBarcodeNumber);
        addFormField(fieldsPanel, gbc, row++, "Online Search:", onlinePanel);
        addFormField(fieldsPanel, gbc, row++, "Serving Unit:", cmbServingUnit);
        addFormField(fieldsPanel, gbc, row++, "Default Serving Size*:", txtDefaultServingSize);
        addFormField(fieldsPanel, gbc, row++, "Calories (kcal)*:", txtCalories);
        addFormField(fieldsPanel, gbc, row++, "Protein (g)*:", txtProtein);
        addFormField(fieldsPanel, gbc, row++, "Carbohydrates (g)*:", txtCarbs);
        addFormField(fieldsPanel, gbc, row++, "Fats (g)*:", txtFats);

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

    private JPanel createTablePanel() {
        JPanel tableContainer = new JPanel(new BorderLayout(10, 10));
        tableContainer.setBackground(UIConstants.PANEL_BACKGROUND);
        tableContainer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UIConstants.BORDER_COLOR, 1),
            new EmptyBorder(10, 10, 10, 10)
        ));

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

        cmbFilterCategory = new JComboBox<>(new String[]{"All categories", "Fruits", "Vegetables", "Dairy",
                "Grains", "Protein", "Snacks", "Beverages", "Fast Food", "Other"});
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
        toolbar.add(btnRefresh, controls);

        tableContainer.add(toolbar, BorderLayout.NORTH);

        // Catalog Table
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
            @Override public boolean isCellEditable(int row, int col) {
                return col == COLUMN_NAMES.length - 1;
            }
        };

        tblFoods = new JTable(tableModel);
        tblFoods.setFont(UIConstants.FONT_BODY);
        tblFoods.setRowHeight(32);
        tblFoods.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblFoods.getTableHeader().setFont(UIConstants.FONT_BOLD);
        tblFoods.getTableHeader().setBackground(UIConstants.BACKGROUND_COLOR);
        tblFoods.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] preferredColumnWidths = {40, 180, 75, 75, 50, 85, 85, 90, 70, 70, 65, 150};
        for (int i = 0; i < preferredColumnWidths.length; i++) {
            tblFoods.getColumnModel().getColumn(i).setPreferredWidth(preferredColumnWidths[i]);
        }

        // Center align numerical columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 5; i <= 10; i++) {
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
        lblOnlineStatus.setText("Searching USDA…");
        new SwingWorker<List<FoodSearchResult>, Void>() {
            @Override
            protected List<FoodSearchResult> doInBackground() throws Exception {
                return foodService.searchOnline(query);
            }

            @Override
            protected void done() {
                btnSearchOnline.setEnabled(true);
                try {
                    List<FoodSearchResult> matches = get();
                    if (matches.isEmpty()) {
                        lblOnlineStatus.setText("No matches. You can enter nutrition manually.");
                        return;
                    }
                    JComboBox<FoodSearchResult> choices = new JComboBox<>(matches.toArray(new FoodSearchResult[0]));
                    Theme.styleTree(choices);
                    choices.setRenderer(new DefaultListCellRenderer() {
                        @Override
                        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                boolean isSelected, boolean cellHasFocus) {
                            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                            if (value instanceof FoodSearchResult) setText(((FoodSearchResult) value).getDisplayName());
                            return this;
                        }
                    });
                    Theme.styleTree(choices);
                    int choice = JOptionPane.showConfirmDialog(FoodManagementPanel.this, choices,
                            "Choose a USDA food match", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (choice == JOptionPane.OK_OPTION && choices.getSelectedItem() instanceof FoodSearchResult) {
                        loadOnlineFoodDetails((FoodSearchResult) choices.getSelectedItem());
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
                    cmbServingUnit.setSelectedItem(details.getServingUnit() == null ? "grams" : details.getServingUnit());
                    txtDefaultServingSize.setText(details.getServingSize() == null ? "" : details.getServingSize().toString());
                    txtCalories.setText(details.getCalories() == null ? "" : details.getCalories().toString());
                    txtProtein.setText(details.getProtein() == null ? "" : details.getProtein().toString());
                    txtCarbs.setText(details.getCarbohydrates() == null ? "" : details.getCarbohydrates().toString());
                    txtFats.setText(details.getFats() == null ? "" : details.getFats().toString());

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
        double calories = ValidationUtils.parseNonNegativeDouble(txtCalories.getText(), "Calories");
        double protein = ValidationUtils.parseNonNegativeDouble(txtProtein.getText(), "Protein");
        double carbs = ValidationUtils.parseNonNegativeDouble(txtCarbs.getText(), "Carbohydrates");
        double fats = ValidationUtils.parseNonNegativeDouble(txtFats.getText(), "Fats");

        String brand = txtBrandName.getText().trim();
        String category = cmbFoodCategory.getSelectedItem() == null
                ? "Other" : cmbFoodCategory.getSelectedItem().toString().trim();
        String barcode = txtBarcodeNumber.getText().trim();
        return new FoodItem(name, unit, servingSize, calories, protein, carbs, fats,
                brand, category, barcode);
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
            btnAdd.setEnabled(true);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
            return;
        }

        txtFoodId.setText(String.valueOf(exactMatch.getFoodId()));
        cmbServingUnit.setSelectedItem(exactMatch.getServingUnit());
        txtDefaultServingSize.setText(String.valueOf(exactMatch.getDefaultServingSize()));
        txtBrandName.setText(exactMatch.getBrandName());
        cmbFoodCategory.setSelectedItem(exactMatch.getCategoryName());
        txtBarcodeNumber.setText(exactMatch.getBarcodeNumber() == null ? "" : exactMatch.getBarcodeNumber());
        txtCalories.setText(String.valueOf(exactMatch.getCalories()));
        txtProtein.setText(String.valueOf(exactMatch.getProtein()));
        txtCarbs.setText(String.valueOf(exactMatch.getCarbohydrates()));
        txtFats.setText(String.valueOf(exactMatch.getFats()));
        btnAdd.setEnabled(false);
        btnUpdate.setEnabled(true);
        btnDelete.setEnabled(true);
    }

    private void clearNutritionFields() {
        cmbServingUnit.setSelectedItem("grams");
        txtDefaultServingSize.setText("100.0");
        txtCalories.setText("");
        txtProtein.setText("");
        txtCarbs.setText("");
        txtFats.setText("");
    }

    private void populateFormFromSelectedRow() {
        int row = tblFoods.getSelectedRow();
        if (row != -1) {
            txtFoodId.setText(tableModel.getValueAt(row, 0).toString());
            txtFoodName.setText(tableModel.getValueAt(row, 1).toString());
            txtBrandName.setText(tableModel.getValueAt(row, 2).toString());
            cmbFoodCategory.setSelectedItem(tableModel.getValueAt(row, 3).toString());
            cmbServingUnit.setSelectedItem(tableModel.getValueAt(row, 4).toString());
            txtDefaultServingSize.setText(tableModel.getValueAt(row, 5).toString());
            txtBarcodeNumber.setText(tableModel.getValueAt(row, 6).toString());
            txtCalories.setText(tableModel.getValueAt(row, 7).toString());
            txtProtein.setText(tableModel.getValueAt(row, 8).toString());
            txtCarbs.setText(tableModel.getValueAt(row, 9).toString());
            txtFats.setText(tableModel.getValueAt(row, 10).toString());

            btnAdd.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnDelete.setEnabled(true);
        }
    }

    private void clearFormFields() {
        txtFoodId.setText("");
        txtFoodName.setText("");
        txtBrandName.setText("");
        txtBarcodeNumber.setText("");
        cmbFoodCategory.setSelectedItem("Other");
        cmbServingUnit.setSelectedIndex(0);
        txtDefaultServingSize.setText("100.0");
        txtCalories.setText("");
        txtProtein.setText("");
        txtCarbs.setText("");
        txtFats.setText("");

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
                item.getFoodId(),
                item.getFoodName(),
                item.getBrandName(),
                item.getCategoryName(),
                item.getServingUnit(),
                item.getDefaultServingSize(),
                item.getBarcodeNumber() == null ? "" : item.getBarcodeNumber(),
                item.getCalories(),
                item.getProtein(),
                item.getCarbohydrates(),
                item.getFats(),
                ""
            });
        }
    }

    private void loadCategoryOptions() {
        List<String> categories = foodService.getFoodCategories();
        if (categories.isEmpty()) return;
        Object selectedFoodCategory = cmbFoodCategory.getSelectedItem();
        Object selectedFilter = cmbFilterCategory.getSelectedItem();
        reloadingCategoryOptions = true;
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
