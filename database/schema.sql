CREATE DATABASE IF NOT EXISTS nutritrack_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE nutritrack_db;

CREATE TABLE IF NOT EXISTS food_items (
    food_id INT AUTO_INCREMENT PRIMARY KEY,
    food_name VARCHAR(100) NOT NULL UNIQUE,
    serving_unit VARCHAR(30) NOT NULL DEFAULT 'grams',
    default_serving_size DECIMAL(8, 2) NOT NULL DEFAULT 100.00,
    calories DECIMAL(8, 2) NOT NULL,
    protein DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    carbohydrates DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    fats DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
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

INSERT INTO food_items (food_name, serving_unit, default_serving_size, calories, protein, carbohydrates, fats) VALUES
('Rolled Oats', 'grams', 100.00, 389.00, 16.90, 66.30, 6.90),
('Whole Milk', 'ml', 100.00, 61.00, 3.20, 4.80, 3.30),
('Banana', 'grams', 100.00, 89.00, 1.10, 22.80, 0.30),
('Boiled Egg', 'grams', 50.00, 77.00, 6.30, 0.60, 5.30),
('Chicken Breast', 'grams', 100.00, 165.00, 31.00, 0.00, 3.60),
('White Rice', 'grams', 100.00, 130.00, 2.70, 28.20, 0.30)
ON DUPLICATE KEY UPDATE food_name=food_name;

-- Weekly planner: one scheduled meal slot per date/type, with any number of foods.
CREATE TABLE IF NOT EXISTS meal_plans (
    plan_id INT AUTO_INCREMENT PRIMARY KEY,
    plan_date DATE NOT NULL,
    meal_type ENUM('Breakfast','Lunch','Dinner','Snacks') NOT NULL,
    scheduled_time TIME NOT NULL,
    UNIQUE KEY uq_plan_slot (plan_date, meal_type)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS meal_plan_items (
    plan_item_id INT AUTO_INCREMENT PRIMARY KEY,
    plan_id INT NOT NULL,
    food_id INT NOT NULL,
    quantity DECIMAL(8,2) NOT NULL CHECK (quantity > 0),
    CONSTRAINT fk_plan_slot FOREIGN KEY (plan_id) REFERENCES meal_plans(plan_id) ON DELETE CASCADE,
    CONSTRAINT fk_plan_food FOREIGN KEY (food_id) REFERENCES food_items(food_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS water_intake (
    water_id INT AUTO_INCREMENT PRIMARY KEY,
    intake_date DATE NOT NULL,
    amount_ml INT NOT NULL CHECK (amount_ml > 0),
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_water_date (intake_date)
) ENGINE=InnoDB;

-- User-entered goals, not automatically prescribed nutrition targets.
CREATE TABLE IF NOT EXISTS daily_nutrition_goals (
    goal_date DATE PRIMARY KEY,
    calories DECIMAL(8,2) NOT NULL CHECK (calories > 0),
    protein DECIMAL(8,2) NOT NULL CHECK (protein > 0),
    carbs DECIMAL(8,2) NOT NULL CHECK (carbs > 0),
    fats DECIMAL(8,2) NOT NULL CHECK (fats > 0),
    water_ml INT NOT NULL CHECK (water_ml > 0)
) ENGINE=InnoDB;
