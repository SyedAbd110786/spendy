package com.spendy.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the single-page frontend from inside the jar for deep links:
 * any 1-3 segment path without a file extension (e.g. /dashboard,
 * /transactions/abc/edit) forwards to /index.html so React Router can take
 * over. Paths with dots (static assets like /assets/app.js, /favicon.ico)
 * and literal mappings (/api/**, /swagger-ui) are never matched.
 */
@Controller
public class SpaController {

    @GetMapping(value = {"/{p1:(?!api)[^\\.]*}", "/{p1:(?!api)[^\\.]*}/{p2:[^\\.]*}",
            "/{p1:(?!api)[^\\.]*}/{p2:[^\\.]*}/{p3:[^\\.]*}"}, produces = "text/html")
    public String spaForward() {
        return "forward:/index.html";
    }
}
