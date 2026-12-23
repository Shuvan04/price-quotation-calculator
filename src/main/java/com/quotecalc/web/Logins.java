package com.quotecalc.web;

import com.quotecalc.data.Database;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Remembers browsers by a random cookie and keeps logins in MySQL rather than in memory, so
 * logins and open forms still work after the host has put the app to sleep or restarted it.
 */
final class Logins {
    private static final String COOKIE = "visit";
    private static final int DAYS = 7;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Logins() {}

    /** The value this browser's forms must send back. Gives the browser a cookie if it has none. */
    static String csrf(HttpServletRequest request, HttpServletResponse response) {
        String visit = visit(request);
        return hash("csrf", visit == null ? newVisit(request, response) : visit);
    }

    static boolean active(HttpServletRequest request) throws SQLException {
        String visit = visit(request);
        if (visit == null) return false;
        try (Connection db = Database.open();
             PreparedStatement st = db.prepareStatement("SELECT 1 FROM logins WHERE token_hash = ? AND expires_at > NOW()")) {
            st.setString(1, loginHash(visit));
            try (ResultSet rs = st.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Uses a new cookie, so a value planted before the login is worthless afterwards. */
    static void start(HttpServletRequest request, HttpServletResponse response) throws SQLException {
        end(request);
        try (Connection db = Database.open();
             PreparedStatement st = db.prepareStatement(
                     "INSERT INTO logins (token_hash, expires_at) VALUES (?, NOW() + INTERVAL " + DAYS + " DAY)")) {
            st.setString(1, loginHash(newVisit(request, response)));
            st.executeUpdate();
        }
    }

    /** Also clears out logins that have expired. */
    static void end(HttpServletRequest request) throws SQLException {
        String visit = visit(request);
        try (Connection db = Database.open();
             PreparedStatement st = db.prepareStatement("DELETE FROM logins WHERE token_hash = ? OR expires_at <= NOW()")) {
            st.setString(1, visit == null ? "" : loginHash(visit));
            st.executeUpdate();
        }
    }

    /** Depends on the password, so changing APP_PASSWORD logs everyone out. */
    private static String loginHash(String visit) {
        return hash("login:" + LoginFilter.PASSWORD, visit);
    }

    private static String visit(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookie.getName().equals(COOKIE) && !cookie.getValue().isEmpty()) return cookie.getValue();
            }
        }
        return null;
    }

    private static String newVisit(HttpServletRequest request, HttpServletResponse response) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String visit = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Cookie cookie = new Cookie(COOKIE, visit);
        cookie.setPath(request.getContextPath() + "/");
        cookie.setMaxAge(DAYS * 24 * 60 * 60);
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        response.addCookie(cookie);
        return visit;
    }

    private static String hash(String key, String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
