package com.spendy.user;

import com.spendy.common.api.ApiError;
import com.spendy.common.api.ApiResponse;
import com.spendy.common.api.ErrorCode;
import com.spendy.security.CookieUtil;
import com.spendy.security.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/me")
public class UserController {
    private final UserRepository users;
    private final MeService me;

    public UserController(UserRepository users, MeService me) {
        this.users = users;
        this.me = me;
    }

    private User currentUser(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new ApiError(404, ErrorCode.NOT_FOUND, "Not found"));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(ApiResponse.data(me.toRes(currentUser(userId))));
    }

    @PutMapping
    public ResponseEntity<Map<String, Object>> update(@AuthenticationPrincipal UUID userId,
                                                      @RequestBody UserDTOs.ProfileReq req) {
        return ResponseEntity.ok(ApiResponse.data(me.updateProfile(userId, req)));
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, Object>> changePassword(@AuthenticationPrincipal UUID userId,
                                                              @Valid @RequestBody UserDTOs.PasswordReq req,
                                                              HttpServletRequest http) {
        me.changePassword(userId, req, me.currentFamilyId(http));
        return ResponseEntity.ok(ApiResponse.data(new UserDTOs.SimpleRes("Password changed — other devices signed out")));
    }

    @GetMapping("/sessions")
    public ResponseEntity<Map<String, Object>> sessions(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(ApiResponse.data(me.activeSessions(userId)));
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> revokeSession(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        me.revokeSession(userId, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/sessions")
    public ResponseEntity<Void> revokeOtherSessions(@AuthenticationPrincipal UUID userId, HttpServletRequest http) {
        me.revokeOtherSessions(userId, me.currentFamilyId(http));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal UUID userId) {
        String csv = me.exportCsv(userId);
        return ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=spendy-export.csv")
            .contentType(MediaType.valueOf("text/csv"))
            .body(csv.getBytes());
    }

    @DeleteMapping
    @Transactional
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal UUID userId,
                                              @Valid @RequestBody UserDTOs.DeleteAccountReq req,
                                              HttpServletResponse res) {
        me.deleteAccount(userId, req);
        me.clearCookie(res);
        return ResponseEntity.noContent().build();
    }
}
