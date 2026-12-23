package com.quotecalc.web;

import com.quotecalc.data.CatalogDao;
import com.quotecalc.data.Database;
import com.quotecalc.data.Quote;
import com.quotecalc.data.QuoteDao;
import com.quotecalc.data.QuoteService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;

@WebServlet("/quotes")
public class QuoteServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection db = Database.open()) {
            String id = request.getParameter("id");
            if (id != null) {
                request.setAttribute("quote", new QuoteDao(db).find(Long.parseLong(id)).orElseThrow());
            }
            show(db, request, response);
        } catch (NumberFormatException | NoSuchElementException e) {
            response.sendError(404, "No such quote");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try (Connection db = Database.open()) {
            try {
                Quote quote = QuoteService.price(db,
                        Integer.parseInt(request.getParameter("productId")),
                        Integer.parseInt(request.getParameter("customerId")),
                        Integer.parseInt(request.getParameter("quantity")));
                Quote saved = new QuoteDao(db).save(quote);
                // Redirect so that a page reload does not save the quote twice.
                response.sendRedirect(request.getContextPath() + "/quotes?id=" + saved.id());
            } catch (IllegalArgumentException | NoSuchElementException e) {
                response.setStatus(400);
                request.setAttribute("error", e instanceof NumberFormatException
                        ? "Enter a whole number for quantity" : e.getMessage());
                show(db, request, response);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void show(Connection db, HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        CatalogDao catalog = new CatalogDao(db);
        request.setAttribute("products", catalog.products());
        request.setAttribute("customers", catalog.customers());
        request.setAttribute("quantityRules", catalog.quantityRules());
        request.setAttribute("recent", new QuoteDao(db).recent(10));
        request.getRequestDispatcher("/WEB-INF/views/quotes.jsp").forward(request, response);
    }
}
