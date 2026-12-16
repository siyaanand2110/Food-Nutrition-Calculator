CREATE DATABASE IF NOT EXISTS nutritrack_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE nutritrack_db;

CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    password_salt VARCHAR(100) NOT NULL,
    role ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- Upgrade accounts made by the earlier Member 1 schema without deleting users.
ALTER TABLE users MODIFY email VARCHAR(190) NOT NULL;
ALTER TABLE users MODIFY role ENUM('STUDENT', 'ADMIN', 'USER') NOT NULL DEFAULT 'STUDENT';
UPDATE users SET role = 'STUDENT' WHERE role = 'USER';
ALTER TABLE users MODIFY role ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT';

CREATE TABLE IF NOT EXISTS user_profiles (
    user_id INT PRIMARY KEY,
    age INT NULL,
    height_cm DECIMAL(6, 2) NULL,
    current_weight_kg DECIMAL(6, 2) NULL,
    dietary_preference VARCHAR(40) NULL,
    phone VARCHAR(20) NULL,
    CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

INSERT INTO user_profiles (user_id)
SELECT u.user_id FROM users u
LEFT JOIN user_profiles p ON p.user_id = u.user_id
WHERE p.user_id IS NULL;

CREATE TABLE IF NOT EXISTS food_categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(80) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS food_items (
    food_id INT AUTO_INCREMENT PRIMARY KEY,
    food_name VARCHAR(100) NOT NULL UNIQUE,
    brand_name VARCHAR(100) NULL,
    category_id INT NULL,
    serving_unit VARCHAR(30) NOT NULL DEFAULT 'grams',
    default_serving_size DECIMAL(8, 2) NOT NULL DEFAULT 100.00,
    calories DECIMAL(8, 2) NOT NULL,
    protein DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    carbohydrates DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    fats DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    fiber DECIMAL(10, 3) NULL,
    sugar DECIMAL(10, 3) NULL,
    saturated_fat DECIMAL(10, 3) NULL,
    sodium DECIMAL(10, 3) NULL,
    barcode_number VARCHAR(14) NULL UNIQUE,
    internal_barcode VARCHAR(48) NULL,
    barcode_type VARCHAR(24) NOT NULL DEFAULT 'INTERNAL_CODE_128',
    nutrition_source VARCHAR(40) NOT NULL DEFAULT 'UNKNOWN',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_food_items_category FOREIGN KEY (category_id)
        REFERENCES food_categories(category_id) ON DELETE SET NULL,
    UNIQUE KEY uq_food_items_internal_barcode (internal_barcode)
) ENGINE=InnoDB;

SET @food_brand_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'food_items' AND COLUMN_NAME = 'brand_name') = 0,
    'ALTER TABLE food_items ADD COLUMN brand_name VARCHAR(100) NULL',
    'SELECT 1'
);
PREPARE food_brand_column_stmt FROM @food_brand_column_sql;
EXECUTE food_brand_column_stmt;
DEALLOCATE PREPARE food_brand_column_stmt;

SET @food_category_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'food_items' AND COLUMN_NAME = 'category_id') = 0,
    'ALTER TABLE food_items ADD COLUMN category_id INT NULL',
    'SELECT 1'
);
PREPARE food_category_column_stmt FROM @food_category_column_sql;
EXECUTE food_category_column_stmt;
DEALLOCATE PREPARE food_category_column_stmt;

SET @food_barcode_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'food_items' AND COLUMN_NAME = 'barcode_number') = 0,
    'ALTER TABLE food_items ADD COLUMN barcode_number VARCHAR(14) NULL',
    'SELECT 1'
);
PREPARE food_barcode_column_stmt FROM @food_barcode_column_sql;
EXECUTE food_barcode_column_stmt;
DEALLOCATE PREPARE food_barcode_column_stmt;

SET @food_barcode_index_sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'food_items'
       AND COLUMN_NAME = 'barcode_number' AND NON_UNIQUE = 0) = 0,
    'CREATE UNIQUE INDEX uq_food_items_barcode ON food_items (barcode_number)',
    'SELECT 1'
);
PREPARE food_barcode_index_stmt FROM @food_barcode_index_sql;
EXECUTE food_barcode_index_stmt;
DEALLOCATE PREPARE food_barcode_index_stmt;

SET @food_internal_barcode_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'food_items' AND COLUMN_NAME = 'internal_barcode') = 0,
    'ALTER TABLE food_items ADD COLUMN internal_barcode VARCHAR(48) NULL', 'SELECT 1');
PREPARE food_internal_barcode_column_stmt FROM @food_internal_barcode_column_sql;
EXECUTE food_internal_barcode_column_stmt;
DEALLOCATE PREPARE food_internal_barcode_column_stmt;
SET @food_barcode_type_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'food_items' AND COLUMN_NAME = 'barcode_type') = 0,
    'ALTER TABLE food_items ADD COLUMN barcode_type VARCHAR(24) NOT NULL DEFAULT ''INTERNAL_CODE_128''', 'SELECT 1');
PREPARE food_barcode_type_column_stmt FROM @food_barcode_type_column_sql;
EXECUTE food_barcode_type_column_stmt;
DEALLOCATE PREPARE food_barcode_type_column_stmt;
SET @food_nutrition_source_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'food_items' AND COLUMN_NAME = 'nutrition_source') = 0,
    'ALTER TABLE food_items ADD COLUMN nutrition_source VARCHAR(40) NOT NULL DEFAULT ''UNKNOWN''', 'SELECT 1');
PREPARE food_nutrition_source_column_stmt FROM @food_nutrition_source_column_sql;
EXECUTE food_nutrition_source_column_stmt;
DEALLOCATE PREPARE food_nutrition_source_column_stmt;
UPDATE food_items SET internal_barcode = CONCAT('NT-', LPAD(food_id, 8, '0')) WHERE internal_barcode IS NULL;
UPDATE food_items SET barcode_type = IF(barcode_number IS NULL, 'INTERNAL_CODE_128', 'EAN_UPC');
SET @food_internal_barcode_index_sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'food_items' AND INDEX_NAME = 'uq_food_items_internal_barcode') = 0,
    'CREATE UNIQUE INDEX uq_food_items_internal_barcode ON food_items (internal_barcode)', 'SELECT 1');
PREPARE food_internal_barcode_index_stmt FROM @food_internal_barcode_index_sql;
EXECUTE food_internal_barcode_index_stmt;
DEALLOCATE PREPARE food_internal_barcode_index_stmt;

SET @food_category_fk_sql = IF(
    (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
     WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'food_items'
       AND CONSTRAINT_NAME = 'fk_food_items_category') = 0,
    'ALTER TABLE food_items ADD CONSTRAINT fk_food_items_category FOREIGN KEY (category_id) REFERENCES food_categories(category_id) ON DELETE SET NULL',
    'SELECT 1'
);
PREPARE food_category_fk_stmt FROM @food_category_fk_sql;
EXECUTE food_category_fk_stmt;
DEALLOCATE PREPARE food_category_fk_stmt;

INSERT INTO food_categories (category_name) VALUES
    ('Fruits'), ('Vegetables'), ('Dairy'), ('Grains'), ('Protein'),
    ('Snacks'), ('Beverages'), ('Fast Food'), ('Other')
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name);

CREATE TABLE IF NOT EXISTS scanned_products (
    scan_id INT AUTO_INCREMENT PRIMARY KEY,
    food_id INT NOT NULL UNIQUE,
    barcode_number VARCHAR(14) NOT NULL,
    scanned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_scanned_products_food FOREIGN KEY (food_id)
        REFERENCES food_items(food_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS meals (
    meal_id INT AUTO_INCREMENT PRIMARY KEY,
    meal_name VARCHAR(60) NOT NULL,
    meal_date DATE NOT NULL,
    meal_time TIME NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS meal_items (
    meal_item_id INT AUTO_INCREMENT PRIMARY KEY,
    meal_id INT NOT NULL,
    food_id INT NOT NULL,
    quantity DECIMAL(8, 2) NOT NULL,
    calculated_calories DECIMAL(8, 2) NOT NULL,
    calculated_protein DECIMAL(8, 2) NOT NULL,
    calculated_carbs DECIMAL(8, 2) NOT NULL,
    calculated_fats DECIMAL(8, 2) NOT NULL,
    CONSTRAINT fk_meal_items_meal FOREIGN KEY (meal_id) REFERENCES meals(meal_id) ON DELETE CASCADE,
    CONSTRAINT fk_meal_items_food FOREIGN KEY (food_id) REFERENCES food_items(food_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- Reusable meal nutrition calculations are separate from logged meals above.
-- This lets calculator meals preserve external USDA/OFF nutrition snapshots
-- without inserting those products into the shared food catalog.
-- Member 3 user-owned nutrition goals and weight history.
CREATE TABLE IF NOT EXISTS daily_goals (
    goal_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    calorie_goal DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    protein_goal DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    carbs_goal DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    fat_goal DECIMAL(8, 2) NOT NULL DEFAULT 0.00
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS weight_history (
    weight_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    weight DECIMAL(6, 2) NOT NULL,
    height_cm DECIMAL(6, 2) NULL,
    bmi DECIMAL(5, 2) NULL,
    recorded_date DATE NOT NULL,
    INDEX idx_weight_history_user_date (user_id, recorded_date)
) ENGINE=InnoDB;

-- Safe upgrade for existing installs. Legacy rows retain their weight and date;
-- height/BMI stay NULL because the profile height has no historical validity date.
SET @weight_height_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='weight_history' AND COLUMN_NAME='height_cm') = 0,
    'ALTER TABLE weight_history ADD COLUMN height_cm DECIMAL(6,2) NULL AFTER weight', 'SELECT 1');
PREPARE weight_height_stmt FROM @weight_height_sql; EXECUTE weight_height_stmt; DEALLOCATE PREPARE weight_height_stmt;
SET @weight_bmi_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='weight_history' AND COLUMN_NAME='bmi') = 0,
    'ALTER TABLE weight_history ADD COLUMN bmi DECIMAL(5,2) NULL AFTER height_cm', 'SELECT 1');
PREPARE weight_bmi_stmt FROM @weight_bmi_sql; EXECUTE weight_bmi_stmt; DEALLOCATE PREPARE weight_bmi_stmt;

-- Weekly planner entries are scheduled separately from consumed meals.
CREATE TABLE IF NOT EXISTS meal_plans (
    plan_id INT AUTO_INCREMENT PRIMARY KEY,
    plan_date DATE NOT NULL,
    meal_type VARCHAR(20) NOT NULL,
    scheduled_time TIME NOT NULL,
    UNIQUE KEY uq_meal_plan_date_type (plan_date, meal_type)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS meal_plan_items (
    plan_item_id INT AUTO_INCREMENT PRIMARY KEY,
    plan_id INT NOT NULL,
    food_id INT NOT NULL,
    quantity DECIMAL(8, 2) NOT NULL,
    CONSTRAINT fk_meal_plan_items_plan FOREIGN KEY (plan_id)
        REFERENCES meal_plans(plan_id) ON DELETE CASCADE,
    CONSTRAINT fk_meal_plan_items_food FOREIGN KEY (food_id)
        REFERENCES food_items(food_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS water_intake (
    water_id INT AUTO_INCREMENT PRIMARY KEY,
    intake_date DATE NOT NULL,
    amount_ml INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_water_intake_date (intake_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS daily_nutrition_goals (
    goal_id INT AUTO_INCREMENT PRIMARY KEY,
    goal_date DATE NOT NULL UNIQUE,
    calories DECIMAL(8, 2) NOT NULL,
    protein DECIMAL(8, 2) NOT NULL,
    carbs DECIMAL(8, 2) NOT NULL,
    fats DECIMAL(8, 2) NOT NULL,
    water_ml INT NOT NULL
) ENGINE=InnoDB;

INSERT INTO food_items (food_name, serving_unit, default_serving_size, calories, protein, carbohydrates, fats) VALUES
('Rolled Oats', 'grams', 100.00, 389.00, 16.90, 66.30, 6.90),
('Whole Milk', 'ml', 100.00, 61.00, 3.20, 4.80, 3.30),
('Banana', 'grams', 100.00, 89.00, 1.10, 22.80, 0.30),
('Boiled Egg', 'grams', 50.00, 77.00, 6.30, 0.60, 5.30),
('Chicken Breast', 'grams', 100.00, 165.00, 31.00, 0.00, 3.60),
('White Rice', 'grams', 100.00, 130.00, 2.70, 28.20, 0.30),
('Butter','grams', 100.00, 717.00, 0.85, 0.06, 81.11),
('Almonds','grams',200.00,80.0,1.19,0.08,81.11)
ON DUPLICATE KEY UPDATE food_name=food_name;
