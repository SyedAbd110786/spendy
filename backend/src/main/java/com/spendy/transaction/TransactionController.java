package com.spendy.transaction;

import com.spendy.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal UUID userId,
                                                    @RequestParam(required = false) String month,
                                                    @RequestParam(required = false) UUID category,
                                                    @RequestParam(required = false) String search,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(service.list(userId, month, category, search, page, size));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(ApiResponse.data(service.monthSummary(userId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.data(service.get(userId, id)));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal UUID userId,
                                                      @Valid @RequestBody TransactionDTOs.CreateReq req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.data(service.create(userId, req)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                                      @Valid @RequestBody TransactionDTOs.UpdateReq req) {
        return ResponseEntity.ok(ApiResponse.data(service.update(userId, id, req)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.data(service.delete(userId, id)));
    }
}
