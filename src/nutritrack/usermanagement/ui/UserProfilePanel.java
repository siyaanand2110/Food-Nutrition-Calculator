package nutritrack.usermanagement.ui;

import nutritrack.usermanagement.dao.UserDAO;
import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.service.AuthService;
import javax.swing.*;
import java.awt.*;

public class UserProfilePanel extends JPanel {
    private final User user;
    private final JTextField name = new JTextField(24), email = new JTextField(24);
    private final JTextField age = new JTextField(12), height = new JTextField(12);
    private final JTextField weight = new JTextField(12), phone = new JTextField(18);
    private final JPasswordField currentPassword = new JPasswordField(18);
    private final JPasswordField newPassword = new JPasswordField(18);
    private final JPasswordField confirmPassword = new JPasswordField(18);
    private final JComboBox<String> preference = new JComboBox<>(new String[]{
            "Not specified", "Vegetarian", "Non-vegetarian", "Vegan", "Eggetarian"});

    public UserProfilePanel(User user) {
        Theme.install();
        this.user = user;
        setBackground(Theme.BG); setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));
        add(Theme.title("My Profile"), BorderLayout.NORTH);

        JPanel form = Theme.card(); form.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 10, 10, 10); g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1; g.anchor = GridBagConstraints.WEST;
        int row = 0;
        addField(form, g, row++, "Full name", name);
        addField(form, g, row++, "Email address", email);
        addField(form, g, row++, "Age (years)", age);
        addField(form, g, row++, "Height (cm)", height);
        addField(form, g, row++, "Current weight (kg)", weight);
        addField(form, g, row++, "Phone number", phone);
        addField(form, g, row++, "Dietary preference", preference);
        email.setEditable(false); email.setBackground(Theme.SECONDARY_BACKGROUND);
        JButton save = Theme.button("SAVE PROFILE");
        g.gridx = 1; g.gridy = row; g.anchor = GridBagConstraints.EAST; form.add(save, g);

        JPanel passwordForm = Theme.card(); passwordForm.setLayout(new GridBagLayout());
        GridBagConstraints pg = new GridBagConstraints();
        pg.insets = new Insets(9, 10, 9, 10); pg.fill = GridBagConstraints.HORIZONTAL;
        pg.gridx = 0; pg.gridy = 0; pg.gridwidth = 2;
        passwordForm.add(Theme.sectionTitle("Change password"), pg);
        addPasswordField(passwordForm, pg, 1, "Current password", currentPassword);
        addPasswordField(passwordForm, pg, 2, "New password (8+ characters)", newPassword);
        addPasswordField(passwordForm, pg, 3, "Confirm new password", confirmPassword);
        JButton changePassword = Theme.button("CHANGE PASSWORD");
        pg.gridx = 1; pg.gridy = 4; pg.gridwidth = 1; pg.anchor = GridBagConstraints.EAST;
        passwordForm.add(changePassword, pg);

        JPanel wrapper = new JPanel(); wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.add(form); wrapper.add(Box.createVerticalStrut(16)); wrapper.add(passwordForm);
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 12));
        JScrollPane scroll = new JScrollPane(wrapper); scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BG); add(scroll, BorderLayout.CENTER);
        save.addActionListener(e -> save());
        changePassword.addActionListener(e -> changePassword());
        refreshProfile();
        Theme.styleTree(this);
    }

    private void addField(JPanel panel, GridBagConstraints g, int row, String label, JComponent field) {
        JLabel caption = new JLabel(label); caption.setForeground(Theme.DARK);
        g.gridx = 0; g.gridy = row; g.weightx = 0.35; panel.add(caption, g);
        g.gridx = 1; g.weightx = 0.65;
        if (!(field instanceof JComboBox<?>)) Theme.styleField(field);
        panel.add(field, g);
    }

    private void addPasswordField(JPanel panel, GridBagConstraints g, int row, String label, JPasswordField field) {
        JLabel caption = new JLabel(label); caption.setForeground(Theme.DARK);
        g.gridx = 0; g.gridy = row; g.gridwidth = 1; g.weightx = 0.35; panel.add(caption, g);
        g.gridx = 1; g.weightx = 0.65; Theme.styleField(field); panel.add(field, g);
    }

    public void refreshProfile() {
        try {
            Object[] d = new UserDAO().getProfile(user.getUserId());
            if (d == null) throw new IllegalStateException("The user profile could not be found.");
            name.setText(value(d[0])); email.setText(value(d[1]));
            age.setText(value(d[2])); height.setText(value(d[3])); weight.setText(value(d[4]));
            phone.setText(value(d[6]));
            preference.setSelectedItem(d[5] == null ? "Not specified" : d[5].toString());
        } catch (Exception ex) { showError("Could not load your profile. Check the database connection and try again."); }
    }

    private String value(Object value) { return value == null ? "" : value.toString(); }

    private void save() {
        try {
            String fullName = name.getText().trim();
            if (fullName.length() < 2 || fullName.length() > 100)
                throw new IllegalArgumentException("Enter a full name between 2 and 100 characters.");
            Integer a = parseInteger(age.getText(), "Age");
            Double h = parseDecimal(height.getText(), "Height");
            Double w = parseDecimal(weight.getText(), "Weight");
            if (a != null && (a < 1 || a > 120)) throw new IllegalArgumentException("Age must be between 1 and 120 years.");
            if (h != null && (h < 50 || h > 250)) throw new IllegalArgumentException("Height must be between 50 and 250 cm.");
            if (w != null && (w < 10 || w > 500)) throw new IllegalArgumentException("Weight must be between 10 and 500 kg.");
            String cleanPhone = phone.getText().trim();
            long phoneDigits = cleanPhone.chars().filter(Character::isDigit).count();
            if (!cleanPhone.isEmpty() && (!cleanPhone.matches("[+0-9() .-]{7,20}")
                    || phoneDigits < 7 || phoneDigits > 15))
                throw new IllegalArgumentException("Enter a valid phone number with 7 to 20 characters.");
            String pref = "Not specified".equals(preference.getSelectedItem()) ? null : (String) preference.getSelectedItem();
            new UserDAO().updateProfile(user.getUserId(), fullName, a, h, w, pref, cleanPhone.isEmpty() ? null : cleanPhone);
            user.setFullName(fullName);
            JOptionPane.showMessageDialog(this, "Profile saved.", "My Profile", JOptionPane.INFORMATION_MESSAGE);
            firePropertyChange("profileUpdated", false, true);
            refreshProfile();
        } catch (IllegalArgumentException ex) { showError(ex.getMessage()); }
        catch (Exception ex) { showError("Could not save your profile. Check the database connection and try again."); }
    }

    private void changePassword() {
        char[] current = currentPassword.getPassword();
        char[] updated = newPassword.getPassword();
        char[] confirmation = confirmPassword.getPassword();
        try {
            new AuthService().changePassword(user.getUserId(), current, updated, confirmation);
            JOptionPane.showMessageDialog(this, "Password changed successfully.", "My Profile", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) { showError(ex.getMessage()); }
        catch (Exception ex) { showError("Could not change the password. Check the database connection and try again."); }
        finally {
            java.util.Arrays.fill(current, '\0'); java.util.Arrays.fill(updated, '\0');
            java.util.Arrays.fill(confirmation, '\0');
            currentPassword.setText(""); newPassword.setText(""); confirmPassword.setText("");
        }
    }

    private Integer parseInteger(String text, String label) {
        if (text.isBlank()) return null;
        try { return Integer.valueOf(text.trim()); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException(label + " must be a whole number."); }
    }

    private Double parseDecimal(String text, String label) {
        if (text.isBlank()) return null;
        try {
            double result = Double.parseDouble(text.trim());
            if (!Double.isFinite(result)) throw new NumberFormatException();
            return result;
        } catch (NumberFormatException ex) { throw new IllegalArgumentException(label + " must be a valid number."); }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "My Profile", JOptionPane.ERROR_MESSAGE);
    }
}
