package nutritrack.service;

import nutritrack.database.PlannerDAO.*;
import java.time.*;
import java.util.*;

/** Neutral, explainable catalog comparisons; no prescribed targets or food restrictions. */
public final class PlannerService {
    private PlannerService() {}
    public static boolean validType(String type) {return List.of("Breakfast","Lunch","Dinner","Snacks").contains(type);}
    public static LocalDate monday(LocalDate date) {return date.with(DayOfWeek.MONDAY);}
    public static String focus(Goal goal,Day actual) {
        if(goal==null) return "protein";
        double p=(goal.protein()-actual.protein())/goal.protein();
        double c=(goal.carbs()-actual.carbs())/goal.carbs();
        double f=(goal.fats()-actual.fats())/goal.fats();
        return Math.max(p,Math.max(c,f))<=0?"protein":p>=c&&p>=f?"protein":c>=f?"carbs":"fats";
    }
    public static double nutrient(CatalogFood food,String focus) {
        return switch(focus) {case "protein"->food.protein();case "carbs"->food.carbs();case "fats"->food.fats();default->throw new IllegalArgumentException("Unknown comparison nutrient.");};
    }
    public static List<CatalogFood> recommend(List<CatalogFood> foods,String focus) {
        // Standard catalog serving, with the serving size displayed alongside each result.
        return foods.stream().filter(f->nutrient(f,focus)>0)
            .sorted(Comparator.comparingDouble((CatalogFood f)->nutrient(f,focus)).reversed().thenComparing(CatalogFood::name))
            .limit(5).toList();
    }
    public static List<CatalogFood> alternatives(List<CatalogFood> foods,CatalogFood original,String focus) {
        // Only compare like units at equal quantity; no universal health ranking.
        double density=nutrient(original,focus)/original.serving();
        return foods.stream().filter(f->f.id()!=original.id() && f.unit().equalsIgnoreCase(original.unit()) && nutrient(f,focus)/f.serving()>density)
            .sorted(Comparator.comparingDouble((CatalogFood f)->nutrient(f,focus)/f.serving()).reversed().thenComparing(CatalogFood::name))
            .limit(5).toList();
    }
}
