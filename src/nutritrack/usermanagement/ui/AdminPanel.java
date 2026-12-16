package nutritrack.usermanagement.ui;

import nutritrack.usermanagement.dao.UserDAO;
import nutritrack.usermanagement.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class AdminPanel extends JPanel {
    private final int signedInUserId;
    private final DefaultTableModel model=new DefaultTableModel(new String[]{"ID","Name","Email","Role","Active","Created"},0){
        public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable table=new JTable(model);
    public AdminPanel(){ this(null); }
    public AdminPanel(User signedInUser){
        Theme.install();
        this.signedInUserId = signedInUser == null ? -1 : signedInUser.getUserId();
        setBackground(Theme.BG);setLayout(new BorderLayout(12,12));setBorder(BorderFactory.createEmptyBorder(20,20,20,20));
        add(Theme.title("Account Management"),BorderLayout.NORTH);
        table.setRowHeight(26);add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT));actions.setOpaque(false);
        JButton refresh=Theme.button("REFRESH"),role=Theme.button("TOGGLE ROLE"),active=Theme.button("TOGGLE ACTIVE");
        actions.add(refresh);actions.add(role);actions.add(active);add(actions,BorderLayout.SOUTH);
        refresh.addActionListener(e->load());
        role.addActionListener(e->change(true));active.addActionListener(e->change(false));
        load();
        Theme.styleTree(this);
    }
    private void load(){
        try{model.setRowCount(0);List<User> users=new UserDAO().getAllUsers();
            for(User u:users)model.addRow(new Object[]{u.getUserId(),u.getFullName(),u.getEmail(),u.getRole(),u.isActive(),u.getCreatedAt()});
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Admin",JOptionPane.ERROR_MESSAGE);}
    }
    private void change(boolean changeRole){
        int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Select a user first.");return;}
        int id=((Number)model.getValueAt(row,0)).intValue();String oldRole=String.valueOf(model.getValueAt(row,3));
        boolean oldActive=Boolean.parseBoolean(String.valueOf(model.getValueAt(row,4)));
        if (id == signedInUserId && changeRole && "ADMIN".equals(oldRole)) {
            JOptionPane.showMessageDialog(this, "You cannot remove your own administrator access while signed in.", "Admin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (id == signedInUserId && !changeRole && oldActive) {
            JOptionPane.showMessageDialog(this, "You cannot deactivate your own account while signed in.", "Admin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String action = changeRole ? "change this user's role" : (oldActive ? "deactivate this account" : "activate this account");
        int confirmation = JOptionPane.showConfirmDialog(this, "Are you sure you want to " + action + "?",
                "Confirm account change", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) return;
        try{new UserDAO().updateUserAccess(id,changeRole?(oldRole.equals("ADMIN")?"STUDENT":"ADMIN"):oldRole,
                changeRole?oldActive:!oldActive);load();}
        catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Admin",JOptionPane.ERROR_MESSAGE);}
    }
}
