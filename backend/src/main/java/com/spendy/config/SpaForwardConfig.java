package com.spendy.config;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.boot.autoconfigure.web.servlet.error.ErrorViewResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/**
 * Serves the single-page frontend from inside the jar: any non-API GET that
 * would 404 (deep links like /dashboard or /transactions) is forwarded to
 * /index.html so React Router can take over. API 404s stay JSON errors.
 */
@Configuration
public class SpaForwardConfig {

    @Bean
    public ErrorViewResolver spaErrorViewResolver() {
        return (request, status, model) -> {
            if (status == HttpStatus.NOT_FOUND) {
                String path = String.valueOf(request.getAttribute(RequestDispatcher.FORWARD_REQUEST_URI));
                if (!path.startsWith("/api") && !path.startsWith("/assets")
                        && !path.startsWith("/v3") && !path.startsWith("/swagger-ui")) {
                    return new ModelAndView("forward:/index.html");
                }
            }
            return null;
        };
    }
}
