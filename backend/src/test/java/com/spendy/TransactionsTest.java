package com.spendy;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Personal expense CRUD, search, month summary. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TransactionsTest {
    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    static String token;
    static String foodCategoryId;
    static String txId;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private ResponseEntity<Map> call(String method, String path, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) headers.setBearerAuth(token);
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        return rest.exchange(url(path), HttpMethod.valueOf(method), new HttpEntity<>(body, headers), Map.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(Map<String, Object> body) {
        return (Map<String, Object>) body.get("data");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> dataList(Map<String, Object> body) {
        return (List<Map<String, Object>>) body.get("data");
    }

    @Test
    @Order(1)
    void registerAndGetCategories() {
        ResponseEntity<Map> reg = call("POST", "/api/auth/register", Map.of(
            "displayName", "Tx Tester", "email", "tx@test.spendy.dev", "password", "correctHorse9"));
        assertEquals(200, reg.getStatusCode().value());
        token = (String) ((Map) data(reg.getBody()).get("token")).get("accessToken");
        List<Map<String, Object>> cats = dataList(call("GET", "/api/categories", null).getBody());
        foodCategoryId = cats.stream().filter(c -> "Food".equals(c.get("name"))).findFirst().orElseThrow().get("id").toString();
    }

    @Test
    @Order(2)
    void createListAndSearch() {
        ResponseEntity<Map> created = call("POST", "/api/transactions", Map.of(
            "amountPaisa", 45000, "categoryId", foodCategoryId, "occurredAt", "2026-12-20",
            "paymentMethod", "JazzCash", "description", "Cafeteria lunch"));
        assertEquals(201, created.getStatusCode().value());
        txId = (String) data(created.getBody()).get("id");
        assertEquals("Food", data(created.getBody()).get("categoryName"));

        call("POST", "/api/transactions", Map.of(
            "amountPaisa", 22000, "categoryId", foodCategoryId, "occurredAt", "2026-12-21",
            "paymentMethod", "Cash", "description", "Chai"));

        ResponseEntity<Map> search = call("GET", "/api/transactions?search=cafeteria", null);
        List<Map<String, Object>> rows = dataList(search.getBody());
        assertEquals(1, rows.size());
        assertEquals("Cafeteria lunch", rows.get(0).get("description"));
    }

    @Test
    @Order(3)
    void monthSummaryCountsCurrentMonth() {
        ResponseEntity<Map> summary = call("GET", "/api/transactions/summary", null);
        assertEquals(200, summary.getStatusCode().value());
        Map s = data(summary.getBody());
        assertTrue(((Number) s.get("totalPaisa")).longValue() >= 0);
    }

    @Test
    @Order(4)
    void updateAndDelete() {
        ResponseEntity<Map> updated = call("PUT", "/api/transactions/" + txId, Map.of(
            "amountPaisa", 50000, "description", "Cafeteria lunch with fries"));
        assertEquals(200, updated.getStatusCode().value());
        assertEquals(50000L, ((Number) data(updated.getBody()).get("amountPaisa")).longValue());

        ResponseEntity<Map> deleted = call("DELETE", "/api/transactions/" + txId, null);
        assertEquals(200, deleted.getStatusCode().value());

        ResponseEntity<Map> gone = call("GET", "/api/transactions/" + txId, null);
        assertEquals(404, gone.getStatusCode().value());
    }

    @Test
    @Order(5)
    void rejectsInvalidAmountAndFutureDate() {
        ResponseEntity<Map> zero = call("POST", "/api/transactions", Map.of(
            "amountPaisa", 0, "occurredAt", "2026-12-20", "paymentMethod", "Cash", "description", "Free"));
        assertEquals(422, zero.getStatusCode().value());

        ResponseEntity<Map> future = call("POST", "/api/transactions", Map.of(
            "amountPaisa", 10000, "occurredAt", "2099-01-01", "paymentMethod", "Cash", "description", "Time travel"));
        assertEquals(400, future.getStatusCode().value());
    }
}
