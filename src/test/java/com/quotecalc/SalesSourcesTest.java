package com.quotecalc;

import com.quotecalc.sales.SaleRow;
import com.quotecalc.sales.SalesSources;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SalesSourcesTest {
    private static final SaleRow ROW = new SaleRow("A1", "2026-11-02", "Valve, small", "Asha", "3", "10.50");

    @Test
    void readsCsvWithQuotedCommas() throws IOException {
        String csv = "sale_ref,sold_on,product,customer,quantity,unit_price\nA1,2026-11-02,\"Valve, small\",Asha,3,10.50\n";
        assertEquals(ROW, SalesSources.fromCsv(new StringReader(csv)).get(0));
    }

    @Test
    void readsCsvSavedByExcel() throws IOException {
        String csv = "\uFEFFsale_ref,sold_on,product,customer,quantity,unit_price\r\nA1,2026-11-02,\"Valve, small\",Asha,3,10.50\r\n";
        assertEquals(ROW, SalesSources.fromCsv(new StringReader(csv)).get(0));
    }

    @Test
    void readsJsonNumbers() throws IOException {
        String json = """
                [{"saleRef":"A1","soldOn":"2026-11-02","product":"Valve, small","customer":"Asha",
                  "quantity":3,"unitPrice":10.50}]""";
        assertEquals(ROW, SalesSources.fromJson(json).get(0));
    }

    @Test
    void explainsAReplyThatIsNotAListOfSales() {
        for (String reply : new String[] {"<html>oops</html>", "null", "{}", ""}) {
            var error = assertThrows(IllegalArgumentException.class, () -> SalesSources.fromJson(reply));
            assertEquals("the sales API did not send a valid list of sales", error.getMessage());
        }
    }

    @Test
    void rejectsCsvWithoutRequiredColumns() {
        assertThrows(IllegalArgumentException.class,
                () -> SalesSources.fromCsv(new StringReader("sale_ref,product\nA1,x\n")));
    }
}
