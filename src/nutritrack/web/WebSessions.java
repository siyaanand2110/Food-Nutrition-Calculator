package nutritrack.web;

import com.sun.net.httpserver.HttpExchange;
import nutritrack.usermanagement.model.User;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory opaque web sessions. Passwords and user data are never stored in the browser. */
public final class WebSessions {
    public static final String COOKIE = "NUTRITRACK_SESSION";
    private static final long NORMAL_TTL = 8 * 60 * 60;
    private static final long REMEMBER_TTL = 30 * 24 * 60 * 60;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();

    private WebSessions() { }

    public static String create(User user, boolean remember) {
        byte[] token = new byte[32];
        RANDOM.nextBytes(token);
        String value = Base64.getUrlEncoder().withoutPadding().encodeToString(token);
        long ttl = remember ? REMEMBER_TTL : NORMAL_TTL;
        SESSIONS.put(value, new Session(user, Instant.now().plusSeconds(ttl).getEpochSecond()));
        return value;
    }

    public static User get(HttpExchange exchange) {
        String cookie = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookie == null) return null;
        for (String part : cookie.split(";")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length != 2 || !COOKIE.equals(pair[0])) continue;
            Session session = SESSIONS.get(pair[1]);
            if (session == null) return null;
            if (session.expiresAt < Instant.now().getEpochSecond()) {
                SESSIONS.remove(pair[1]);
                return null;
            }
            return session.user;
        }
        return null;
    }

    public static void clear(HttpExchange exchange) {
        String cookie = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookie != null) for (String part : cookie.split(";")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && COOKIE.equals(pair[0])) SESSIONS.remove(pair[1]);
        }
        exchange.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
    }

    public static void setCookie(HttpExchange exchange, String token, boolean remember) {
        String value = COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Strict"
                + (remember ? "; Max-Age=" + REMEMBER_TTL : "");
        exchange.getResponseHeaders().add("Set-Cookie", value);
    }

    private static final class Session {
        final User user;
        final long expiresAt;
        Session(User user, long expiresAt) { this.user = user; this.expiresAt = expiresAt; }
    }
}
