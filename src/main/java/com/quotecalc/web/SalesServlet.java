package com.quotecalc.web;

import com.quotecalc.data.Database;
import com.quotecalc.sales.MarginReport;
import com.quotecalc.sales.SaleRow;
import com.quotecalc.sales.SalesImporter;
import com.quotecalc.sales.SalesSources;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Imports sales from CSV or the sales API and shows the margin report. */
@WebServlet("/sales")
@MultipartConfig(maxFileSize = SalesServlet.MAX_UPLOAD, maxRequestSize = SalesServlet.MAX_UPLOAD)
public class SalesServlet extends HttpServlet {
    /** 2 MB for the file, plus room for the other form fields. */
    static final int MAX_UPLOAD = 2_100_000;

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
                request.setAttribute("result", SalesImporter.importRows(db, read(request)));
            } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
                response.setStatus(400);
                request.setAttribute("error", "Import failed: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ServletException(e);
            }
            show(db, request, response);
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private List<SaleRow> read(HttpServletRequest request)
            throws IOException, ServletException, InterruptedException {
        if ("api".equals(request.getParameter("source"))) {
            return SalesSources.fromApi(apiUrl(request));
        }
        Part file = request.getPart("file");
        if (file == null || file.getSize() == 0) throw new IllegalArgumentException("Choose a CSV file");
        try (var reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            return SalesSources.fromCsv(reader);
        }
    }

    /** Set by whoever runs the app, never by the browser. Defaults to the bundled sample feed. */
    private URI apiUrl(HttpServletRequest request) {
        String configured = System.getenv("SALES_API_URL");
        return URI.create(configured != null ? configured
                : "http://127.0.0.1:" + request.getLocalPort() + request.getContextPath() + "/sample-sales.json");
    }

    private void show(Connection db, HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        List<MarginReport.Line> byProduct = MarginReport.byProduct(db);
        request.setAttribute("byProduct", byProduct);
        request.setAttribute("total", MarginReport.total(byProduct));
        request.setAttribute("byCustomer", MarginReport.byCustomer(db));
        request.getRequestDispatcher("/WEB-INF/views/sales.jsp").forward(request, response);
    }
}
