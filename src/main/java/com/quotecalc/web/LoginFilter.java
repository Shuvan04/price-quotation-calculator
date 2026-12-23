package com.quotecalc.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Set;

/**
 * Requires a login for everything except the login page and static files. Set APP_USER and
 * APP_PASSWORD to turn it on. The Docker image sets LOGIN_REQUIRED, so it never starts without one.
 */
public class LoginFilter extends HttpFilter {
    private static final Set<String> OPEN = Set.of("/login", "/style.css", "/app.js", "/sample-sales.json");
    private static final String PASSWORD = env("APP_PASSWORD");

    @Override
    public void init() throws ServletException {
        if (PASSWORD.isEmpty() && env("LOGIN_REQUIRED").equals("true")) {
            throw new ServletException("Set APP_PASSWORD before putting this app online");
        }
        if (!PASSWORD.isEmpty() && PASSWORD.length() < 12) {
            throw new ServletException("APP_PASSWORD must have at least 12 characters");
        }
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; form-action 'self'; base-uri 'none'; frame-ancestors 'none'");

        boolean signedIn = request.getSession(false) != null && request.getSession().getAttribute("user") != null;
        if (PASSWORD.isEmpty() || signedIn || OPEN.contains(request.getServletPath())) {
            chain.doFilter(request, response);
        } else if (request.getServletPath().equals("/api")) {
            if (basicLogin(request.getHeader("Authorization"))) {
                chain.doFilter(request, response);
            } else {
                response.setStatus(401);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Log in first, or send the user name and password with Basic authentication\"}");
            }
        } else {
            response.sendRedirect(request.getContextPath() + "/login");
        }
    }

    static boolean matches(String user, String password) {
        // Both are always compared, in constant time, so timing reveals nothing.
        return !PASSWORD.isEmpty() & same(user, env("APP_USER").isEmpty() ? "admin" : env("APP_USER")) & same(password, PASSWORD);
    }

    private static boolean basicLogin(String header) {
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) return false;
        try {
            String[] parts = new String(Base64.getDecoder().decode(header.substring(6).strip()), StandardCharsets.UTF_8)
                    .split(":", 2);
            return parts.length == 2 && matches(parts[0], parts[1]);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean same(String given, String expected) {
        return given != null && MessageDigest.isEqual(
                given.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }

    private static String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value;
    }
}
