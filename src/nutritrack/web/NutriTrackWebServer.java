package nutritrack.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import nutritrack.database.DBConnection;
import nutritrack.database.NutritionDAO;
import nutritrack.database.WeightHistoryDAO;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.DailyGoals;
import nutritrack.model.FoodItem;
import nutritrack.model.Nutrition;
import nutritrack.model.WeightHistory;
import nutritrack.service.BMIService;
import nutritrack.service.NutritionService;

/** Loopback-only HTTP entry point. Database access remains in this Java process. */
public final class NutriTrackWebServer {
    private static final Logger LOG = Logger.getLogger(NutriTrackWebServer.class.getName());
    private static final int PORT = Integer.getInteger("nutritrack.web.port", 8765);
    private static final NutritionDAO NUTRITION_DAO = new NutritionDAO();
    private static final WeightHistoryDAO WEIGHT_DAO = new WeightHistoryDAO();
    private static final NutritionService NUTRITION = new NutritionService();
    private static final BMIService BMI = new BMIService();
    private static volatile CurrentUserProvider currentUserProvider;

    private NutriTrackWebServer() { }

    /** Called by the host application's login integration; never accept a user ID from a request. */
    public static void setCurrentUserProvider(CurrentUserProvider provider) {
        currentUserProvider = provider;
    }

    public static void main(String[] args) throws Exception {
        start();
    }

    /** Start from an embedding desktop host after its authenticated-user provider is installed. */
    public static synchronized void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/api/", NutriTrackWebServer::handleApi);
        server.createContext("/", NutriTrackWebServer::servePage);
        // DBConnection supplies one shared connection. Serialize HTTP work to keep JDBC use safe.
        server.setExecutor(Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "nutritrack-web"); thread.setDaemon(false); return thread;
        }));
        server.start();
        System.out.println("NutriTrack Member 3: http://127.0.0.1:" + PORT + "/");
    }

    private static void servePage(HttpExchange x) throws IOException {
        if (!"GET".equals(x.getRequestMethod())) { error(x, 405, "Method not allowed"); return; }
        Path page = Path.of("web", "member3.html");
        if (!Files.isRegularFile(page)) { error(x, 404, "web/member3.html not found; start the server from the project folder."); return; }
        byte[] bytes = Files.readAllBytes(page);
        x.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        x.getResponseHeaders().set("Cache-Control", "no-store");
        x.sendResponseHeaders(200, bytes.length);
        try (var out = x.getResponseBody()) { out.write(bytes); }
    }

    private static void handleApi(HttpExchange x) throws IOException {
        String path = x.getRequestURI().getPath();
        try {
            Map<String, String> q = parameters(x.getRequestURI().getRawQuery());
            if (path.equals("/api/connect") && method(x, "POST")) { connect(x); return; }
            if (path.equals("/api/status") && method(x, "GET")) { status(x); return; }
            if (path.equals("/api/foods") && method(x, "GET")) { foods(x); return; }
            if (path.equals("/api/meals") && method(x, "POST")) { saveMealItem(x); return; }
            if (path.equals("/api/daily") && method(x, "GET")) { daily(x, q); return; }
            if (path.equals("/api/portion") && method(x, "GET")) { portion(x, q); return; }
            if (path.equals("/api/bmi") && method(x, "GET")) { bmi(x, q); return; }
            if (path.equals("/api/goals") && method(x, "GET")) { goals(x); return; }
            if (path.equals("/api/weight-history")) { weights(x, q); return; }
            if (path.startsWith("/api/weight-history/")) { weightById(x, path.substring("/api/weight-history/".length()), q); return; }
            error(x, 404, "Unknown API endpoint");
        } catch (IllegalArgumentException e) {
            error(x, 400, e.getMessage());
        } catch (Unauthenticated e) {
            error(x, 401, e.getMessage());
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Member 3 database request failed: " + path + " (SQLState=" + e.getSQLState() + ", errorCode=" + e.getErrorCode() + ")");
            if (e.getSQLState()!=null && e.getSQLState().startsWith("28")) error(x,401,"MySQL rejected these credentials. Check the username and password.");
            else error(x,503,"MySQL is unavailable or the NutriTrack schema is missing. Check the Java server log.");
        } catch (Exception e) {
            // Keep SQL details (which can include schema/host metadata) in server logs only.
            LOG.log(Level.SEVERE, "Member 3 API request failed: " + path, e);
            error(x, 503, "Database or service unavailable. Check the Java server log.");
        }
    }

    private static boolean method(HttpExchange x, String expected) throws IOException {
        if (expected.equals(x.getRequestMethod())) return true;
        error(x, 405, "Method not allowed"); return false;
    }
    private static void status(HttpExchange x) throws Exception {
        try (Connection c = DBConnection.getConnection(); var s = c.createStatement(); var r = s.executeQuery("SELECT DATABASE()")) {
            r.next(); respond(x, 200, "{\"database\":\"connected\",\"name\":" + json(r.getString(1)) + "}");
        }
    }
    private static void connect(HttpExchange x) throws Exception {
        if (!x.getRemoteAddress().getAddress().isLoopbackAddress()) { error(x,403,"Connection setup is available only from this computer."); return; }
        Map<String,String> form=formBody(x); String user=required(form,"username");
        if(user.length()>128)throw new IllegalArgumentException("Username is too long.");
        // Credentials remain in this Java process memory only; never echo or log them.
        DBConnection.setCredentials(user,form.getOrDefault("password",""));
        try(Connection c=DBConnection.getConnection();var s=c.createStatement();var r=s.executeQuery("SELECT DATABASE()")) {
            r.next(); respond(x,200,"{\"connected\":true,\"database\":"+json(r.getString(1))+"}");
        }
    }
    private static void foods(HttpExchange x) throws Exception {
        // Prove the database is reachable first: FoodDAO's legacy contract returns an empty list on SQL errors.
        try (Connection ignored = DBConnection.getConnection()) { }
        List<FoodItem> rows = findFoods();
        StringBuilder b = new StringBuilder("{\"items\":[");
        for (int i=0;i<rows.size();i++) {
            FoodItem f=rows.get(i); if(i>0)b.append(',');
            b.append("{\"id\":").append(f.getFoodId()).append(",\"name\":").append(json(f.getFoodName()))
             .append(",\"unit\":").append(json(f.getServingUnit())).append(",\"serving\":").append(f.getDefaultServingSize())
             .append(",\"calories\":").append(f.getCalories()).append(",\"protein\":").append(f.getProtein())
             .append(",\"carbs\":").append(f.getCarbohydrates()).append(",\"fats\":").append(f.getFats()).append('}');
        }
        respond(x,200,b.append("]}").toString());
    }
    private static void daily(HttpExchange x, Map<String,String> q) throws Exception {
        LocalDate date = parseDate(q.getOrDefault("date", LocalDate.now().toString()), "date");
        Nutrition n; int mealCount; boolean userScoped; Integer userId = optionalUserId();
        try (Connection c=DBConnection.getConnection()) {
            boolean hasUserId;
            try (ResultSet columns=c.getMetaData().getColumns(c.getCatalog(),null,"meals","user_id")) { hasUserId=columns.next(); }
            userScoped = hasUserId && userId!=null;
            String sql = "SELECT COUNT(DISTINCT m.meal_id),COALESCE(SUM(mi.calculated_calories),0),COALESCE(SUM(mi.calculated_protein),0),COALESCE(SUM(mi.calculated_carbs),0),COALESCE(SUM(mi.calculated_fats),0) FROM meals m LEFT JOIN meal_items mi ON mi.meal_id=m.meal_id WHERE m.meal_date=?" + (userScoped ? " AND m.user_id=?" : "");
            try(PreparedStatement p=c.prepareStatement(sql)) { p.setDate(1,Date.valueOf(date)); if(userScoped)p.setInt(2,userId); try(ResultSet r=p.executeQuery()){r.next();mealCount=r.getInt(1);n=new Nutrition(r.getDouble(2),r.getDouble(3),r.getDouble(4),r.getDouble(5));} }
        }
        // Existing meal rows have no owner. Never compare an app-wide sum to a personal goal.
        DailyGoals goal=null;
        if (userId != null) {
            goal=NUTRITION_DAO.findGoals(userId);
        }
        boolean hasProgress=userScoped && goal!=null && goal.getCalories()>0;
        double progress=hasProgress?Math.min(100.0,n.getTotalCalories()/goal.getCalories()*100.0):0;
        StringBuilder b = new StringBuilder("{\"date\":").append(json(date.toString()))
            .append(",\"calories\":").append(n.getTotalCalories()).append(",\"protein\":").append(n.getTotalProtein())
            .append(",\"carbs\":").append(n.getTotalCarbs()).append(",\"fats\":").append(n.getTotalFats())
            .append(",\"totalMeals\":").append(mealCount).append(",\"userScoped\":").append(userScoped)
            .append(",\"goalProgressAvailable\":").append(hasProgress).append(",\"goalProgress\":");
        if(hasProgress)b.append(String.format(java.util.Locale.ROOT,"%.2f",progress));else b.append("null");
        b.append(",\"goal\":");
        if(goal==null)b.append("null");else b.append(String.format(java.util.Locale.ROOT,"{\"calories\":%.2f,\"protein\":%.2f,\"carbs\":%.2f,\"fats\":%.2f}",goal.getCalories(),goal.getProtein(),goal.getCarbohydrates(),goal.getFats()));
        b.append('}');
        respond(x,200,b.toString());
    }
    private static void portion(HttpExchange x, Map<String,String> q) throws Exception {
        int id=parseInt(required(q,"id"),"id"); double quantity=parseDouble(required(q,"quantity"),"quantity");
        FoodItem f=findFood(id); if(f==null)throw new IllegalArgumentException("Food item was not found.");
        Nutrition n=NUTRITION.calculate(f,quantity);
        respond(x,200,String.format(java.util.Locale.ROOT,"{\"name\":%s,\"quantity\":%.2f,\"unit\":%s,\"calories\":%.2f,\"protein\":%.2f,\"carbs\":%.2f,\"fats\":%.2f}",json(f.getFoodName()),quantity,json(f.getServingUnit()),n.getTotalCalories(),n.getTotalProtein(),n.getTotalCarbs(),n.getTotalFats()));
    }
    /** Append a DB-calculated food portion to an existing named meal or create that meal. */
    private static void saveMealItem(HttpExchange x) throws Exception {
        Map<String,String> form=formBody(x);
        String name=required(form,"mealName").trim(); if(name.isEmpty()||name.length()>60)throw new IllegalArgumentException("Meal name must contain 1 to 60 characters.");
        int foodId=parseInt(required(form,"foodId"),"foodId");
        double quantity=parseDouble(required(form,"quantity"),"quantity");
        LocalDate date=parseDate(form.getOrDefault("date",LocalDate.now().toString()),"date");
        java.time.LocalTime time;
        try { time=java.time.LocalTime.parse(form.getOrDefault("time",java.time.LocalTime.now().withSecond(0).withNano(0).toString())); }
        catch(RuntimeException e){throw new IllegalArgumentException("Enter meal time in HH:MM format.");}
        FoodItem food=findFood(foodId); if(food==null)throw new IllegalArgumentException("Food item was not found.");
        Nutrition portion=NUTRITION.calculate(food,quantity);
        try(Connection c=DBConnection.getConnection()) {
            boolean previousAutoCommit=c.getAutoCommit(); c.setAutoCommit(false);
            try {
                int mealId=0;
                String find="SELECT meal_id FROM meals WHERE meal_name=? AND meal_date=? AND meal_time=? ORDER BY meal_id DESC LIMIT 1 FOR UPDATE";
                try(PreparedStatement p=c.prepareStatement(find)){p.setString(1,name);p.setDate(2,Date.valueOf(date));p.setTime(3,java.sql.Time.valueOf(time));try(ResultSet r=p.executeQuery()){if(r.next())mealId=r.getInt(1);}}
                if(mealId==0) {
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO meals(meal_name,meal_date,meal_time) VALUES(?,?,?)",java.sql.Statement.RETURN_GENERATED_KEYS)) {
                        p.setString(1,name);p.setDate(2,Date.valueOf(date));p.setTime(3,java.sql.Time.valueOf(time));p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){if(!k.next())throw new SQLException("Meal insert returned no ID.");mealId=k.getInt(1);}
                    }
                }
                try(PreparedStatement p=c.prepareStatement("INSERT INTO meal_items(meal_id,food_id,quantity,calculated_calories,calculated_protein,calculated_carbs,calculated_fats) VALUES(?,?,?,?,?,?,?)")) {
                    p.setInt(1,mealId);p.setInt(2,foodId);p.setDouble(3,quantity);p.setDouble(4,portion.getTotalCalories());p.setDouble(5,portion.getTotalProtein());p.setDouble(6,portion.getTotalCarbs());p.setDouble(7,portion.getTotalFats());p.executeUpdate();
                }
                c.commit();
                respond(x,201,String.format(java.util.Locale.ROOT,"{\"saved\":true,\"mealId\":%d,\"mealName\":%s,\"food\":%s,\"quantity\":%.2f,\"unit\":%s,\"calories\":%.2f,\"protein\":%.2f,\"carbs\":%.2f,\"fats\":%.2f}",mealId,json(name),json(food.getFoodName()),quantity,json(food.getServingUnit()),portion.getTotalCalories(),portion.getTotalProtein(),portion.getTotalCarbs(),portion.getTotalFats()));
            } catch(Exception e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(previousAutoCommit); }
        }
    }
    private static void bmi(HttpExchange x,Map<String,String> q) throws IOException {
        double height=parseDouble(required(q,"height"),"height"),weight=parseDouble(required(q,"weight"),"weight"); int age=parseInt(required(q,"age"),"age");
        double value=BMI.calculate(weight,height); double[] range=BMI.adultReferenceRange(height,age); String description=range==null?"":String.format(java.util.Locale.ROOT,"Approximate BMI reference weight range: %.1f-%.1f kg (informational only).",range[0],range[1]);
        respond(x,String.format(java.util.Locale.ROOT,"{\"bmi\":%.1f,\"explanation\":%s,\"range\":%s}",value,json(BMI.explanation(value,age)),json(description)));
    }
    private static void goals(HttpExchange x) throws Exception {
        int userId=requireUser(); DailyGoals g=NUTRITION_DAO.findGoals(userId);
        if(g==null){respond(x,200,"{\"goal\":null}");return;}
        respond(x,200,String.format(java.util.Locale.ROOT,"{\"goal\":{\"calories\":%.2f,\"protein\":%.2f,\"carbs\":%.2f,\"fats\":%.2f}}",g.getCalories(),g.getProtein(),g.getCarbohydrates(),g.getFats()));
    }
    private static void weights(HttpExchange x,Map<String,String> q) throws Exception {
        int user=requireUser();
        switch(x.getRequestMethod()) {
            case "GET" -> { LocalDate date=q.containsKey("date")&&!q.get("date").isBlank()?parseDate(q.get("date"),"date"):null; respond(x,200,weightList(WEIGHT_DAO.findByUser(user,date))); }
            case "POST" -> { q.putAll(formBody(x)); double kg=parseDouble(required(q,"weight"),"weight"); LocalDate date=parseDate(required(q,"date"),"date"); if(!WEIGHT_DAO.insert(user,kg,date))throw new IllegalStateException("Weight record was not saved."); respond(x,201,"{\"saved\":true}"); }
            default -> error(x,405,"Method not allowed");
        }
    }
    private static void weightById(HttpExchange x,String idText,Map<String,String> q) throws Exception {
        int user=requireUser(), id=parseInt(idText,"record id");
        if("PUT".equals(x.getRequestMethod()))q.putAll(formBody(x));
        if("PUT".equals(x.getRequestMethod())) { if(!WEIGHT_DAO.update(user,id,parseDouble(required(q,"weight"),"weight"),parseDate(required(q,"date"),"date"))) { error(x,404,"Weight record not found."); return; } respond(x,200,"{\"updated\":true}"); }
        else if("DELETE".equals(x.getRequestMethod())) { if(!WEIGHT_DAO.delete(user,id)) { error(x,404,"Weight record not found."); return; } respond(x,200,"{\"deleted\":true}"); }
        else error(x,405,"Method not allowed");
    }
    private static String weightList(List<WeightHistory> rows) {
        StringBuilder b=new StringBuilder("{\"items\":["); for(int i=0;i<rows.size();i++){WeightHistory r=rows.get(i);if(i>0)b.append(',');b.append("{\"id\":").append(r.getWeightId()).append(",\"weight\":").append(r.getWeightKg()).append(",\"date\":").append(json(r.getRecordedDate().toString())).append('}');} return b.append("]}").toString();
    }
    private static List<FoodItem> findFoods() throws SQLException {
        List<FoodItem> rows=new ArrayList<>();
        String sql="SELECT food_id,food_name,serving_unit,default_serving_size,calories,protein,carbohydrates,fats FROM food_items ORDER BY food_name";
        try(Connection c=DBConnection.getConnection();var p=c.prepareStatement(sql);var r=p.executeQuery()) { while(r.next())rows.add(foodRow(r)); }
        return rows;
    }
    private static FoodItem findFood(int id) throws SQLException {
        String sql="SELECT food_id,food_name,serving_unit,default_serving_size,calories,protein,carbohydrates,fats FROM food_items WHERE food_id=?";
        try(Connection c=DBConnection.getConnection();var p=c.prepareStatement(sql)) { p.setInt(1,id);try(var r=p.executeQuery()){return r.next()?foodRow(r):null;} }
    }
    private static FoodItem foodRow(ResultSet r)throws SQLException {return new FoodItem(r.getInt(1),r.getString(2),r.getString(3),r.getDouble(4),r.getDouble(5),r.getDouble(6),r.getDouble(7),r.getDouble(8));}
    private static Integer optionalUserId() { CurrentUserProvider p=currentUserProvider; if(p==null)return null; int id=p.getCurrentUserId(); return id>0?id:null; }
    private static int requireUser() { Integer id=optionalUserId(); if(id==null)throw new Unauthenticated("Sign in through the host application's login to use personal data."); return id; }
    private static LocalDate parseDate(String value,String name){try{return LocalDate.parse(value);}catch(RuntimeException e){throw new IllegalArgumentException("Enter a valid "+name+" in YYYY-MM-DD format.");}}
    private static int parseInt(String value,String name){try{return Integer.parseInt(value);}catch(RuntimeException e){throw new IllegalArgumentException("Enter a valid "+name+".");}}
    private static double parseDouble(String value,String name){try{double d=Double.parseDouble(value);if(!Double.isFinite(d))throw new NumberFormatException();return d;}catch(RuntimeException e){throw new IllegalArgumentException("Enter a valid "+name+".");}}
    private static String required(Map<String,String> q,String name){String v=q.get(name);if(v==null||v.isBlank())throw new IllegalArgumentException("Missing "+name+".");return v;}
    private static Map<String,String> parameters(String raw) throws Exception {Map<String,String> out=new HashMap<>();if(raw==null)return out;for(String part:raw.split("&")){String[] kv=part.split("=",2);out.put(URLDecoder.decode(kv[0],StandardCharsets.UTF_8),kv.length>1?URLDecoder.decode(kv[1],StandardCharsets.UTF_8):"");}return out;}
    private static Map<String,String> formBody(HttpExchange x) throws Exception {byte[] body=x.getRequestBody().readAllBytes();if(body.length>8192)throw new IllegalArgumentException("Request body is too large.");return parameters(new String(body,StandardCharsets.UTF_8));}
    private static String json(String value){if(value==null)return "null";StringBuilder b=new StringBuilder("\"");for(char c:value.toCharArray()){switch(c){case '\\'->b.append("\\\\");case '"'->b.append("\\\"");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<0x20)b.append(String.format("\\u%04x",(int)c));else b.append(c);}}}return b.append('"').toString();}
    private static void respond(HttpExchange x,int code,String body)throws IOException{byte[] bytes=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");x.getResponseHeaders().set("Cache-Control","no-store");x.sendResponseHeaders(code,bytes.length);try(var out=x.getResponseBody()){out.write(bytes);}}
    private static void respond(HttpExchange x,String body)throws IOException{respond(x,200,body);}
    private static void error(HttpExchange x,int code,String message)throws IOException{respond(x,code,"{\"error\":"+json(message==null?"Request failed":message)+"}");}
    private static final class Unauthenticated extends RuntimeException { private Unauthenticated(String message){super(message);} }
}
