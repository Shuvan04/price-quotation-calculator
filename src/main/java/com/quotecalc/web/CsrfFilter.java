package com.quotecalc.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Rejects form posts that do not carry the token issued to this browser. */
public class CsrfFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        String token = (String) request.getAttribute("csrf");
        if (token == null) {
            token = Logins.csrf(request, response);
            request.setAttribute("csrf", token);
        }
        // Checked first, because the token cannot be read from a form that is over the limit.
        if (request.getContentLengthLong() > SalesServlet.MAX_UPLOAD) {
            response.sendError(413, "That file is too big. Choose one smaller than 2 MB.");
            return;
        }
        if ("POST".equals(request.getMethod()) && !token.equals(request.getParameter("csrf"))) {
            response.sendError(403, "This form has expired. Go back, reload the page and try again.");
            return;
        }
        chain.doFilter(request, response);
    }
}
