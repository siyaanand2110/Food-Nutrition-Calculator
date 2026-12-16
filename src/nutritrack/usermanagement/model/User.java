package nutritrack.usermanagement.model;

import nutritrack.integration.CurrentUserProvider;
import java.time.LocalDateTime;

public class User implements CurrentUserProvider {
    private final int userId;
    private String fullName;
    private String email;
    private String role;
    private boolean active;
    private final LocalDateTime createdAt;

    public User(int userId, String fullName, String email, String role, boolean active, LocalDateTime createdAt) {
        this.userId = userId; this.fullName = fullName; this.email = email;
        this.role = role; this.active = active; this.createdAt = createdAt;
    }
    public int getUserId() { return userId; }
    @Override public int getCurrentUserId() { return userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
