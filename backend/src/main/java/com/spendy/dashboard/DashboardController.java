package com.spendy.dashboard;

import com.spendy.common.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/api/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(ApiResponse.data(service.dashboard(userId)));
    }
}
