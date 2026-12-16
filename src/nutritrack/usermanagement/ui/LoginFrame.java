package nutritrack.usermanagement.ui;

import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.service.AuthService;
import nutritrack.ui.MainFrame;
import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final JTextField email = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22);
    private final AuthService auth = new AuthService();

    public LoginFrame() {
        Theme.install();
        setTitle("NutriTrack | Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(620, 680));
        getContentPane().setBackground(Theme.BG);

        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        card.add(Theme.title("Welcome to NutriTrack"), g);
        g.gridy++;
        JLabel intro = new JLabel("Sign in to manage your nutrition");
        intro.setForeground(Theme.MUTED);
        card.add(intro, g);

        g.gridwidth = 1; g.gridy++; g.gridx = 0;
        card.add(new JLabel("Email address"), g);
        g.gridx = 1; Theme.styleField(email); card.add(email, g);
        g.gridy++; g.gridx = 0; card.add(new JLabel("Password"), g);
        g.gridx = 1; Theme.styleField(password); card.add(password, g);
        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        g.gridy++; g.gridx = 1; card.add(show, g);
        char echo = password.getEchoChar();
        show.addActionListener(e -> password.setEchoChar(show.isSelected() ? (char) 0 : echo));

        JButton login = Theme.button("LOGIN");
        g.gridy++; g.gridx = 0; g.gridwidth = 2; card.add(login, g);
        JButton register = Theme.linkButton("CREATE A NEW ACCOUNT");
        g.gridy++; card.add(register, g);
        wrap.add(card);
        add(wrap, BorderLayout.CENTER);
        login.addActionListener(e -> doLogin());
        password.addActionListener(e -> doLogin());
        register.addActionListener(e -> { new RegisterFrame().setVisible(true); dispose(); });
        Theme.styleTree(this);
        pack();
        setSize(Math.max(getWidth(), 720), Math.max(getHeight(), 760));
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        String address = email.getText().trim();
        char[] pass = password.getPassword();
        if (address.isEmpty() || pass.length == 0) {
            java.util.Arrays.fill(pass, '\0');
            JOptionPane.showMessageDialog(this, "Enter your email and password.", "Sign in", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!address.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            java.util.Arrays.fill(pass, '\0');
            JOptionPane.showMessageDialog(this, "Enter a valid email address.", "Sign in", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            User user = auth.login(address, pass);
            new MainFrame(user).setVisible(true);
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Sign in failed", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not sign in. Check the database connection and try again.", "Sign in failed", JOptionPane.ERROR_MESSAGE);
        } finally {
            password.setText("");
        }
    }
}
