package nutritrack.usermanagement.service;

import nutritrack.usermanagement.model.User;

/** Holds the currently authenticated user for the desktop application. */
public final class UserSession {
    private static volatile User currentUser;

    private UserSession() { }

    public static void start(User user) {
        if (user == null || !user.isActive()) throw new IllegalArgumentException("An active user is required.");
        currentUser = user;
    }

    public static User getCurrentUser() { return currentUser; }

    public static boolean isAdmin() {
        User user = currentUser;
        return user != null && user.isActive() && "ADMIN".equals(user.getRole());
    }

    public static void end() { currentUser = null; }
}
