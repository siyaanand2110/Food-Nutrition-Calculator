package nutritrack.ui;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.WeightHistory;
import nutritrack.service.WeightTrackingService;
import nutritrack.utils.UIConstants;

/** User-specific weight history UI backed by MySQL. */
public class WeightHistoryPanel extends JPanel {
    private final CurrentUserProvider user;
    private final WeightTrackingService service = new WeightTrackingService();
    private final JTextField weight = new JTextField("",8), date = new JTextField(LocalDate.now().toString(),10), filterDate = new JTextField("",10);
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID","Date","Weight (kg)"},0) { public boolean isCellEditable(int r,int c){return false;} };
    private final JTable table = new JTable(model);
    public WeightHistoryPanel(CurrentUserProvider user) {
        this.user=user; setLayout(new BorderLayout(12,12)); setBackground(UIConstants.BACKGROUND_COLOR); setBorder(new EmptyBorder(18,20,18,20));
        JLabel title=new JLabel("Weight History");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);
        JPanel top=new JPanel(new FlowLayout(FlowLayout.LEFT));top.setOpaque(false);top.add(new JLabel("Weight (kg)"));top.add(weight);top.add(new JLabel("Date (YYYY-MM-DD)"));top.add(date);
        JButton add=new JButton("Add record"),update=new JButton("Update selected"),delete=new JButton("Delete selected"),refresh=new JButton("Refresh");
        add.addActionListener(e->save(false));update.addActionListener(e->save(true));delete.addActionListener(e->delete());refresh.addActionListener(e->load());
        top.add(add);top.add(update);top.add(delete);top.add(new JLabel("Filter date"));top.add(filterDate);top.add(refresh);
        JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);header.add(title,BorderLayout.NORTH);header.add(top,BorderLayout.CENTER);add(header,BorderLayout.NORTH);
        table.setRowHeight(25);add(new JScrollPane(table),BorderLayout.CENTER);status.setForeground(UIConstants.TEXT_MUTED);add(status,BorderLayout.SOUTH);load();
        table.getSelectionModel().addListSelectionListener(e -> { if(!e.getValueIsAdjusting() && table.getSelectedRow()>=0) { int row=table.getSelectedRow(); weight.setText(String.valueOf(model.getValueAt(row,2))); date.setText(String.valueOf(model.getValueAt(row,1))); } });
    }
    private int userId(){if(user==null)throw new IllegalStateException("Member 1 login integration is not connected; no user ID is available.");int id=user.getCurrentUserId();if(id<=0)throw new IllegalStateException("The login module did not provide a valid user ID.");return id;}
    private void load(){try{LocalDate filter=filterDate.getText().trim().isEmpty()?null:LocalDate.parse(filterDate.getText().trim());List<WeightHistory> rows=service.getHistory(userId(),filter);model.setRowCount(0);for(WeightHistory r:rows)model.addRow(new Object[]{r.getWeightId(),r.getRecordedDate(),r.getWeightKg()});status.setText(rows.size()+" record(s) loaded from MySQL.");}
        catch(RuntimeException ex){model.setRowCount(0);status.setText(ex.getMessage());}}
    private void save(boolean update){try{double kg=Double.parseDouble(weight.getText().trim());LocalDate d=LocalDate.parse(date.getText().trim());int id=selectedId();boolean ok=update?service.update(userId(),id,kg,d):service.add(userId(),kg,d);if(!ok)throw new IllegalStateException("No record was changed.");load();}
        catch(NumberFormatException|DateTimeParseException ex){showError("Enter a valid weight and date (YYYY-MM-DD).");}catch(RuntimeException ex){showError(ex.getMessage());}}
    private int selectedId(){int row=table.getSelectedRow();if(row<0)throw new IllegalArgumentException("Select a history row first.");return ((Number)model.getValueAt(row,0)).intValue();}
    private void delete(){try{int id=selectedId();int choice=JOptionPane.showConfirmDialog(this,"Delete the selected weight record?","Confirm deletion",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);if(choice!=JOptionPane.YES_OPTION)return;if(service.delete(userId(),id))load();else showError("No record was deleted.");}catch(RuntimeException ex){showError(ex.getMessage());}}
    private void showError(String message){JOptionPane.showMessageDialog(this,message,"Weight history",JOptionPane.WARNING_MESSAGE);}
}
