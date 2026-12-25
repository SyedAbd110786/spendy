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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Groups flow integration tests: member search, create group, add shared
 * expense, balance ledger math, settlement, group detail, dashboard.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GroupsFlowTest {
    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    static String hamzaToken;
    static String aliToken;
    static String aliId;
    static String groupId;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private ResponseEntity<Map> post(String path, Object body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        if (token != null) headers.setBearerAuth(token);
        return rest.exchange(url(path), HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);
    }

    private ResponseEntity<Map> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) headers.setBearerAuth(token);
        return rest.exchange(url(path), HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(Map<String, Object> body) {
        return (Map<String, Object>) body.get("data");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> dataList(Map<String, Object> body) {
        return (List<Map<String, Object>>) body.get("data");
    }

    private String register(String name, String email) {
        ResponseEntity<Map> res = post("/api/auth/register",
            Map.of("displayName", name, "email", email, "password", "correctHorse9"), null);
        assertEquals(200, res.getStatusCode().value());
        return (String) ((Map) data(res.getBody()).get("token")).get("accessToken");
    }

    @Test
    @Order(1)
    void registerTwoUsers() {
        hamzaToken = register("Hamza Test", "hamza.groups@test.spendy.dev");
        aliToken = register("Ali Tester", "ali.groups@test.spendy.dev");
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(aliToken);
        ResponseEntity<Map> me = rest.exchange(url("/api/me"), HttpMethod.GET, new HttpEntity<>(h), Map.class);
        aliId = (String) data(me.getBody()).get("id");
        assertNotNull(aliId);
    }

    @Test
    @Order(2)
    void userSearchFindsAliButNotSelf() {
        ResponseEntity<Map> found = get("/api/users/search?q=ali", hamzaToken);
        assertEquals(200, found.getStatusCode().value());
        List<Map<String, Object>> results = dataList(found.getBody());
        assertTrue(results.stream().anyMatch(u -> "ali.groups@test.spendy.dev".equals(u.get("email"))));

        ResponseEntity<Map> self = get("/api/users/search?q=hamza", hamzaToken);
        List<Map<String, Object>> selfResults = dataList(self.getBody());
        assertTrue(selfResults.stream().noneMatch(u -> "hamza.groups@test.spendy.dev".equals(u.get("email"))),
            "search must exclude the caller");
    }

    @Test
    @Order(3)
    void createGroupWithAli() {
        ResponseEntity<Map> res = post("/api/groups",
            Map.of("name", "Test Hostel", "type", "HOSTEL", "memberIds", List.of(aliId)), hamzaToken);
        assertEquals(201, res.getStatusCode().value());
        Map summary = data(res.getBody());
        groupId = (String) summary.get("id");
        assertEquals(2, ((Number) summary.get("memberCount")).intValue());
        assertEquals(0L, ((Number) summary.get("myNetPaisa")).longValue(), "new group starts settled");
    }

    @Test
    @Order(4)
    void sharedExpenseCreatesEqualSplitDebt() {
        // Ali is the payer from the API's perspective only when Ali calls it;
        // Hamza adds the expense here, so Ali owes Hamza.
        ResponseEntity<Map> res = post("/api/groups/" + groupId + "/expenses",
            Map.of("amountPaisa", 20000, "description", "Mess bill", "category", "Food",
                "occurredOn", "2026-12-10", "paymentMethod", "Cash"), hamzaToken);
        assertEquals(201, res.getStatusCode().value());
        Map expense = data(res.getBody());
        assertEquals(10000L, ((Number) expense.get("mySharePaisa")).longValue(), "share of 2 = half");

        // Hamza's group balance: paid 20000, share 10000 → +10000 (owed to him)
        ResponseEntity<Map> detail = get("/api/groups/" + groupId, hamzaToken);
        assertEquals(10000L, ((Number) data(detail.getBody()).get("myBalancePaisa")).longValue());

        // Ali owes Hamza 10000
        ResponseEntity<Map> aliDetail = get("/api/groups/" + groupId, aliToken);
        assertEquals(-10000L, ((Number) data(aliDetail.getBody()).get("myBalancePaisa")).longValue());
        List<Map<String, Object>> members = (List<Map<String, Object>>) data(aliDetail.getBody()).get("members");
        Map hamzaRow = members.stream().filter(m -> "Hamza Test".equals(m.get("displayName"))).findFirst().orElseThrow();
        assertEquals(10000L, ((Number) hamzaRow.get("netPaisa")).longValue(), "positive net = Hamza is owed");
    }

    @Test
    @Order(5)
    void settlementReducesDebt() {
        // Ali pays Hamza 4000 paisa → Ali's balance improves from -10000 to -6000
        ResponseEntity<Map> res = post("/api/groups/" + groupId + "/settlements",
            Map.of("toUserId", data(get("/api/me", hamzaToken).getBody()).get("id"),
                "amountPaisa", 4000, "method", "JazzCash", "note", "part payment"), aliToken);
        assertEquals(201, res.getStatusCode().value());
        assertEquals(-6000L, ((Number) data(res.getBody()).get("myBalancePaisa")).longValue());

        // paying yourself is rejected
        ResponseEntity<Map> selfPay = post("/api/groups/" + groupId + "/settlements",
            Map.of("toUserId", aliId, "amountPaisa", 10000, "method", "Cash"), aliToken);
        assertEquals(422, selfPay.getStatusCode().value());
    }

    @Test
    @Order(6)
    void dashboardAggregates() {
        ResponseEntity<Map> res = get("/api/dashboard", hamzaToken);
        assertEquals(200, res.getStatusCode().value());
        Map d = data(res.getBody());
        assertNotNull(d.get("netExpensePaisa"));
        List<Map<String, Object>> monthly = (List<Map<String, Object>>) d.get("monthly");
        assertEquals(12, monthly.size(), "twelve monthly bars");
        assertNotNull(d.get("recent"));
        List<Map<String, Object>> activity = (List<Map<String, Object>>) d.get("groupActivity");
        assertTrue(activity.stream().anyMatch(g -> "Test Hostel".equals(g.get("name"))));
    }

    @Test
    @Order(7)
    void nonMemberCannotSeeGroup() {
        String outsider = register("Out Sider", "outsider.groups@test.spendy.dev");
        ResponseEntity<Map> res = get("/api/groups/" + groupId, outsider);
        assertEquals(404, res.getStatusCode().value(), "group data is member-scoped");
    }
}
