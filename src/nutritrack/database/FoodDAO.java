package nutritrack.database;

import nutritrack.model.FoodItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for food_items table.
 * Executes SQL CRUD operations via JDBC and maps ResultSets to FoodItem domain objects.
 *
 * Owned and maintained by: Member 1 (Food Management)
 */
public class FoodDAO {
    private static volatile boolean extendedSchemaReady;

    private static final String FOOD_COLUMNS =
            "f.food_id, f.food_name, f.serving_unit, f.default_serving_size, f.calories, "
            + "f.protein, f.carbohydrates, f.fats, f.brand_name, "
            + "COALESCE(c.category_name, 'Other') AS category_name, f.barcode_number, "
            + "f.fiber, f.sugar, f.saturated_fat, f.sodium, f.internal_barcode, f.barcode_type, f.nutrition_source";

    public void initializeExtendedSchema() throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
        }
    }

    /**
     * Inserts a new FoodItem into the database.
     * Sets the generated food_id onto the passed FoodItem object.
     *
     * @param food The FoodItem to insert
     * @return true if insertion was successful, false otherwise
     */
    public boolean insert(FoodItem food) {
        if (food == null) {
            return false;
        }

        String sql = "INSERT INTO food_items (food_name, serving_unit, default_serving_size, calories, protein, "
                   + "carbohydrates, fats, brand_name, category_id, barcode_number, fiber, sugar, saturated_fat, sodium) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, "
                   + "(SELECT category_id FROM food_categories WHERE category_name = ?), ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                stmt.setString(1, food.getFoodName());
                stmt.setString(2, food.getServingUnit());
                stmt.setDouble(3, food.getDefaultServingSize());
                stmt.setDouble(4, food.getCalories());
                stmt.setDouble(5, food.getProtein());
                stmt.setDouble(6, food.getCarbohydrates());
                stmt.setDouble(7, food.getFats());
                stmt.setString(8, food.getBrandName());
                stmt.setString(9, food.getCategoryName());
                stmt.setString(10, food.getBarcodeNumber());
                stmt.setObject(11, food.getFiber());
                stmt.setObject(12, food.getSugar());
                stmt.setObject(13, food.getSaturatedFat());
                stmt.setObject(14, food.getSodium());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows > 0) {
                    try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            food.setFoodId(generatedKeys.getInt(1));
                        }
                    }
                    if (food.getInternalBarcode() == null) {
                        food.setInternalBarcode("NT-" + String.format("%08d", food.getFoodId()));
                    }
                    String barcodeType = food.getBarcodeNumber() == null ? "INTERNAL_CODE_128" : "EAN_UPC";
                    try (PreparedStatement metadata = conn.prepareStatement(
                            "UPDATE food_items SET internal_barcode = ?, barcode_type = ?, nutrition_source = ? WHERE food_id = ?")) {
                        metadata.setString(1, food.getInternalBarcode());
                        metadata.setString(2, barcodeType);
                        metadata.setString(3, food.getNutritionSource());
                        metadata.setInt(4, food.getFoodId());
                        metadata.executeUpdate();
                    }
                    food.setBarcodeType(barcodeType);
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Failed to insert food item: " + e.getMessage());
        }
        return false;
    }

    /**
     * Updates an existing FoodItem in the database based on food_id.
     *
     * @param food The FoodItem with updated values
     * @return true if record was updated, false otherwise
     */
    public boolean update(FoodItem food) {
        if (food == null || food.getFoodId() <= 0) {
            return false;
        }

        String sql = "UPDATE food_items SET food_name = ?, serving_unit = ?, default_serving_size = ?, "
                   + "calories = ?, protein = ?, carbohydrates = ?, fats = ?, brand_name = ?, "
                   + "category_id = (SELECT category_id FROM food_categories WHERE category_name = ?), "
                   + "barcode_number = ?, fiber = ?, sugar = ?, saturated_fat = ?, sodium = ?, "
                   + "barcode_type = ?, nutrition_source = ? WHERE food_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, food.getFoodName());
                stmt.setString(2, food.getServingUnit());
                stmt.setDouble(3, food.getDefaultServingSize());
                stmt.setDouble(4, food.getCalories());
                stmt.setDouble(5, food.getProtein());
                stmt.setDouble(6, food.getCarbohydrates());
                stmt.setDouble(7, food.getFats());
                stmt.setString(8, food.getBrandName());
                stmt.setString(9, food.getCategoryName());
                stmt.setString(10, food.getBarcodeNumber());
                stmt.setObject(11, food.getFiber());
                stmt.setObject(12, food.getSugar());
                stmt.setObject(13, food.getSaturatedFat());
                stmt.setObject(14, food.getSodium());
                stmt.setString(15, food.getBarcodeNumber() == null ? "INTERNAL_CODE_128" : "EAN_UPC");
                stmt.setString(16, food.getNutritionSource());
                stmt.setInt(17, food.getFoodId());

                boolean updated = stmt.executeUpdate() > 0;
                if (!updated) return false;
                String scannedUpdate = food.getBarcodeNumber() == null
                        ? "DELETE FROM scanned_products WHERE food_id = ?"
                        : "UPDATE scanned_products SET barcode_number = ? WHERE food_id = ?";
                try (PreparedStatement scanStmt = conn.prepareStatement(scannedUpdate)) {
                    if (food.getBarcodeNumber() == null) {
                        scanStmt.setInt(1, food.getFoodId());
                    } else {
                        scanStmt.setString(1, food.getBarcodeNumber());
                        scanStmt.setInt(2, food.getFoodId());
                    }
                    scanStmt.executeUpdate();
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Failed to update food item ID " + food.getFoodId() + ": " + e.getMessage());
        }
        return false;
    }

    /**
     * Deletes a FoodItem from the database by its ID.
     * Note: Deletion will be rejected if the food is referenced in a meal_items record.
     *
     * @param foodId ID of the food item to delete
     * @return true if deleted, false otherwise
     */
    public boolean delete(int foodId) {
        if (foodId <= 0) {
            return false;
        }

        String sql = "DELETE FROM food_items WHERE food_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, foodId);
                return stmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Failed to delete food item ID " + foodId + ": " + e.getMessage());
        }
        return false;
    }

    /**
     * Retrieves a single FoodItem by its primary key ID.
     *
     * @param foodId Database primary key
     * @return FoodItem object or null if not found
     */
    public FoodItem findById(int foodId) {
        if (foodId <= 0) {
            return null;
        }

        String sql = "SELECT " + FOOD_COLUMNS + " FROM food_items f "
                   + "LEFT JOIN food_categories c ON f.category_id = c.category_id WHERE f.food_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, foodId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return mapRowToFoodItem(rs);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Error finding food item ID " + foodId + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Retrieves all food items from the catalog sorted by name.
     *
     * @return List of all FoodItems (never null)
     */
    public List<FoodItem> findAll() {
        List<FoodItem> list = new ArrayList<>();
        String sql = "SELECT " + FOOD_COLUMNS + " FROM food_items f "
                   + "LEFT JOIN food_categories c ON f.category_id = c.category_id ORDER BY f.food_name ASC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = executeAllFoods(conn, stmt, sql)) {

            while (rs.next()) {
                list.add(mapRowToFoodItem(rs));
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Error fetching all food items: " + e.getMessage());
        }
        return list;
    }

    /**
     * Searches for food items whose name contains the search keyword (case-insensitive).
     *
     * @param keyword Partial or full food name
     * @return List of matching FoodItems (never null)
     */
    public List<FoodItem> searchByName(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }

        List<FoodItem> list = new ArrayList<>();
        String sql = "SELECT " + FOOD_COLUMNS + " FROM food_items f "
                   + "LEFT JOIN food_categories c ON f.category_id = c.category_id "
                   + "WHERE LOWER(f.food_name) LIKE LOWER(?) ORDER BY f.food_name ASC";

        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, "%" + keyword.trim() + "%");
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRowToFoodItem(rs));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Error searching food items with keyword '" + keyword + "': " + e.getMessage());
        }
        return list;
    }

    public FoodItem findByBarcode(String barcodeNumber) {
        if (barcodeNumber == null || barcodeNumber.trim().isEmpty()) return null;
        String sql = "SELECT " + FOOD_COLUMNS + " FROM food_items f "
                   + "LEFT JOIN food_categories c ON f.category_id = c.category_id "
                   + "WHERE f.barcode_number = ? OR f.internal_barcode = ?";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, barcodeNumber.trim());
                stmt.setString(2, barcodeNumber.trim());
                try (ResultSet rs = stmt.executeQuery()) {
                    return rs.next() ? mapRowToFoodItem(rs) : null;
                }
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Barcode lookup failed: " + e.getMessage());
        }
        return null;
    }

    public List<FoodItem> findByCategory(String categoryName) {
        List<FoodItem> foods = new ArrayList<>();
        if (categoryName == null || categoryName.trim().isEmpty()) return foods;
        String sql = "SELECT " + FOOD_COLUMNS + " FROM food_items f "
                   + "LEFT JOIN food_categories c ON f.category_id = c.category_id "
                   + "WHERE c.category_name = ? ORDER BY f.food_name ASC";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, categoryName.trim());
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) foods.add(mapRowToFoodItem(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Category filter failed: " + e.getMessage());
        }
        return foods;
    }

    public List<String> findCategories() {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT category_name FROM food_categories ORDER BY category_name ASC";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) categories.add(rs.getString("category_name"));
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Category retrieval failed: " + e.getMessage());
        }
        return categories;
    }

    public boolean insertCategory(String categoryName) {
        String sql = "INSERT INTO food_categories (category_name) VALUES (?)";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, categoryName.trim());
                return stmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Category insert failed: " + e.getMessage());
            return false;
        }
    }

    public boolean saveScannedProduct(int foodId) {
        if (foodId <= 0) return false;
        String sql = "INSERT INTO scanned_products (food_id, barcode_number) "
                   + "SELECT food_id, barcode_number FROM food_items "
                   + "WHERE food_id = ? AND barcode_number IS NOT NULL "
                   + "ON DUPLICATE KEY UPDATE barcode_number = VALUES(barcode_number), "
                   + "scanned_at = CURRENT_TIMESTAMP";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, foodId);
                if (stmt.executeUpdate() > 0) return true;
            }
            try (PreparedStatement exists = conn.prepareStatement(
                    "SELECT 1 FROM scanned_products WHERE food_id = ?")) {
                exists.setInt(1, foodId);
                try (ResultSet rs = exists.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Saving scanned product failed: " + e.getMessage());
            return false;
        }
    }

    public List<FoodItem> findScannedProducts() {
        List<FoodItem> foods = new ArrayList<>();
        String sql = "SELECT " + FOOD_COLUMNS + " FROM scanned_products s "
                   + "JOIN food_items f ON s.food_id = f.food_id "
                   + "LEFT JOIN food_categories c ON f.category_id = c.category_id "
                   + "ORDER BY s.scanned_at DESC";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) foods.add(mapRowToFoodItem(rs));
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Saved scan retrieval failed: " + e.getMessage());
        }
        return foods;
    }

    public boolean deleteScannedProduct(int foodId) {
        if (foodId <= 0) return false;
        String sql = "DELETE FROM scanned_products WHERE food_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            ensureExtendedSchema(conn);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, foodId);
                return stmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("[FoodDAO ERROR] Removing saved scan failed: " + e.getMessage());
            return false;
        }
    }

    private void ensureExtendedSchema(Connection conn) throws SQLException {
        if (extendedSchemaReady) return;
        synchronized (FoodDAO.class) {
            if (extendedSchemaReady) return;
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE TABLE IF NOT EXISTS food_categories ("
                        + "category_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "category_name VARCHAR(80) NOT NULL UNIQUE) ENGINE=InnoDB");
                addColumnIfMissing(conn, stmt, "brand_name", "VARCHAR(100) NULL");
                addColumnIfMissing(conn, stmt, "category_id", "INT NULL");
                addColumnIfMissing(conn, stmt, "barcode_number", "VARCHAR(14) NULL");
                addColumnIfMissing(conn, stmt, "internal_barcode", "VARCHAR(48) NULL");
                addColumnIfMissing(conn, stmt, "barcode_type", "VARCHAR(24) NOT NULL DEFAULT 'INTERNAL_CODE_128'");
                addColumnIfMissing(conn, stmt, "nutrition_source", "VARCHAR(40) NOT NULL DEFAULT 'UNKNOWN'");
                addColumnIfMissing(conn, stmt, "fiber", "DECIMAL(10,3) NULL");
                addColumnIfMissing(conn, stmt, "sugar", "DECIMAL(10,3) NULL");
                addColumnIfMissing(conn, stmt, "saturated_fat", "DECIMAL(10,3) NULL");
                addColumnIfMissing(conn, stmt, "sodium", "DECIMAL(10,3) NULL");

                String[] defaults = {"Fruits", "Vegetables", "Dairy", "Grains", "Protein",
                        "Snacks", "Beverages", "Fast Food", "Other"};
                try (PreparedStatement categoryInsert = conn.prepareStatement(
                        "INSERT IGNORE INTO food_categories (category_name) VALUES (?)")) {
                    for (String category : defaults) {
                        categoryInsert.setString(1, category);
                        categoryInsert.addBatch();
                    }
                    categoryInsert.executeBatch();
                }

                try (PreparedStatement backfill = conn.prepareStatement(
                        "UPDATE food_items SET category_id = "
                        + "(SELECT category_id FROM food_categories WHERE category_name = 'Other') "
                        + "WHERE category_id IS NULL")) {
                    backfill.executeUpdate();
                }

                addUniqueIndexIfMissing(conn, stmt, "uq_food_items_barcode", "food_items", "barcode_number");
                addUniqueIndexIfMissing(conn, stmt, "uq_food_items_internal_barcode", "food_items", "internal_barcode");
                try (PreparedStatement backfillInternal = conn.prepareStatement(
                        "UPDATE food_items SET internal_barcode = CONCAT('NT-', LPAD(food_id, 8, '0')) WHERE internal_barcode IS NULL")) {
                    backfillInternal.executeUpdate();
                }
                try (PreparedStatement backfillType = conn.prepareStatement(
                        "UPDATE food_items SET barcode_type = IF(barcode_number IS NULL, 'INTERNAL_CODE_128', 'EAN_UPC')")) {
                    backfillType.executeUpdate();
                }
                addForeignKeyIfMissing(conn, stmt, "fk_food_items_category",
                        "ALTER TABLE food_items ADD CONSTRAINT fk_food_items_category "
                        + "FOREIGN KEY (category_id) REFERENCES food_categories(category_id) ON DELETE SET NULL");

                stmt.execute("CREATE TABLE IF NOT EXISTS scanned_products ("
                        + "scan_id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "food_id INT NOT NULL UNIQUE, "
                        + "barcode_number VARCHAR(14) NOT NULL, "
                        + "scanned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP "
                        + "ON UPDATE CURRENT_TIMESTAMP, "
                        + "CONSTRAINT fk_scanned_products_food FOREIGN KEY (food_id) "
                        + "REFERENCES food_items(food_id) ON DELETE CASCADE) ENGINE=InnoDB");
            }
            extendedSchemaReady = true;
        }
    }

    private void addColumnIfMissing(Connection conn, Statement stmt, String column, String definition)
            throws SQLException {
        try (ResultSet columns = conn.getMetaData().getColumns(conn.getCatalog(), null, "food_items", column)) {
            if (columns.next()) return;
        }
        stmt.execute("ALTER TABLE food_items ADD COLUMN " + column + " " + definition);
    }

    private void addUniqueIndexIfMissing(Connection conn, Statement stmt, String indexName,
                                         String table, String column) throws SQLException {
        try (ResultSet indexes = conn.getMetaData().getIndexInfo(conn.getCatalog(), null, table, true, false)) {
            while (indexes.next()) {
                if (indexName.equalsIgnoreCase(indexes.getString("INDEX_NAME"))
                        || column.equalsIgnoreCase(indexes.getString("COLUMN_NAME"))) return;
            }
        }
        stmt.execute("CREATE UNIQUE INDEX " + indexName + " ON " + table + " (" + column + ")");
    }

    private void addForeignKeyIfMissing(Connection conn, Statement stmt, String keyName, String sql)
            throws SQLException {
        try (ResultSet keys = conn.getMetaData().getImportedKeys(conn.getCatalog(), null, "food_items")) {
            while (keys.next()) {
                if (keyName.equalsIgnoreCase(keys.getString("FK_NAME"))) return;
            }
        }
        stmt.execute(sql);
    }

    /**
     * Helper method to map a ResultSet row to a FoodItem domain instance.
     */
    private FoodItem mapRowToFoodItem(ResultSet rs) throws SQLException {
        FoodItem food = new FoodItem(
            rs.getInt("food_id"),
            rs.getString("food_name"),
            rs.getString("serving_unit"),
            rs.getDouble("default_serving_size"),
            rs.getDouble("calories"),
            rs.getDouble("protein"),
            rs.getDouble("carbohydrates"),
            rs.getDouble("fats"),
            rs.getString("brand_name"),
            rs.getString("category_name"),
            rs.getString("barcode_number"),
            nullableDouble(rs, "fiber"),
            nullableDouble(rs, "sugar"),
            nullableDouble(rs, "saturated_fat"),
            nullableDouble(rs, "sodium")
        );
        food.setInternalBarcode(rs.getString("internal_barcode"));
        food.setBarcodeType(rs.getString("barcode_type"));
        food.setNutritionSource(rs.getString("nutrition_source"));
        return food;
    }

    private Double nullableDouble(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : ((Number) value).doubleValue();
    }

    private ResultSet executeAllFoods(Connection connection, Statement statement, String sql) throws SQLException {
        ensureExtendedSchema(connection);
        return statement.executeQuery(sql);
    }
}
