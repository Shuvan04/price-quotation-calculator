package com.quotecalc.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.quotecalc.data.Database;
import com.quotecalc.data.Quote;
import com.quotecalc.data.QuoteDao;
import com.quotecalc.data.QuoteService;
import com.quotecalc.sales.MarginReport;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * GET  /api/quote?productId=&customerId=&quantity=   price without saving
 * POST /api/quotes                                   price and save
 * GET  /api/quotes/{id}                              read a saved quote
 * GET  /api/margins                                  profit by product and customer
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {
    private static final ObjectMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .build();

    private record QuoteRequest(int productId, int customerId, int quantity) {}

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = String.valueOf(request.getPathInfo());
        try (Connection db = Database.open()) {
            if (path.equals("/quote")) {
                send(response, 200, QuoteService.price(db, number(request, "productId"),
                        number(request, "customerId"), number(request, "quantity")));
            } else if (path.matches("/quotes/\\d{1,18}")) {
                long id = Long.parseLong(path.substring("/quotes/".length()));
                send(response, 200, new QuoteDao(db).find(id)
                        .orElseThrow(() -> new NoSuchElementException("No quote with id " + id)));
            } else if (path.equals("/margins")) {
                send(response, 200, Map.of("byProduct", MarginReport.byProduct(db),
                        "byCustomer", MarginReport.byCustomer(db)));
            } else {
                error(response, 404, "Unknown endpoint");
            }
        } catch (IllegalArgumentException e) {
            error(response, 400, e.getMessage());
        } catch (NoSuchElementException e) {
            error(response, 404, e.getMessage());
        } catch (SQLException e) {
            fail(response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/quotes".equals(request.getPathInfo())) {
            error(response, 404, "Unknown endpoint");
            return;
        }
        // Requiring JSON stops other websites from posting here with a plain HTML form.
        String type = request.getContentType();
        if (type == null || !type.startsWith("application/json")) {
            error(response, 415, "Send application/json");
            return;
        }
        try (Connection db = Database.open()) {
            QuoteRequest body = JSON.readValue(request.getInputStream(), QuoteRequest.class);
            if (body == null) throw new IllegalArgumentException("Body is empty");
            Quote saved = new QuoteDao(db).save(
                    QuoteService.price(db, body.productId(), body.customerId(), body.quantity()));
            response.setHeader("Location", request.getContextPath() + "/api/quotes/" + saved.id());
            send(response, 201, saved);
        } catch (JsonProcessingException e) {
            error(response, 400, "Body must be JSON with whole numbers productId, customerId and quantity");
        } catch (IllegalArgumentException e) {
            error(response, 400, e.getMessage());
        } catch (NoSuchElementException e) {
            error(response, 404, e.getMessage());
        } catch (SQLException e) {
            fail(response, e);
        }
    }

    private static int number(HttpServletRequest request, String name) {
        try {
            return Integer.parseInt(request.getParameter(name));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a whole number");
        }
    }

    private void fail(HttpServletResponse response, SQLException e) throws IOException {
        log("Database error", e);
        error(response, 500, "Database error");
    }

    private static void error(HttpServletResponse response, int status, String message) throws IOException {
        send(response, status, Map.of("error", message));
    }

    private static void send(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JSON.writeValue(response.getOutputStream(), body);
    }
}
