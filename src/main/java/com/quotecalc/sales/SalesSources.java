package com.quotecalc.sales;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Reads sales from a CSV file or a JSON REST API. */
public final class SalesSources {
    private static final String[] COLUMNS = {"sale_ref", "sold_on", "product", "customer", "quantity", "unit_price"};
    private static final ObjectMapper JSON = new ObjectMapper();

    private SalesSources() {}

    public static List<SaleRow> fromCsv(Reader input) throws IOException {
        // Excel starts UTF-8 files with a byte order mark, which would hide the first column name.
        PushbackReader reader = new PushbackReader(input);
        int first = reader.read();
        if (first != -1 && first != '\uFEFF') reader.unread(first);

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).setTrim(true).get();
        try (var parser = format.parse(reader)) {
            for (String column : COLUMNS) {
                if (!parser.getHeaderMap().containsKey(column)) {
                    throw new IllegalArgumentException("CSV is missing the column " + column);
                }
            }
            List<SaleRow> rows = new ArrayList<>();
            for (CSVRecord r : parser) {
                if (!r.isConsistent()) {
                    throw new IllegalArgumentException("CSV line " + (r.getRecordNumber() + 1)
                            + " has the wrong number of columns");
                }
                rows.add(new SaleRow(r.get("sale_ref"), r.get("sold_on"), r.get("product"),
                        r.get("customer"), r.get("quantity"), r.get("unit_price")));
            }
            return rows;
        }
    }

    public static List<SaleRow> fromJson(String json) {
        List<SaleRow> rows = null;
        try {
            rows = JSON.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            // Reported below with the same message.
        }
        if (rows == null) throw new IllegalArgumentException("the sales API did not send a valid list of sales");
        return rows;
    }

    public static List<SaleRow> fromApi(URI url) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json").build();
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IOException("could not reach the sales API", e);
        }
        if (response.statusCode() != 200) {
            throw new IOException("the sales API answered with status " + response.statusCode());
        }
        return fromJson(response.body());
    }
}
