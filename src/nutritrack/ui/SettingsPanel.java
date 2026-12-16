package nutritrack.ui;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import nutritrack.database.DBConnection;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.UIConstants;

/** Small, working desktop preferences and connection diagnostics. */
public class SettingsPanel extends JPanel {
    private static final String COMPACT_KEY="compactNavigation";
    private static final Path SETTINGS_FILE=Path.of(System.getProperty("user.home"),".nutritrack-settings.properties");
    private final JLabel connectionStatus=new JLabel("Connection status has not been checked.");
    public SettingsPanel(CurrentUserProvider currentUser,java.util.function.Consumer<Boolean> compactChanged){
        setLayout(new BorderLayout());setBackground(UIConstants.BACKGROUND_COLOR);ResponsivePagePanel content=new ResponsivePagePanel();content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));content.setOpaque(false);content.setBorder(new EmptyBorder(26,30,28,30));
        JLabel title=new JLabel("Settings");title.setFont(UIConstants.FONT_TITLE);title.setForeground(UIConstants.PRIMARY_DARK);title.setAlignmentX(LEFT_ALIGNMENT);JLabel subtitle=new JLabel("Manage desktop preferences and check the application connection.");subtitle.setForeground(UIConstants.TEXT_MUTED);subtitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title);content.add(Box.createVerticalStrut(4));content.add(subtitle);content.add(Box.createVerticalStrut(18));
        JPanel appearance=card("Appearance and navigation");JCheckBox compact=new JCheckBox("Use compact sidebar navigation",isCompactPreferred());compact.setOpaque(false);compact.addActionListener(e->{boolean value=compact.isSelected();try{saveCompactPreference(value);compactChanged.accept(value);}catch(IOException ex){compact.setSelected(!value);JOptionPane.showMessageDialog(this,"Could not save the navigation preference: "+ex.getMessage(),"Settings",JOptionPane.ERROR_MESSAGE);}});appearance.add(compact);JLabel theme=new JLabel("Purple and lavender theme · Segoe UI typography");theme.setForeground(UIConstants.TEXT_MUTED);appearance.add(theme);content.add(appearance);content.add(Box.createVerticalStrut(14));
        JPanel account=card("Signed-in account");String identity=currentUser instanceof User u?u.getFullName()+" · "+u.getRole():"Guest session";account.add(new JLabel(identity));account.add(Box.createVerticalStrut(6));account.add(new JLabel("Profile and account controls are available from My Profile."));content.add(account);content.add(Box.createVerticalStrut(14));
        JPanel database=card("Database connection");JButton check=new JButton("Check MySQL connection");check.addActionListener(e->{try(var connection=DBConnection.getConnection()){connectionStatus.setForeground(UIConstants.ACCENT_COLOR);connectionStatus.setText("MySQL connection is available.");}catch(Exception ex){connectionStatus.setForeground(UIConstants.DANGER_COLOR);connectionStatus.setText("Connection failed: "+ex.getMessage());}});database.add(check);database.add(Box.createVerticalStrut(10));database.add(connectionStatus);content.add(database);
        JScrollPane scroll=new JScrollPane(content);scroll.setBorder(null);scroll.getViewport().setBackground(UIConstants.BACKGROUND_COLOR);add(scroll,BorderLayout.CENTER);
    }
    private JPanel card(String name){JPanel p=Theme.card();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBorder(new EmptyBorder(16,18,16,18));JLabel heading=new JLabel(name);heading.setFont(UIConstants.FONT_SUBTITLE);heading.setForeground(UIConstants.PRIMARY_DARK);heading.setAlignmentX(LEFT_ALIGNMENT);p.add(heading);p.add(Box.createVerticalStrut(12));p.setAlignmentX(LEFT_ALIGNMENT);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,260));return p;}
    static boolean isCompactPreferred(){Properties p=new Properties();if(Files.exists(SETTINGS_FILE))try(InputStream in=Files.newInputStream(SETTINGS_FILE)){p.load(in);}catch(IOException ignored){}return Boolean.parseBoolean(p.getProperty(COMPACT_KEY,"false"));}
    private static void saveCompactPreference(boolean value)throws IOException{Properties p=new Properties();if(Files.exists(SETTINGS_FILE))try(InputStream in=Files.newInputStream(SETTINGS_FILE)){p.load(in);}p.setProperty(COMPACT_KEY,Boolean.toString(value));try(OutputStream out=Files.newOutputStream(SETTINGS_FILE)){p.store(out,"NutriTrack desktop preferences");}}
}
