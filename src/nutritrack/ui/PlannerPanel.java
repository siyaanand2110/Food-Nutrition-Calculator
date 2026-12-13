package nutritrack.ui;

import nutritrack.database.PlannerDAO;
import nutritrack.database.PlannerDAO.*;
import nutritrack.service.PlannerService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.*;
import java.util.List;

/** Swing access to the same persisted planner and daily tracker used by the web app. */
public class PlannerPanel extends JPanel {
    private final PlannerDAO dao=new PlannerDAO();
    private final JTextField date=new JTextField(LocalDate.now().toString(),10), time=new JTextField("08:00",5),
        quantity=new JTextField("100",6), tracking=new JTextField(LocalDate.now().toString(),10), amount=new JTextField("",6);
    private final JComboBox<String> type=new JComboBox<>(new String[]{"Breakfast","Lunch","Dinner","Snacks"});
    private final JComboBox<CatalogFood> food=new JComboBox<>(), original=new JComboBox<>();
    private final JComboBox<String> focus=new JComboBox<>(new String[]{"auto","protein","carbs","fats"});
    private final JTextField[] goals={new JTextField(6),new JTextField(6),new JTextField(6),new JTextField(6),new JTextField(6)};
    private final DefaultTableModel plans=model("Item ID","Plan ID","Date","Meal","Time","Food","Quantity","kcal"),
        waters=model("ID","Amount (ml)"), suggestions=model("Food","Serving","kcal","Protein","Carbs","Fats");
    private final JTable planTable=new JTable(plans), waterTable=new JTable(waters);
    private final JLabel actual=new JLabel("Load a date to see logged totals."), message=new JLabel("Select Refresh to load planner data.");
    private List<CatalogFood> catalog=List.of();
    private List<PlanItem> week=List.of();
    private List<CatalogFood> recommended=List.of();
    private final JTable recommendationTable=new JTable(suggestions);

    public PlannerPanel() {
        super(new BorderLayout(8,8));
        JTabbedPane tabs=new JTabbedPane();
        JPanel schedule=new JPanel(new BorderLayout(8,8)), controls=new JPanel(new GridLayout(0,1));
        JPanel dates=row("Date (YYYY-MM-DD)",date,button("Previous week",()->{date.setText(LocalDate.parse(date.getText()).minusWeeks(1).toString());loadWeek();}),
            button("Next week",()->{date.setText(LocalDate.parse(date.getText()).plusWeeks(1).toString());loadWeek();}),button("Refresh",()->{loadCatalog();loadWeek();}));
        controls.add(dates);
        controls.add(row("Meal",type,"Time",time,"Food",food,"Quantity",quantity,button("Add food",()->{
            CatalogFood f=(CatalogFood)food.getSelectedItem();if(f==null)throw new IllegalArgumentException("Select a food.");
            dao.add(LocalDate.parse(date.getText()),(String)type.getSelectedItem(),LocalTime.parse(time.getText()),f.id(),positive(quantity,999999.99));loadWeek();
        })));
        controls.add(row(button("Remove selected food",()->{dao.deleteItem(selected(planTable,plans,0));loadWeek();}),
            button("Reschedule selected meal",()->{dao.reschedule(selected(planTable,plans,1),LocalTime.parse(time.getText()));loadWeek();})));
        schedule.add(controls,BorderLayout.NORTH);schedule.add(new JScrollPane(planTable),BorderLayout.CENTER);
        JPanel daily=new JPanel(new BorderLayout(8,8)), top=new JPanel(new GridLayout(0,1));
        top.add(row("Tracking date",tracking,button("Load date",this::loadDay),"Water (ml)",amount,button("Log water",()->{
            dao.addWater(LocalDate.parse(tracking.getText()),whole(amount,100000));amount.setText("");loadDay();
        }),button("Remove selected water entry",()->{dao.deleteWater(selected(waterTable,waters,0));loadDay();})));
        top.add(row("Energy (kcal)",goals[0],"Protein (g)",goals[1],"Carbs (g)",goals[2],"Fats (g)",goals[3],"Water (ml)",goals[4],
            button("Save personal goals",()->{dao.saveGoal(LocalDate.parse(tracking.getText()),new Goal(positive(goals[0],999999.99),positive(goals[1],999999.99),positive(goals[2],999999.99),positive(goals[3],999999.99),whole(goals[4],100000)));loadDay();})));
        top.add(actual);daily.add(top,BorderLayout.NORTH);daily.add(new JScrollPane(waterTable),BorderLayout.CENTER);
        JPanel rec=new JPanel(new BorderLayout(8,8));rec.add(row("Focus",focus,"Compare with",original,button("Show suggestions",this::loadRecommendations),
            button("Use selected in planner",()->{
                int r=recommendationTable.getSelectedRow();if(r<0)throw new IllegalArgumentException("Select a suggestion.");
                food.setSelectedItem(recommended.get(r));tabs.setSelectedIndex(0);
            })),BorderLayout.NORTH);
        rec.add(new JScrollPane(recommendationTable),BorderLayout.CENTER);
        rec.add(new JLabel("Suggestions compare available nutrients and serving sizes; they do not prescribe a diet."),BorderLayout.SOUTH);
        tabs.addTab("Schedule",schedule);tabs.addTab("Water & Goals",daily);tabs.addTab("Food Suggestions",rec);
        add(tabs,BorderLayout.CENTER);add(message,BorderLayout.SOUTH);
        food.setRenderer(renderer());original.setRenderer(renderer());
        food.addActionListener(e->{CatalogFood f=(CatalogFood)food.getSelectedItem();if(f!=null)quantity.setText(String.valueOf(f.serving()));});
        type.addActionListener(e->selectTime());date.addActionListener(e->selectTime());
        tabs.addChangeListener(e->{if(tabs.getSelectedIndex()==1)run(this::loadDay);else if(tabs.getSelectedIndex()==2)run(()->{loadCatalog();loadRecommendations();});});
    }
    private void selectTime(){
        String t=(String)type.getSelectedItem();
        for(PlanItem p:week) if(p.date().toString().equals(date.getText())&&p.type().equals(t)){time.setText(p.time());return;}
        time.setText(switch(t){case "Lunch"->"13:00";case "Dinner"->"19:00";case "Snacks"->"16:00";default->"08:00";});
    }
    private ListCellRenderer<? super CatalogFood> renderer(){
        return (list,value,index,selected,focus)->{
            JLabel l=new JLabel(value==null?"All catalog foods":value.name()+" ("+value.serving()+" "+value.unit()+")");
            l.setOpaque(true);l.setBackground(selected?list.getSelectionBackground():list.getBackground());l.setForeground(selected?list.getSelectionForeground():list.getForeground());return l;
        };
    }
    public void refresh(){run(()->{loadCatalog();loadWeek();});}
    private void loadCatalog() throws Exception {
        catalog=dao.catalog();food.removeAllItems();original.removeAllItems();original.addItem(null);
        for(CatalogFood f:catalog){food.addItem(f);original.addItem(f);}
    }
    private void loadWeek() throws Exception {
        week=dao.week(PlannerService.monday(LocalDate.parse(date.getText())));plans.setRowCount(0);
        for(PlanItem p:week)plans.addRow(new Object[]{p.id(),p.planId(),p.date(),p.type(),p.time(),p.food(),p.quantity()+" "+p.unit(),String.format("%.2f",p.calories())});
        selectTime();
    }
    private void loadDay() throws Exception {
        LocalDate d=LocalDate.parse(tracking.getText());Goal g=dao.goal(d);Day a=dao.report(d,d).get(0);
        double[] logged={a.calories(),a.protein(),a.carbs(),a.fats(),a.water()};
        String[] target=g==null?new String[]{"","","","",""}:new String[]{""+g.calories(),""+g.protein(),""+g.carbs(),""+g.fats(),""+g.water()};
        for(int i=0;i<5;i++)goals[i].setText(target[i]);
        String[] labels={"Energy","Protein","Carbs","Fats","Water"},units={"kcal","g","g","g","ml"};
        StringBuilder s=new StringBuilder("<html>Logged: ");
        for(int i=0;i<5;i++)s.append(i==0?"":" &nbsp; | &nbsp; ").append(labels[i]).append(": ").append(String.format("%.1f",logged[i])).append(" ").append(units[i]).append(g==null?"":" / "+target[i]);
        actual.setText(s.append("</html>").toString());waters.setRowCount(0);
        for(WaterEntry w:dao.water(d))waters.addRow(new Object[]{w.id(),w.amount()});
    }
    private void loadRecommendations() throws Exception {
        LocalDate d=LocalDate.parse(tracking.getText());String f=(String)focus.getSelectedItem();
        if("auto".equals(f))f=PlannerService.focus(dao.goal(d),dao.report(d,d).get(0));
        CatalogFood base=(CatalogFood)original.getSelectedItem();
        recommended=base==null?PlannerService.recommend(catalog,f):PlannerService.alternatives(catalog,base,f);
        suggestions.setRowCount(0);
        for(CatalogFood c:recommended)suggestions.addRow(new Object[]{c.name(),c.serving()+" "+c.unit(),c.calories(),c.protein(),c.carbs(),c.fats()});
    }
    private static DefaultTableModel model(String... cols){return new DefaultTableModel(cols,0){@Override public boolean isCellEditable(int r,int c){return false;}};}
    private JPanel row(Object... values){JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT));for(Object v:values)p.add(v instanceof Component c?c:new JLabel(v.toString()));return p;}
    private JButton button(String label,Action action){JButton b=new JButton(label);b.addActionListener(e->run(action));return b;}
    private void run(Action a){try{a.run();message.setText("Ready.");}catch(Exception ex){message.setText("Error: "+ex.getMessage());}}
    private static int selected(JTable t,DefaultTableModel m,int col){int i=t.getSelectedRow();if(i<0)throw new IllegalArgumentException("Select a row first.");return (Integer)m.getValueAt(t.convertRowIndexToModel(i),col);}
    private static double positive(JTextField field,double max){double v=Double.parseDouble(field.getText());if(!Double.isFinite(v)||v<.01||v>max)throw new IllegalArgumentException("Enter a positive value within range.");return v;}
    private static int whole(JTextField field,int max){double v=positive(field,max);if(v!=Math.floor(v))throw new IllegalArgumentException("Enter a whole number.");return (int)v;}
    @FunctionalInterface private interface Action {void run() throws Exception;}
}
