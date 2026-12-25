package com.spendy.group;

import com.spendy.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/groups")
public class GroupController {
    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(ApiResponse.data(service.list(userId)));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal UUID userId,
                                                      @Valid @RequestBody GroupDTOs.CreateReq req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.data(service.create(userId, req)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> detail(@AuthenticationPrincipal UUID userId,
                                                      @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.data(service.detail(userId, id)));
    }

    @PostMapping("/{id}/expenses")
    public ResponseEntity<Map<String, Object>> addExpense(@AuthenticationPrincipal UUID userId,
                                                          @PathVariable UUID id,
                                                          @Valid @RequestBody GroupDTOs.AddExpenseReq req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.data(service.addExpense(userId, id, req)));
    }

    @PostMapping("/{id}/settlements")
    public ResponseEntity<Map<String, Object>> settle(@AuthenticationPrincipal UUID userId,
                                                      @PathVariable UUID id,
                                                      @Valid @RequestBody GroupDTOs.SettlementReq req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.data(service.addSettlement(userId, id, req)));
    }
}
