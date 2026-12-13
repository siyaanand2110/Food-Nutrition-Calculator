package nutritrack.ui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import nutritrack.model.FoodItem;
import nutritrack.database.DBConnection;
import nutritrack.service.FoodComparisonService;
import nutritrack.utils.UIConstants;

/** Compares two existing foods without introducing a second food catalogue. */
public class FoodComparisonPanel extends JPanel {
    private final FoodComparisonService service=new FoodComparisonService();private final JComboBox<FoodItem> first=new JComboBox<>(),second=new JComboBox<>();
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"Nutrient (per catalog serving)","Food 1","Food 2","Difference (1 − 2)"},0){public boolean isCellEditable(int r,int c){return false;}};
    private final JLabel status=new JLabel(" ");
    public FoodComparisonPanel(){setLayout(new BorderLayout(10,10));setBackground(UIConstants.BACKGROUND_COLOR);setBorder(new EmptyBorder(20,22,20,22));JLabel title=new JLabel("Food Nutrition Comparison");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);add(title,BorderLayout.NORTH);
        JPanel body=new JPanel(new BorderLayout(10,10));body.setOpaque(false);JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT));controls.setBackground(Color.WHITE);controls.add(new JLabel("Food 1"));controls.add(first);controls.add(new JLabel("Food 2"));controls.add(second);JButton compare=new JButton("Compare foods");compare.addActionListener(e->compare());controls.add(compare);body.add(controls,BorderLayout.NORTH);
        JTable table=new JTable(model);table.setRowHeight(26);body.add(new JScrollPane(table),BorderLayout.CENTER);add(body,BorderLayout.CENTER);status.setForeground(UIConstants.TEXT_MUTED);add(status,BorderLayout.SOUTH);load();}
    private void load(){try(java.sql.Connection ignored=DBConnection.getConnection()){List<FoodItem> foods=service.getFoods();for(FoodItem f:foods){first.addItem(f);second.addItem(f);}if(foods.size()<2)status.setText("Add at least two foods to the existing food catalog.");else status.setText("Food values loaded from MySQL.");}catch(Exception ex){status.setText("Food catalog unavailable: "+ex.getMessage());}}
    private void compare(){try{FoodItem a=(FoodItem)first.getSelectedItem(),b=(FoodItem)second.getSelectedItem();double[] d=service.difference(a,b);model.setRowCount(0);Object[][] rows={{"Calories (kcal)",a.getCalories(),b.getCalories(),d[0]},{"Protein (g)",a.getProtein(),b.getProtein(),d[1]},{"Carbohydrates (g)",a.getCarbohydrates(),b.getCarbohydrates(),d[2]},{"Fat (g)",a.getFats(),b.getFats(),d[3]}};for(Object[] r:rows)model.addRow(r);status.setText("Values compare one serving each: "+a.getDefaultServingSize()+" "+a.getServingUnit()+" vs "+b.getDefaultServingSize()+" "+b.getServingUnit()+".");}catch(RuntimeException ex){status.setText(ex.getMessage());}}
}
