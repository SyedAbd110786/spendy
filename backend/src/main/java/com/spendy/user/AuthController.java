package com.spendy.user;

import com.spendy.common.api.ApiError;
import com.spendy.common.api.ApiResponse;
import com.spendy.common.api.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody UserDTOs.RegisterReq req,
                                                        HttpServletRequest http, HttpServletResponse res) {
        var outcome = auth.register(req, AuthController.ip(http), http.getHeader("User-Agent"), res);
        return ResponseEntity.ok(ApiResponse.data(new UserDTOs.RegisterRes(outcome.token(), outcome.recoveryCodes())));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody UserDTOs.LoginReq req,
                                                     HttpServletRequest http, HttpServletResponse res) {
        var session = auth.login(req, AuthController.ip(http), http.getHeader("User-Agent"), res);
        return ResponseEntity.ok(ApiResponse.data(session.token()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refresh(HttpServletRequest http, HttpServletResponse res) {
        var session = auth.refresh(http, res);
        return ResponseEntity.ok(ApiResponse.data(session.token()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest http, HttpServletResponse res) {
        auth.logout(http, res);
        return ResponseEntity.ok(ApiResponse.data(new UserDTOs.SimpleRes("Signed out")));
    }

    @PostMapping("/recovery/verify")
    public ResponseEntity<Map<String, Object>> recovery(@Valid @RequestBody UserDTOs.RecoveryVerifyReq req,
                                                        HttpServletRequest http, HttpServletResponse res) {
        var session = auth.verifyRecoveryCode(req, AuthController.ip(http), http.getHeader("User-Agent"), res);
        return ResponseEntity.ok(ApiResponse.data(session.token()));
    }

    @PostMapping("/password-reset/request")
    public ResponseEntity<Map<String, Object>> passwordResetRequest() {
        throw notImplemented();
    }

    /** Sets a new password right after a recovery-code sign-in (no current password needed). */
    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Map<String, Object>> passwordResetConfirm(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody UserDTOs.RecoveryResetReq req) {
        auth.resetPasswordAfterRecovery(userId, req.newPassword());
        return ResponseEntity.ok(ApiResponse.data(new UserDTOs.SimpleRes("Password updated")));
    }

    @PostMapping("/verify-email/request")
    public ResponseEntity<Map<String, Object>> verifyEmailRequest() {
        throw notImplemented();
    }

    @PostMapping("/verify-email/confirm")
    public ResponseEntity<Map<String, Object>> verifyEmailConfirm() {
        throw notImplemented();
    }

    private ApiError notImplemented() {
        return new ApiError(501, ErrorCode.NOT_IMPLEMENTED,
            "Email sending is not configured — use your recovery codes to sign in");
    }

    static String ip(HttpServletRequest http) {
        String fwd = http.getHeader("X-Forwarded-For");
        return fwd != null ? fwd.split(",")[0].trim() : http.getRemoteAddr();
    }
}
