package com.quotecalc.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet({"/login", "/logout"})
public class LoginServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            if (request.getServletPath().equals("/logout")) {
                Logins.end(request);
                response.sendRedirect(request.getContextPath() + "/login");
            } else if (LoginFilter.matches(request.getParameter("user"), request.getParameter("password"))) {
                Logins.start(request, response);
                response.sendRedirect(request.getContextPath() + "/quotes");
            } else {
                response.setStatus(401);
                request.setAttribute("error", "Wrong user name or password");
                doGet(request, response);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
