package nutritrack.usermanagement.service;

import nutritrack.usermanagement.dao.UserDAO;
import nutritrack.usermanagement.model.User;
import nutritrack.usermanagement.security.PasswordUtil;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();

    public void register(String name, String email, char[] password) throws Exception {
        try {
            if (name == null || name.trim().length() < 2 || name.trim().length() > 100)
                throw new IllegalArgumentException("Enter a full name between 2 and 100 characters.");
            if (email == null || !email.trim().matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
                throw new IllegalArgumentException("Enter a valid email address.");
            if (password == null || password.length < 8)
                throw new IllegalArgumentException("Password must contain at least 8 characters.");
            if (userDAO.emailExists(email.trim().toLowerCase()))
                throw new IllegalArgumentException("An account with this email already exists.");
            String salt = PasswordUtil.newSalt();
            String hash = PasswordUtil.hash(password, salt);
            userDAO.createUser(name.trim(), email.trim().toLowerCase(), hash, salt);
        } finally {
            if (password != null) java.util.Arrays.fill(password, '\0');
        }
    }

    public User login(String email, char[] password) throws Exception {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        try {
            if (!cleanEmail.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
                throw new IllegalArgumentException("Enter a valid email address.");
            if (password == null || password.length == 0)
                throw new IllegalArgumentException("Enter your password.");
            String[] data = userDAO.getPasswordData(cleanEmail);
            if (data == null || !PasswordUtil.verify(password, data[0], data[1]))
                throw new IllegalArgumentException("Incorrect email or password.");
            User user = userDAO.authenticate(cleanEmail, data[1]);
            if (user == null) throw new IllegalArgumentException("Incorrect email or password.");
            UserSession.start(user);
            return user;
        } finally {
            if (password != null) java.util.Arrays.fill(password, '\0');
        }
    }

    public void changePassword(int userId, char[] currentPassword, char[] newPassword,
                               char[] confirmation) throws Exception {
        try {
            if (newPassword == null || newPassword.length < 8)
                throw new IllegalArgumentException("New password must contain at least 8 characters.");
            if (!java.util.Arrays.equals(newPassword, confirmation))
                throw new IllegalArgumentException("New passwords do not match.");
            String[] current = userDAO.getPasswordData(userId);
            if (current == null || !PasswordUtil.verify(currentPassword, current[0], current[1]))
                throw new IllegalArgumentException("Current password is incorrect.");
            String salt = PasswordUtil.newSalt();
            userDAO.updatePassword(userId, PasswordUtil.hash(newPassword, salt), salt);
        } finally {
            if (currentPassword != null) java.util.Arrays.fill(currentPassword, '\0');
            if (newPassword != null) java.util.Arrays.fill(newPassword, '\0');
            if (confirmation != null) java.util.Arrays.fill(confirmation, '\0');
        }
    }
}
