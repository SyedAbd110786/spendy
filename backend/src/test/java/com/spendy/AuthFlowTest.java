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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Auth flow integration tests: register/login, generic login error,
 * refresh rotation with family revocation, cross-user 404, rate limit.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@org.springframework.test.annotation.DirtiesContext(classMode = org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_CLASS)
class AuthFlowTest {
    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    static String aEmail;
    static String aToken;
    static String aCookie;
    static String aCsrf;
    static String bToken;
    static String aCategoryId;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private ResponseEntity<Map> post(String path, Object body, Map<String, String> extraHeaders) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        if (extraHeaders != null) extraHeaders.forEach(headers::set);
        return rest.exchange(url(path), HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(Map<String, Object> body) {
        return (Map<String, Object>) body.get("data");
    }

    @Test
    @Order(1)
    void registerSeedsCategoriesAndIssuesSession() {
        aEmail = "amina.auth@test.spendy.dev";
        Map<String, Object> req = Map.of("displayName", "Amina Auth", "email", aEmail,
            "password", "correctHorse9", "institution", "FAST-NUCES Islamabad");
        ResponseEntity<Map> res = post("/api/auth/register", req, null);
        assertEquals(200, res.getStatusCode().value());
        Map registerData = (Map) res.getBody().get("data");
        Map token = (Map) registerData.get("token");
        aToken = (String) token.get("accessToken");
        aCsrf = (String) token.get("csrfToken");
        assertNotNull(aToken);
        List<?> codes = (List<?>) registerData.get("recoveryCodes");
        assertNotNull(codes, "registration must return ten one-time recovery codes");
        assertEquals(10, codes.size());
        List<String> setCookie = res.getHeaders().get("Set-Cookie");
        assertNotNull(setCookie);
        aCookie = setCookie.stream().filter(c -> c.startsWith("__Host-spendy_rt=")).findFirst().orElse(null);
        assertNotNull(aCookie, "__Host-spendy_rt cookie must be set");
        assertTrue(aCookie.contains("HttpOnly") && aCookie.contains("Secure") && aCookie.contains("SameSite=Lax") && aCookie.contains("Path=/"));

        // the four design categories are seeded
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(aToken);
        ResponseEntity<Map> cats = rest.exchange(url("/api/categories"), HttpMethod.GET, new HttpEntity<>(h), Map.class);
        assertEquals(200, cats.getStatusCode().value());
        List<Map<String, Object>> list = (List<Map<String, Object>>) cats.getBody().get("data");
        assertEquals(5, list.size(), "Food, Transport, Academics, Utilities, Other");
        List<String> names = list.stream().map(c -> (String) c.get("name")).toList();
        assertTrue(names.containsAll(List.of("Food", "Transport", "Academics", "Utilities")));
        aCategoryId = (String) list.get(0).get("id");

        // profile round-trips the institution
        ResponseEntity<Map> me = rest.exchange(url("/api/me"), HttpMethod.GET, new HttpEntity<>(h), Map.class);
        assertEquals("FAST-NUCES Islamabad", data(me.getBody()).get("institution"));
    }

    @Test
    @Order(2)
    void loginFailureIsGeneric() {
        Map<String, Object> req = Map.of("email", aEmail, "password", "wrong-password");
        ResponseEntity<Map> res = post("/api/auth/login", req, null);
        assertEquals(401, res.getStatusCode().value());
        assertEquals("Incorrect email or password", res.getBody().get("message"));
        assertEquals("INVALID_CREDENTIALS", res.getBody().get("code"));
    }

    @Test
    @Order(3)
    void refreshRotatesAndReuseRevokesFamily() {
        ResponseEntity<Map> first = post("/api/auth/refresh", null, Map.of("X-CSRF-Token", aCsrf, "Cookie", aCookie));
        assertEquals(200, first.getStatusCode().value());
        String newCsrf = (String) data(first.getBody()).get("csrfToken");
        List<String> setCookie = first.getHeaders().get("Set-Cookie");
        String newCookie = setCookie.stream().filter(c -> c.startsWith("__Host-spendy_rt=")).findFirst().orElse(null);
        assertNotNull(newCookie);
        ResponseEntity<Map> stale = post("/api/auth/refresh", null, Map.of("X-CSRF-Token", aCsrf, "Cookie", aCookie));
        assertEquals(401, stale.getStatusCode().value(), "reuse of the rotated token must be rejected");

        ResponseEntity<Map> afterReuse = post("/api/auth/refresh", null, Map.of("X-CSRF-Token", newCsrf, "Cookie", newCookie));
        assertEquals(401, afterReuse.getStatusCode().value(), "reuse must revoke the whole token family");

        Map<String, Object> req = Map.of("email", aEmail, "password", "correctHorse9");
        ResponseEntity<Map> relogin = post("/api/auth/login", req, null);
        assertEquals(200, relogin.getStatusCode().value());
        aToken = (String) data(relogin.getBody()).get("accessToken");
        aCsrf = (String) data(relogin.getBody()).get("csrfToken");
        aCookie = relogin.getHeaders().get("Set-Cookie").stream()
            .filter(c -> c.startsWith("__Host-spendy_rt=")).findFirst().orElse(null);
    }

    @Test
    @Order(4)
    void crossUserAccessReturns404() {
        Map<String, Object> reg = Map.of("displayName", "Bilal B", "email", "bilal.auth@test.spendy.dev", "password", "correctHorse9");
        ResponseEntity<Map> b = post("/api/auth/register", reg, null);
        assertEquals(200, b.getStatusCode().value());
        bToken = (String) ((Map) ((Map) b.getBody().get("data")).get("token")).get("accessToken");

        Map<String, Object> tx = Map.of(
            "amountPaisa", 12500,
            "categoryId", aCategoryId,
            "occurredAt", "2026-12-05", "paymentMethod", "Cash", "description", "A private lunch");
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(aToken);
        h.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        ResponseEntity<Map> created = rest.exchange(url("/api/transactions"), HttpMethod.POST, new HttpEntity<>(tx, h), Map.class);
        assertEquals(201, created.getStatusCode().value());
        String txId = (String) ((Map) created.getBody().get("data")).get("id");

        HttpHeaders hb = new HttpHeaders();
        hb.setBearerAuth(bToken);
        ResponseEntity<Map> stolen = rest.exchange(url("/api/transactions/" + txId), HttpMethod.GET, new HttpEntity<>(hb), Map.class);
        assertEquals(404, stolen.getStatusCode().value(), "cross-user reads must return 404, not 403");
    }

    @Test
    @Order(5)
    void accountLifecycleEndpoints() {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(aToken);
        h.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        ResponseEntity<Map> me = rest.exchange(url("/api/me"), HttpMethod.GET, new HttpEntity<>(h), Map.class);
        assertEquals(200, me.getStatusCode().value());
        assertEquals("Amina Auth", data(me.getBody()).get("displayName"));
        ResponseEntity<Map> sessions = rest.exchange(url("/api/me/sessions"), HttpMethod.GET, new HttpEntity<>(h), Map.class);
        assertEquals(200, sessions.getStatusCode().value());
        Map bad = Map.of("currentPassword", "nope-wrong", "newPassword", "anotherHorse10");
        ResponseEntity<Map> rejected = rest.exchange(url("/api/me/password"), HttpMethod.PUT, new HttpEntity<>(bad, h), Map.class);
        assertEquals(400, rejected.getStatusCode().value());
        Map good = Map.of("currentPassword", "correctHorse9", "newPassword", "anotherHorse10");
        ResponseEntity<Map> changed = rest.exchange(url("/api/me/password"), HttpMethod.PUT, new HttpEntity<>(good, h), Map.class);
        assertEquals(200, changed.getStatusCode().value());
        // profile update round-trip
        Map profile = Map.of("displayName", "Amina A.", "institution", "NUST");
        ResponseEntity<Map> updated = rest.exchange(url("/api/me"), HttpMethod.PUT, new HttpEntity<>(profile, h), Map.class);
        assertEquals(200, updated.getStatusCode().value());
        assertEquals("NUST", data(updated.getBody()).get("institution"));
        // export is non-empty CSV
        ResponseEntity<String> export = rest.exchange(url("/api/me/export"), HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, export.getStatusCode().value());
        assertTrue(export.getBody().startsWith("# Spendy export"));
    }

    @Test
    @Order(6)
    void loginRateLimitedAfterFiveFailures() {
        for (int i = 0; i < 5; i++) {
            post("/api/auth/login", Map.of("email", "ratelimit.auth@test.spendy.dev", "password", "wrong-pass-1"), null);
        }
        ResponseEntity<Map> sixth = post("/api/auth/login",
            Map.of("email", "ratelimit.auth@test.spendy.dev", "password", "wrong-pass-1"), null);
        assertEquals(429, sixth.getStatusCode().value(), "6th attempt within 15 min must be rate limited");
        assertEquals("RATE_LIMITED", sixth.getBody().get("code"));
    }

    @Test
    @Order(7)
    void healthEndpointUnauthenticated() {
        ResponseEntity<String> res = rest.getForEntity(url("/api/health"), String.class);
        assertEquals(200, res.getStatusCode().value());
        assertTrue(res.getBody().contains("UP") || res.getBody().contains("status"));
    }
}
