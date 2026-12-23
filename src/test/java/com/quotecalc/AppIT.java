package com.quotecalc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drives the running app against an empty MySQL database. Logs in when APP_PASSWORD is set. */
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class AppIT {
    private static final String APP = System.getProperty("app.url", "http://localhost:8080/quote");
    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    @BeforeEach
    void logIn() throws Exception {
        if (System.getenv("APP_PASSWORD") == null) return;
        String form = "csrf=" + csrf("/login") + "&user=" + System.getenv("APP_USER") + "&password=";
        assertEquals(401, post("/login", "application/x-www-form-urlencoded", form + "wrong").statusCode());
        assertEquals(302, post("/login", "application/x-www-form-urlencoded", form + System.getenv("APP_PASSWORD")).statusCode());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "APP_PASSWORD", matches = ".+")
    void nothingIsVisibleWithoutLoggingIn() throws Exception {
        post("/logout", "application/x-www-form-urlencoded", "csrf=" + csrf("/quotes"));
        for (String page : new String[] {"/", "/quotes", "/catalog", "/sales", "/sales;x=/login"}) {
            HttpResponse<String> response = get(page);
            assertEquals(302, response.statusCode(), page);
            assertTrue(response.headers().firstValue("Location").orElse("").endsWith("/login"), page);
        }
        assertEquals(401, get("/api/margins").statusCode());
        assertEquals(401, send(HttpRequest.newBuilder(URI.create(APP + "/api/margins"))
                .header("Authorization", "Basic " + base64("tester:wrong"))).statusCode());
        assertEquals(200, send(HttpRequest.newBuilder(URI.create(APP + "/api/margins")).header("Authorization",
                "Basic " + base64(System.getenv("APP_USER") + ":" + System.getenv("APP_PASSWORD")))).statusCode());
    }

    private static String base64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String csrf(String page) throws IOException, InterruptedException {
        Matcher token = Pattern.compile("name=\"csrf\" value=\"([^\"]+)\"").matcher(get(page).body());
        assertTrue(token.find());
        return token.group(1);
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(URI.create(APP + path)));
    }

    private HttpResponse<String> post(String path, String type, String body) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(URI.create(APP + path)).header("Content-Type", type)
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    @Test
    void savesAQuoteAndReadsItBack() throws Exception {
        // Seed data: product 1 costs 500, customer 1 is a dealer.
        HttpResponse<String> created = post("/api/quotes", "application/json",
                "{\"productId\":1,\"customerId\":1,\"quantity\":120}");
        assertEquals(201, created.statusCode(), created.body());
        long id = JSON.readTree(created.body()).get("id").asLong();

        JsonNode saved = JSON.readTree(get("/api/quotes/" + id).body());
        assertEquals(51300.0, saved.at("/price/finalPrice").asDouble());
        assertFalse(saved.get("product").has("costPrice"), "quotes must not reveal our cost");

        HttpResponse<String> page = get("/quotes?id=" + id);
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("51,300.00"), page.body());
    }

    @Test
    void apiRejectsBadRequests() throws Exception {
        assertEquals(400, get("/api/quote?productId=1&customerId=1&quantity=0").statusCode());
        assertEquals(404, get("/api/quote?productId=999&customerId=1&quantity=1").statusCode());
        assertEquals(415, post("/api/quotes", "text/plain", "{}").statusCode());
        assertEquals(400, post("/api/quotes", "application/json",
                "{\"productId\":1,\"customerId\":1,\"quantity\":1.5}").statusCode());
    }

    @Test
    void errorPagesAreFriendly() throws Exception {
        HttpResponse<String> missing = get("/quotes?id=999999");
        assertEquals(404, missing.statusCode());
        assertTrue(missing.body().contains("find that page or quote"), missing.body());

        HttpResponse<String> tooBig = post("/sales", "text/plain", "x".repeat(2_100_001));
        assertEquals(413, tooBig.statusCode());
        assertTrue(tooBig.body().contains("smaller than 2 MB"), tooBig.body());
    }

    @Test
    void formPostWithoutTokenIsRejected() throws Exception {
        assertEquals(403, post("/quotes", "application/x-www-form-urlencoded",
                "productId=1&customerId=1&quantity=1").statusCode());
    }

    @Test
    void importsCsvAndApiOnceAndReportsProfit() throws Exception {
        String csrf = csrf("/sales");
        String csv = Files.readString(Path.of("samples/sales.csv"))
                + "BAD-1,2026-12-02,No Such Product,Ravi Kumar,1,10.00\n"
                + "BAD-2,02-12-2026,Steel Bracket,Ravi Kumar,1,10.00\n";

        String csvPage = uploadCsv(csrf, csv);
        assertTrue(csvPage.contains("rejected 2") && csvPage.contains("unknown product No Such Product"), csvPage);
        assertTrue(csvPage.contains("sold_on must be a date like 2026-12-31"), csvPage);
        importApi(csrf);

        // Everything is stored now, so a second import adds nothing.
        assertTrue(csvPage.contains("<dt>Margin</dt>"), csvPage);
        assertTrue(uploadCsv(csrf, csv).contains("Imported 0, skipped 8"));
        assertTrue(importApi(csrf).contains("Imported 0, skipped 3"));

        JsonNode report = JSON.readTree(get("/api/margins").body());
        assertEquals(Map.of("Steel Bracket", 16400.0, "Copper Fitting", 6505.0, "Control Valve", 3800.0,
                        "Wireless Mouse", 5700.0, "Wi-Fi Router", 2250.0, "Mechanical Keyboard", 5500.0),
                profits(report.get("byProduct")));
        assertEquals(Map.of("Metro Supplies", 21800.0, "Asha Traders", 13680.0, "Ravi Kumar", 4675.0),
                profits(report.get("byCustomer")));
    }

    private String importApi(String csrf) throws IOException, InterruptedException {
        HttpResponse<String> page = post("/sales", "application/x-www-form-urlencoded", "source=api&csrf=" + csrf);
        assertEquals(200, page.statusCode(), page.body());
        return page.body();
    }

    private String uploadCsv(String csrf, String csv) throws IOException, InterruptedException {
        String body = "--b\r\nContent-Disposition: form-data; name=\"csrf\"\r\n\r\n" + csrf
                + "\r\n--b\r\nContent-Disposition: form-data; name=\"file\"; filename=\"sales.csv\"\r\n"
                + "Content-Type: text/csv\r\n\r\n" + csv + "\r\n--b--\r\n";
        HttpResponse<String> page = post("/sales", "multipart/form-data; boundary=b", body);
        assertEquals(200, page.statusCode(), page.body());
        return page.body();
    }

    private static Map<String, Double> profits(JsonNode lines) {
        Map<String, Double> result = new HashMap<>();
        for (JsonNode line : lines) result.put(line.get("name").asText(), line.get("profit").asDouble());
        return result;
    }
}
