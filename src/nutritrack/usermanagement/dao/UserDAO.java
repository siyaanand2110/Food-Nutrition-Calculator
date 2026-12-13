package nutritrack.usermanagement.dao;

import nutritrack.database.DBConnection;
import nutritrack.usermanagement.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    public void createUser(String name, String email, String hash, String salt) throws Exception {
        String sql = "INSERT INTO users(full_name,email,password_hash,password_salt,role,is_active) VALUES(?,?,?,?, 'STUDENT', TRUE)";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name); ps.setString(2, email); ps.setString(3, hash); ps.setString(4, salt);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not create the user profile.");
                    try (PreparedStatement profile = c.prepareStatement("INSERT INTO user_profiles(user_id) VALUES(?)")) {
                        profile.setInt(1, keys.getInt(1));
                        profile.executeUpdate();
                    }
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }

    public User authenticate(String email, String passwordHash) throws Exception {
        String sql = "SELECT user_id,full_name,email,role,is_active,created_at FROM users WHERE email=? AND password_hash=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email); ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                if (!rs.getBoolean("is_active")) throw new IllegalArgumentException("This account is inactive. Contact the administrator.");
                Timestamp ts = rs.getTimestamp("created_at");
                return new User(rs.getInt("user_id"), rs.getString("full_name"), rs.getString("email"),
                    rs.getString("role"), rs.getBoolean("is_active"), ts == null ? null : ts.toLocalDateTime());
            }
        }
    }

    public String[] getPasswordData(String email) throws Exception {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT password_salt,password_hash FROM users WHERE email=?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new String[]{rs.getString(1), rs.getString(2)} : null;
            }
        }
    }

    public String[] getPasswordData(int userId) throws Exception {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT password_salt,password_hash FROM users WHERE user_id=?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new String[]{rs.getString(1), rs.getString(2)} : null;
            }
        }
    }

    public void updatePassword(int userId, String hash, String salt) throws Exception {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE users SET password_hash=?, password_salt=? WHERE user_id=? AND is_active=TRUE")) {
            ps.setString(1, hash); ps.setString(2, salt); ps.setInt(3, userId);
            if (ps.executeUpdate() != 1) throw new SQLException("Password was not updated. The account may be inactive.");
        }
    }

    public User getById(int id) throws Exception {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT user_id,full_name,email,role,is_active,created_at FROM users WHERE user_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Timestamp ts = rs.getTimestamp("created_at");
                return new User(rs.getInt("user_id"), rs.getString("full_name"), rs.getString("email"),
                    rs.getString("role"), rs.getBoolean("is_active"), ts == null ? null : ts.toLocalDateTime());
            }
        }
    }

    public void updateProfile(int id, String name, Integer age, Double height, Double weight,
                              String preference, String phone) throws Exception {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement u = c.prepareStatement("UPDATE users SET full_name=? WHERE user_id=?");
                 PreparedStatement p = c.prepareStatement(
                    "UPDATE user_profiles SET age=?,height_cm=?,current_weight_kg=?,dietary_preference=?,phone=? WHERE user_id=?")) {
                u.setString(1, name); u.setInt(2, id); u.executeUpdate();
                if (age == null) p.setNull(1, Types.INTEGER); else p.setInt(1, age);
                if (height == null) p.setNull(2, Types.DECIMAL); else p.setDouble(2, height);
                if (weight == null) p.setNull(3, Types.DECIMAL); else p.setDouble(3, weight);
                p.setString(4, preference); p.setString(5, phone); p.setInt(6, id); p.executeUpdate();
                c.commit();
            } catch (Exception e) { c.rollback(); throw e; }
        }
    }

    public boolean emailExists(String email) throws Exception {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE email=?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public Object[] getProfile(int id) throws Exception {
        String sql = "SELECT u.full_name,u.email,p.age,p.height_cm,p.current_weight_kg,p.dietary_preference,p.phone " +
                     "FROM users u LEFT JOIN user_profiles p ON u.user_id=p.user_id WHERE u.user_id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new Object[]{rs.getString(1),rs.getString(2),rs.getObject(3),rs.getObject(4),
                    rs.getObject(5),rs.getString(6),rs.getString(7)};
            }
        }
    }

    public List<User> getAllUsers() throws Exception {
        List<User> users = new ArrayList<>();
        String sql = "SELECT user_id,full_name,email,role,is_active,created_at FROM users ORDER BY user_id";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("created_at");
                users.add(new User(rs.getInt("user_id"),rs.getString("full_name"),rs.getString("email"),
                    rs.getString("role"),rs.getBoolean("is_active"),ts == null ? null : ts.toLocalDateTime()));
            }
        }
        return users;
    }

    public void updateUserAccess(int id, String role, boolean active) throws Exception {
        if (!"STUDENT".equals(role) && !"ADMIN".equals(role)) throw new IllegalArgumentException("Invalid role.");
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!"ADMIN".equals(role) || !active) {
                    try (PreparedStatement count = c.prepareStatement(
                            "SELECT COUNT(*) FROM users WHERE role='ADMIN' AND is_active=TRUE AND user_id<>?")) {
                        count.setInt(1, id);
                        try (ResultSet rs = count.executeQuery()) {
                            if (rs.next() && rs.getInt(1) == 0) {
                                try (PreparedStatement target = c.prepareStatement(
                                        "SELECT role,is_active FROM users WHERE user_id=? FOR UPDATE")) {
                                    target.setInt(1, id);
                                    try (ResultSet targetRow = target.executeQuery()) {
                                        if (targetRow.next() && "ADMIN".equals(targetRow.getString(1)) && targetRow.getBoolean(2))
                                            throw new IllegalArgumentException("The last active administrator cannot be demoted or deactivated.");
                                    }
                                }
                            }
                        }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE users SET role=?,is_active=? WHERE user_id=?")) {
                    ps.setString(1, role); ps.setBoolean(2, active); ps.setInt(3, id);
                    if (ps.executeUpdate() != 1) throw new SQLException("The selected account no longer exists.");
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }
}
