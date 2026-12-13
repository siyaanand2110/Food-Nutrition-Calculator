package nutritrack.usermanagement.ui;

import nutritrack.usermanagement.service.AuthService;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class RegisterFrame extends JFrame {
    private final JTextField name = new JTextField(22), email = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22), confirm = new JPasswordField(22);
    private final AuthService auth = new AuthService();

    public RegisterFrame() {
        Theme.install();
        setTitle("NutriTrack | Create account");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(450, 480));
        setSize(520, 560);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8); g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        card.add(Theme.title("Create your account"), g);
        g.gridy++;
        JLabel note = new JLabel("Your information stays private and secure.");
        note.setForeground(Theme.MUTED); card.add(note, g);
        addRow(card, g, "Full name", name);
        addRow(card, g, "Email address", email);
        addRow(card, g, "Password (8+ characters)", password);
        addRow(card, g, "Confirm password", confirm);
        Theme.styleField(name); Theme.styleField(email); Theme.styleField(password); Theme.styleField(confirm);
        JCheckBox show = new JCheckBox("Show passwords"); show.setOpaque(false);
        g.gridy++; g.gridx = 1; g.gridwidth = 1; card.add(show, g);
        char echo = password.getEchoChar();
        show.addActionListener(e -> { char c = show.isSelected() ? (char) 0 : echo; password.setEchoChar(c); confirm.setEchoChar(c); });
        JButton create = Theme.button("CREATE ACCOUNT");
        g.gridy++; g.gridx = 0; g.gridwidth = 2; card.add(create, g);
        JButton back = Theme.linkButton("Back to sign in");
        g.gridy++; card.add(back, g);
        JPanel wrap = new JPanel(new GridBagLayout()); wrap.setOpaque(false); wrap.add(card);
        add(wrap, BorderLayout.CENTER);
        create.addActionListener(e -> createAccount());
        back.addActionListener(e -> { new LoginFrame().setVisible(true); dispose(); });
        Theme.styleTree(this);
    }

    private void addRow(JPanel panel, GridBagConstraints g, String label, JComponent field) {
        g.gridy++; g.gridwidth = 1; g.gridx = 0; panel.add(new JLabel(label), g);
        g.gridx = 1; panel.add(field, g);
    }

    private void createAccount() {
        char[] p = password.getPassword(), c = confirm.getPassword();
        try {
            if (!Arrays.equals(p, c)) throw new IllegalArgumentException("Passwords do not match.");
            auth.register(name.getText(), email.getText(), p);
            JOptionPane.showMessageDialog(this, "Account created. You can now sign in.", "Registration complete", JOptionPane.INFORMATION_MESSAGE);
            new LoginFrame().setVisible(true); dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Registration failed", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not create your account. Check the database connection and try again.", "Registration failed", JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(p, '\0'); Arrays.fill(c, '\0'); password.setText(""); confirm.setText("");
        }
    }
}
