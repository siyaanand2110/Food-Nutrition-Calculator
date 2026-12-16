package nutritrack.service;

import nutritrack.database.FoodDAO;
import nutritrack.model.FoodComparison;
import nutritrack.model.FoodItem;
import nutritrack.model.FoodSearchResult;
import nutritrack.model.ProductSearchResult;
import nutritrack.utils.ValidationUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Service Layer for Food Management.
 * Handles business validation, delegates persistence to FoodDAO,
 * and provides sorting and searching algorithms using Java Collections.
 *
 * Owned and maintained by: Member 1 (Food Management)
 */
public class FoodService {

    private final FoodDAO foodDAO;
    private final USDAApiService usdaApiService;
    private final OpenFoodFactsService openFoodFactsService;

    /**
     * Default constructor creating an internal FoodDAO instance.
     */
    public FoodService() {
        this(new FoodDAO(), new USDAApiService());
    }

    /**
     * Constructor allowing dependency injection (useful for unit testing).
     */
    public FoodService(FoodDAO foodDAO) {
        this(foodDAO, new USDAApiService());
    }

    public FoodService(FoodDAO foodDAO, USDAApiService usdaApiService) {
        this(foodDAO, usdaApiService, new OpenFoodFactsService());
    }

    public FoodService(FoodDAO foodDAO, USDAApiService usdaApiService,
            OpenFoodFactsService openFoodFactsService) {
        this.foodDAO = (foodDAO != null) ? foodDAO : new FoodDAO();
        this.usdaApiService = usdaApiService != null ? usdaApiService : new USDAApiService();
        this.openFoodFactsService = openFoodFactsService != null
                ? openFoodFactsService : new OpenFoodFactsService();
    }

    /**
     * Validates and registers a new FoodItem into the catalog.
     *
     * @param food The food item to add
     * @return true if successfully persisted, false otherwise
     */
    public boolean addFood(FoodItem food) {
        validateFoodItem(food);
        ensureCategoryExists(food.getCategoryName());
        validateUniqueBarcode(food);
        return foodDAO.insert(food);
    }

    /**
     * Validates and updates an existing FoodItem.
     *
     * @param food The food item with updated properties
     * @return true if updated successfully, false otherwise
     */
    public boolean updateFood(FoodItem food) {
        validateFoodItem(food);
        if (food.getFoodId() <= 0) {
            throw new IllegalArgumentException("Cannot update food without a valid positive food ID.");
        }
        ensureCategoryExists(food.getCategoryName());
        validateUniqueBarcode(food);
        return foodDAO.update(food);
    }

    /**
     * Deletes a food item by ID.
     *
     * @param foodId ID of food to delete
     * @return true if deleted, false otherwise
     */
    public boolean deleteFood(int foodId) {
        if (foodId <= 0) {
            throw new IllegalArgumentException("Food ID must be positive.");
        }
        return foodDAO.delete(foodId);
    }

    /**
     * Fetches a single food item by its ID.
     */
    public FoodItem getFoodById(int foodId) {
        if (foodId <= 0) {
            return null;
        }
        return foodDAO.findById(foodId);
    }

    /**
     * Retrieves all food items from the catalog.
     */
    public List<FoodItem> getAllFoods() {
        return foodDAO.findAll();
    }

    /**
     * Searches foods by keyword.
     */
    public List<FoodItem> searchFood(String name) {
        return foodDAO.searchByName(name);
    }

    public List<String> getFoodCategories() {
        return foodDAO.findCategories();
    }

    public void ensureDatabaseReady() throws SQLException {
        foodDAO.initializeExtendedSchema();
    }

    public boolean addFoodCategory(String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name is required.");
        }
        String normalized = categoryName.trim();
        if (normalized.length() > 80) {
            throw new IllegalArgumentException("Category cannot exceed 80 characters.");
        }
        for (String existing : foodDAO.findCategories()) {
            if (existing.equalsIgnoreCase(normalized)) return false;
        }
        return foodDAO.insertCategory(normalized);
    }

    public List<FoodItem> filterFoodsByCategory(String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()
                || "All".equalsIgnoreCase(categoryName.trim())) {
            return getAllFoods();
        }
        return foodDAO.findByCategory(categoryName.trim());
    }

    public FoodItem searchFoodByBarcode(String barcodeNumber) {
        if (barcodeNumber == null || barcodeNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Barcode number is required.");
        }
        validateBarcode(barcodeNumber);
        return foodDAO.findByBarcode(barcodeNumber.trim());
    }

    public boolean saveScannedProduct(int foodId) {
        if (foodId <= 0) throw new IllegalArgumentException("Food ID must be positive.");
        FoodItem food = foodDAO.findById(foodId);
        if (food == null || food.getBarcodeNumber() == null) {
            throw new IllegalArgumentException("Only a catalog food with a barcode can be saved as scanned.");
        }
        return foodDAO.saveScannedProduct(foodId);
    }

    public List<FoodItem> getSavedScannedProducts() {
        return foodDAO.findScannedProducts();
    }

    public boolean removeSavedScannedProduct(int foodId) {
        if (foodId <= 0) throw new IllegalArgumentException("Food ID must be positive.");
        return foodDAO.deleteScannedProduct(foodId);
    }

    public List<FoodComparison.NutrientResult> compareFoods(List<FoodItem> foods) {
        return FoodComparison.compare(foods);
    }

    /** Searches the USDA catalog without writing to the local food table. */
    public List<FoodSearchResult> searchOnline(String query) throws IOException, InterruptedException {
        return usdaApiService.searchFoods(query);
    }

    /** Retrieves USDA detail for a selected result without writing to the local food table. */
    public FoodSearchResult getOnlineFoodDetails(String fdcId) throws IOException, InterruptedException {
        return usdaApiService.getFoodDetails(fdcId);
    }

    public List<ProductSearchResult> searchBrandedProducts(String query) throws IOException, InterruptedException {
        return openFoodFactsService.search(query);
    }

    public List<ProductSearchResult> searchBrandedProducts(String query, String category)
            throws IOException, InterruptedException {
        return openFoodFactsService.search(query, category);
    }

    public List<ProductSearchResult> searchBrandedProducts(String query, String category, String brand)
            throws IOException, InterruptedException {
        return openFoodFactsService.search(query, category, brand);
    }

    public ProductSearchResult getBrandedProduct(String barcode) throws IOException, InterruptedException {
        return openFoodFactsService.getByBarcode(barcode);
    }

    /**
     * Sorts a list of food items based on the chosen nutritional criterion.
     * Implements sorting using Java Collections and Comparator.
     *
     * @param items List of FoodItems to sort
     * @param criterion Attribute to sort by: "NAME", "CALORIES", "PROTEIN", "CARBS", "FATS"
     * @param ascending true for ascending, false for descending
     * @return New list sorted according to the criterion
     */
    public List<FoodItem> getSortedFoods(List<FoodItem> items, String criterion, boolean ascending) {
        if (items == null || items.isEmpty()) {
            return new ArrayList<>();
        }

        List<FoodItem> sortedList = new ArrayList<>(items);
        Comparator<FoodItem> comparator;

        String key = (criterion != null) ? criterion.trim().toUpperCase() : "NAME";

        switch (key) {
            case "CALORIES":
                comparator = Comparator.comparingDouble(FoodItem::getCalories);
                break;
            case "PROTEIN":
                comparator = Comparator.comparingDouble(FoodItem::getProtein);
                break;
            case "CARBS":
            case "CARBOHYDRATES":
                comparator = Comparator.comparingDouble(FoodItem::getCarbohydrates);
                break;
            case "FATS":
                comparator = Comparator.comparingDouble(FoodItem::getFats);
                break;
            case "NAME":
            default:
                comparator = Comparator.comparing(FoodItem::getFoodName, String.CASE_INSENSITIVE_ORDER);
                break;
        }

        if (!ascending) {
            comparator = comparator.reversed();
        }

        sortedList.sort(comparator);
        return sortedList;
    }

    /**
     * Performs business rule validations on a FoodItem.
     */
    private void validateFoodItem(FoodItem food) {
        if (food == null) {
            throw new IllegalArgumentException("Food item cannot be null.");
        }
        if (!ValidationUtils.isNotEmpty(food.getFoodName())) {
            throw new IllegalArgumentException("Food name is required and cannot be empty.");
        }
        if (food.getDefaultServingSize() <= 0) {
            throw new IllegalArgumentException("Default serving size must be greater than zero.");
        }
        if (food.getCalories() < 0) {
            throw new IllegalArgumentException("Calories cannot be negative.");
        }
        if (food.getProtein() < 0 || food.getCarbohydrates() < 0 || food.getFats() < 0) {
            throw new IllegalArgumentException("Macronutrients (Protein, Carbs, Fats) cannot be negative.");
        }
        validateBarcode(food.getBarcodeNumber());
    }

    private void validateBarcode(String barcodeNumber) {
        if (barcodeNumber != null && !barcodeNumber.trim().isEmpty()
                && !barcodeNumber.trim().matches("(?:\\d{8,14}|NT-[A-Za-z0-9-]{8,40})")) {
            throw new IllegalArgumentException("Enter a valid manufacturer barcode or NutriTrack internal barcode.");
        }
    }

    private void validateUniqueBarcode(FoodItem food) {
        if (food.getBarcodeNumber() == null) return;
        FoodItem existing = foodDAO.findByBarcode(food.getBarcodeNumber());
        if (existing != null && existing.getFoodId() != food.getFoodId()) {
            throw new IllegalArgumentException("This barcode is already assigned to another food item.");
        }
    }

    private void ensureCategoryExists(String categoryName) {
        for (String existing : foodDAO.findCategories()) {
            if (existing.equalsIgnoreCase(categoryName)) return;
        }
        if (!foodDAO.insertCategory(categoryName)) {
            throw new IllegalArgumentException("Could not save food category. Check the database connection.");
        }
    }
}
