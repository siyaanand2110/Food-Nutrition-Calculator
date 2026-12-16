package nutritrack;

import nutritrack.database.PlannerDAO.*;
import nutritrack.service.PlannerService;
import nutritrack.web.PlannerHandler;
import java.time.LocalDate;
import java.util.List;

/** Dependency-free checks of the planner's date, recommendation and CSV business logic. */
public class PlannerVerification {
    public static void main(String[] args) {
        LocalDate sunday=LocalDate.of(2026,12,13);
        check(PlannerService.monday(sunday).equals(LocalDate.of(2026,12,7)),"Monday-based week");
        check(PlannerService.validType("Breakfast")&&PlannerService.validType("Lunch")&&PlannerService.validType("Dinner")&&PlannerService.validType("Snacks")&&!PlannerService.validType("Other"),"Meal types");
        CatalogFood a=new CatalogFood(1,"A","grams",50,90,4,3,2);
        CatalogFood b=new CatalogFood(2,"B","grams",100,150,12,5,3);
        CatalogFood c=new CatalogFood(3,"C","ml",100,100,20,3,1);
        check(PlannerService.recommend(List.of(a,b,c),"protein").get(0).id()==3,"Serving-based recommendation");
        check(PlannerService.alternatives(List.of(a,b,c),a,"protein").equals(List.of(b)),"Equal-unit alternative");
        Day actual=new Day(sunday,2,400,20,50,10,500);
        check(PlannerService.focus(new Goal(1000,40,60,50,1000),actual).equals("fats"),"Goal-based nutrient focus");
        String csv=PlannerHandler.csv(List.of(actual));
        check(csv.contains("Water (ml)")&&csv.contains("2026-12-13,2,400.00,20.00,50.00,10.00,500"),"CSV includes date and water");
        System.out.println("All planner verification checks passed.");
    }
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS: "+name);}
}
