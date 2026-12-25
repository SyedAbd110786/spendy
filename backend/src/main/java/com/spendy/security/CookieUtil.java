package com.spendy.security;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** __Host-spendy_rt cookie: HttpOnly; Secure; SameSite=Lax; Path=/; no Domain (D2, 15.1). */
@Component
public class CookieUtil {
    public static final String REFRESH_COOKIE = "__Host-spendy_rt";
    public static final String CSRF_COOKIE = "spendy_csrf";

    public String readRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (REFRESH_COOKIE.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    public void setRefreshCookie(HttpServletResponse res, String rawToken, int maxAgeSeconds) {
        res.addHeader("Set-Cookie", REFRESH_COOKIE + "=" + rawToken
            + "; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=" + maxAgeSeconds);
    }

    public void clearRefreshCookie(HttpServletResponse res) {
        res.addHeader("Set-Cookie", REFRESH_COOKIE + "=; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=0");
        res.addHeader("Set-Cookie", CSRF_COOKIE + "=; SameSite=Lax; Path=/; Max-Age=0");
    }

    /** Non-sensitive double-submit CSRF value, readable by the app (15.1). */
    public void setCsrfCookie(HttpServletResponse res, String rawCsrf, int maxAgeSeconds) {
        res.addHeader("Set-Cookie", CSRF_COOKIE + "=" + rawCsrf
            + "; SameSite=Lax; Path=/; Max-Age=" + maxAgeSeconds);
    }
}
