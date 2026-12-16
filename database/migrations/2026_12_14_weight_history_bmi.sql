-- NutriTrack BMI history migration. Run against nutritrack_db.
-- Existing weight/date/user_id values are untouched. Since profile height has
-- no effective date, legacy BMI remains unavailable instead of being guessed.
USE nutritrack_db;

SET @weight_height_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='weight_history' AND COLUMN_NAME='height_cm') = 0,
    'ALTER TABLE weight_history ADD COLUMN height_cm DECIMAL(6,2) NULL AFTER weight',
    'SELECT 1');
PREPARE weight_height_stmt FROM @weight_height_sql;
EXECUTE weight_height_stmt;
DEALLOCATE PREPARE weight_height_stmt;

SET @weight_bmi_sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='weight_history' AND COLUMN_NAME='bmi') = 0,
    'ALTER TABLE weight_history ADD COLUMN bmi DECIMAL(5,2) NULL AFTER height_cm',
    'SELECT 1');
PREPARE weight_bmi_stmt FROM @weight_bmi_sql;
EXECUTE weight_bmi_stmt;
DEALLOCATE PREPARE weight_bmi_stmt;
