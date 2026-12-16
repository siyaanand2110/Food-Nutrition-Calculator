USE nutritrack_db;

-- 1. Daily Aggregated Nutrition Summary
SELECT 
    m.meal_date,
    COUNT(DISTINCT m.meal_id) AS total_meals,
    COALESCE(SUM(mi.calculated_calories), 0.00) AS total_calories,
    COALESCE(SUM(mi.calculated_protein), 0.00) AS total_protein,
    COALESCE(SUM(mi.calculated_carbs), 0.00) AS total_carbs,
    COALESCE(SUM(mi.calculated_fats), 0.00) AS total_fats
FROM meals m
JOIN meal_items mi ON m.meal_id = mi.meal_id
WHERE m.meal_date = CURRENT_DATE
GROUP BY m.meal_date;

-- 2. 3-Table JOIN for Detailed Breakdown
SELECT 
    m.meal_id, m.meal_name, m.meal_time,
    f.food_name, mi.quantity, f.serving_unit,
    mi.calculated_calories, mi.calculated_protein, mi.calculated_carbs, mi.calculated_fats
FROM meals m
JOIN meal_items mi ON m.meal_id = mi.meal_id
JOIN food_items f ON mi.food_id = f.food_id
ORDER BY m.meal_date DESC, m.meal_time ASC;
-- 3. Weekly meal schedule with item details (Monday start).
SELECT p.plan_date,p.meal_type,p.scheduled_time,f.food_name,i.quantity,f.serving_unit,
       ROUND(i.quantity/f.default_serving_size*f.calories,2) AS planned_calories
FROM meal_plans p
JOIN meal_plan_items i ON i.plan_id=p.plan_id
JOIN food_items f ON f.food_id=i.food_id
WHERE p.plan_date BETWEEN DATE_SUB(CURRENT_DATE, INTERVAL WEEKDAY(CURRENT_DATE) DAY)
    AND DATE_ADD(DATE_SUB(CURRENT_DATE, INTERVAL WEEKDAY(CURRENT_DATE) DAY), INTERVAL 6 DAY)
ORDER BY p.plan_date,p.meal_type,i.plan_item_id;

-- 4. Daily water intake compared with user-entered goal.
SELECT g.goal_date,g.water_ml AS target_ml,COALESCE(SUM(w.amount_ml),0) AS consumed_ml
FROM daily_nutrition_goals g
LEFT JOIN water_intake w ON w.intake_date=g.goal_date
GROUP BY g.goal_date,g.water_ml;
