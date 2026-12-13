package nutritrack.integration;

/**
 * Adapter point for Member 1's login module. Implement this with the authenticated
 * user's database ID before enabling user-owned goals or weight history.
 */
public interface CurrentUserProvider {
    int getCurrentUserId();
}
