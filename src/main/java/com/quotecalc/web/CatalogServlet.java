package com.quotecalc.web;

import com.quotecalc.data.CatalogDao;
import com.quotecalc.data.Database;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/** Lists and adds products and customers. */
@WebServlet("/catalog")
public class CatalogServlet extends HttpServlet {
    private static final BigDecimal MAX_PRICE = new BigDecimal("10000000");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection db = Database.open()) {
            show(db, request, response);
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection db = Database.open()) {
            try {
                CatalogDao catalog = new CatalogDao(db);
                String name = request.getParameter("name");
                if (name == null || name.isBlank() || name.strip().length() > 100) {
                    throw new IllegalArgumentException("Name must be 1 to 100 characters");
                }
                if ("product".equals(request.getParameter("kind"))) {
                    BigDecimal price = price(request.getParameter("unitPrice"));
                    BigDecimal cost = price(request.getParameter("costPrice"));
                    if (price.signum() == 0) throw new IllegalArgumentException("Unit price must be above 0");
                    catalog.addProduct(name.strip(), price, cost);
                } else {
                    String type = request.getParameter("type");
                    if (!"RETAIL".equals(type) && !"DEALER".equals(type)) {
                        throw new IllegalArgumentException("Choose a customer type");
                    }
                    catalog.addCustomer(name.strip(), type);
                }
                request.getSession().setAttribute("flash", "Added " + name.strip());
                response.sendRedirect(request.getContextPath() + "/catalog");
            } catch (IllegalArgumentException e) {
                fail(db, request, response, e instanceof NumberFormatException
                        ? "Enter prices as numbers" : e.getMessage());
            } catch (SQLIntegrityConstraintViolationException e) {
                fail(db, request, response, "That name already exists");
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private static BigDecimal price(String text) {
        BigDecimal value = new BigDecimal(text == null ? "" : text.strip());
        if (value.signum() < 0 || value.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Prices must be between 0 and " + MAX_PRICE);
        }
        if (value.scale() > 2) throw new IllegalArgumentException("Prices can have at most 2 decimals");
        return value;
    }

    private void fail(Connection db, HttpServletRequest request, HttpServletResponse response, String message)
            throws SQLException, ServletException, IOException {
        response.setStatus(400);
        request.setAttribute("error", message);
        show(db, request, response);
    }

    private void show(Connection db, HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        CatalogDao catalog = new CatalogDao(db);
        request.setAttribute("products", catalog.products());
        request.setAttribute("customers", catalog.customers());
        request.getRequestDispatcher("/WEB-INF/views/catalog.jsp").forward(request, response);
    }
}
