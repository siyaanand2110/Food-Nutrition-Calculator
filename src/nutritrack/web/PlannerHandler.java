package nutritrack.web;

import com.sun.net.httpserver.*;
import nutritrack.database.PlannerDAO;
import nutritrack.database.PlannerDAO.*;
import nutritrack.service.PlannerService;
import nutritrack.utils.SimpleJsonParser;
import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Shared API for the planner, water, goals, recommendations and report export. */
public class PlannerHandler implements HttpHandler {
    private final PlannerDAO dao=new PlannerDAO();

    @Override public void handle(HttpExchange e) throws IOException {
        try {
            String path=e.getRequestURI().getPath(), method=e.getRequestMethod();
            Map<String,String> q=query(e);
            Object result;
            if (method.equals("GET")) {
                switch(path) {
                    case "/api/planner/week" -> result=dao.week(PlannerService.monday(date(q.get("date"))));
                    case "/api/planner/catalog" -> result=dao.catalog();
                    case "/api/planner/day" -> {
                        LocalDate d=date(q.get("date"));
                        Map<String,Object> data=new LinkedHashMap<>();
                        data.put("goal",dao.goal(d));data.put("water",dao.water(d));data.put("actual",dao.report(d,d).get(0));
                        result=data;
                    }
                    case "/api/planner/recommendations" -> {
                        LocalDate d=date(q.get("date"));
                        String focus=q.getOrDefault("focus","auto");
                        if(focus.equals("auto")) focus=PlannerService.focus(dao.goal(d),dao.report(d,d).get(0));
                        List<CatalogFood> foods=dao.catalog();
                        List<CatalogFood> items;
                        if(q.containsKey("foodId")) {
                            int id=Integer.parseInt(q.get("foodId"));
                            CatalogFood selected=foods.stream().filter(f->f.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("Food not found."));
                            items=PlannerService.alternatives(foods,selected,focus);
                        } else items=PlannerService.recommend(foods,focus);
                        result=Map.of("focus",focus,"foods",items);
                    }
                    case "/api/planner/report","/api/planner/report.csv" -> {
                        LocalDate start=date(q.get("start")),end=date(q.get("end"));
                        if(end.isBefore(start)||ChronoUnit.DAYS.between(start,end)>365) throw new IllegalArgumentException("Choose a range of at most 366 days.");
                        List<Day> rows=dao.report(start,end);
                        if(path.endsWith(".csv")) {
                            e.getResponseHeaders().set("Content-Disposition","attachment; filename=\"nutrition-"+start+"-"+end+".csv\"");
                            send(e,200,"text/csv; charset=UTF-8",csv(rows));return;
                        }
                        result=rows;
                    }
                    default -> {sendJson(e,404,Map.of("error","Unknown endpoint."));return;}
                }
            } else if(method.equals("POST")) {
                byte[] bytes=e.getRequestBody().readNBytes(16385);
                if(bytes.length>16384) throw new IllegalArgumentException("Request too large.");
                Object parsed=SimpleJsonParser.parse(new String(bytes,StandardCharsets.UTF_8));
                if(!(parsed instanceof Map<?,?> b)) throw new IllegalArgumentException("An object is required.");
                switch(path) {
                    case "/api/planner/items" -> {
                        String type=string(b,"type");
                        if(!PlannerService.validType(type)) throw new IllegalArgumentException("Invalid meal type.");
                        dao.add(date(string(b,"date")),type,LocalTime.parse(string(b,"time")),integer(b,"foodId",Integer.MAX_VALUE),number(b,"quantity",999999.99));
                    }
                    case "/api/planner/time" -> {
                        if(!dao.reschedule(integer(b,"planId",Integer.MAX_VALUE),LocalTime.parse(string(b,"time")))) {sendJson(e,404,Map.of("error","Meal slot not found."));return;}
                    }
                    case "/api/planner/water" -> dao.addWater(date(string(b,"date")),integer(b,"amount",100000));
                    case "/api/planner/goals" -> dao.saveGoal(date(string(b,"date")),new Goal(number(b,"calories",999999.99),number(b,"protein",999999.99),number(b,"carbs",999999.99),number(b,"fats",999999.99),integer(b,"water",100000)));
                    default -> {sendJson(e,404,Map.of("error","Unknown endpoint."));return;}
                }
                result=Map.of("success",true);
            } else if(method.equals("DELETE")) {
                int id=Integer.parseInt(q.getOrDefault("id","0"));
                if(id<=0) throw new IllegalArgumentException("Valid ID required.");
                boolean deleted;
                if(path.equals("/api/planner/items")) deleted=dao.deleteItem(id);
                else if(path.equals("/api/planner/water")) deleted=dao.deleteWater(id);
                else {sendJson(e,404,Map.of("error","Unknown endpoint."));return;}
                if(!deleted) {sendJson(e,404,Map.of("error","Entry not found."));return;}
                result=Map.of("success",true);
            } else {sendJson(e,405,Map.of("error","Method not allowed."));return;}
            sendJson(e,200,result);
        } catch(IllegalArgumentException|DateTimeException ex) {
            sendJson(e,400,Map.of("error",ex.getMessage()==null?"Invalid input.":ex.getMessage()));
        } catch(SQLException ex) {
            System.err.println("Planner database error: "+ex.getMessage());
            sendJson(e,500,Map.of("error","Database operation failed. Check MySQL credentials and run database/schema.sql."));
        }
    }

    private static Map<String,String> query(HttpExchange e) {
        Map<String,String> result=new HashMap<>();
        String raw=e.getRequestURI().getRawQuery();
        if(raw!=null) for(String part:raw.split("&")) {
            String[] pair=part.split("=",2);
            if(pair.length==2) result.put(URLDecoder.decode(pair[0],StandardCharsets.UTF_8),URLDecoder.decode(pair[1],StandardCharsets.UTF_8));
        }
        return result;
    }
    private static LocalDate date(String s) {
        if(s==null||s.isBlank()) throw new IllegalArgumentException("A date is required.");
        LocalDate d=LocalDate.parse(s);
        if(d.getYear()<1000||d.getYear()>9998) throw new IllegalArgumentException("Date is outside supported range.");
        return d;
    }
    private static String string(Map<?,?> b,String k) {
        if(!(b.get(k) instanceof String s)||s.isBlank()) throw new IllegalArgumentException(k+" is required.");
        return s;
    }
    private static double number(Map<?,?> b,String k,double max) {
        if(!(b.get(k) instanceof Number n)||!Double.isFinite(n.doubleValue())||n.doubleValue()<0.01||n.doubleValue()>max)
            throw new IllegalArgumentException(k+" must be a positive number within the supported range.");
        return n.doubleValue();
    }
    private static int integer(Map<?,?> b,String k,int max) {
        double n=number(b,k,max);if(n!=Math.floor(n)) throw new IllegalArgumentException(k+" must be a whole number.");return (int)n;
    }
    public static String csv(List<Day> days) {
        StringBuilder out=new StringBuilder("Date,Meals,Calories (kcal),Protein (g),Carbs (g),Fats (g),Water (ml)\r\n");
        for(Day d:days) out.append(String.format(Locale.US,"%s,%d,%.2f,%.2f,%.2f,%.2f,%d\r\n",d.date(),d.meals(),d.calories(),d.protein(),d.carbs(),d.fats(),d.water()));
        return out.toString();
    }
    private static void sendJson(HttpExchange e,int status,Object data) throws IOException {send(e,status,"application/json; charset=UTF-8",json(data));}
    private static void send(HttpExchange e,int status,String type,String data) throws IOException {
        byte[] bytes=data.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type",type);e.getResponseHeaders().set("Cache-Control","no-store");
        e.sendResponseHeaders(status,bytes.length);try(var out=e.getResponseBody()) {out.write(bytes);}
    }
    /** Serialize only known internal scalar values, maps, lists and DTO records. */
    private static String json(Object value) {
        if(value==null) return "null";
        if(value instanceof Number||value instanceof Boolean) return value.toString();
        if(value instanceof Map<?,?> m) {
            StringJoiner j=new StringJoiner(",","{","}");m.forEach((k,v)->j.add(json(k.toString())+":"+json(v)));return j.toString();
        }
        if(value instanceof Iterable<?> values) {
            StringJoiner j=new StringJoiner(",","[","]");for(Object v:values)j.add(json(v));return j.toString();
        }
        if(value.getClass().isRecord()) {
            Map<String,Object> fields=new LinkedHashMap<>();
            try {for(var c:value.getClass().getRecordComponents()) fields.put(c.getName(),c.getAccessor().invoke(value));}
            catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
            return json(fields);
        }
        StringBuilder s=new StringBuilder("\"");
        for(char c:value.toString().toCharArray()) {
            if(c=='"'||c=='\\') s.append('\\').append(c);
            else if(c<32) s.append(String.format("\\u%04x",(int)c));
            else s.append(c);
        }
        return s.append('"').toString();
    }
}
