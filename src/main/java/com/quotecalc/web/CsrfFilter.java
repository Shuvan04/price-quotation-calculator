package com.quotecalc.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.UUID;

/** Rejects form posts that do not carry the token issued to this session. */
@WebFilter(urlPatterns = {"/quotes", "/catalog", "/sales"})
public class CsrfFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        String token = (String) request.getSession().getAttribute("csrf");
        if (token == null) {
            token = UUID.randomUUID().toString();
            request.getSession().setAttribute("csrf", token);
        }
        if ("POST".equals(request.getMethod()) && !token.equals(request.getParameter("csrf"))) {
            response.sendError(403, "Form expired, reload the page and try again");
            return;
        }
        chain.doFilter(request, response);
    }
}
