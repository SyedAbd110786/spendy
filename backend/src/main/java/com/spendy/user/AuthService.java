package com.spendy.user;

import com.spendy.category.CategorySeeder;
import com.spendy.common.api.ApiError;
import com.spendy.common.api.ErrorCode;
import com.spendy.config.AppProperties;
import com.spendy.security.CookieUtil;
import com.spendy.security.JwtService;
import com.spendy.security.RateLimiter;
import com.spendy.security.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Registration, login, refresh rotation, logout, recovery codes (Blueprint 15.3). */
@Service
public class AuthService {
    private static final List<String> COMMON_PASSWORDS = List.of(
        "password", "12345678", "123456789", "1234567890", "qwerty123", "qwertyui",
        "iloveyou", "letmein1", "admin123", "welcome1", "password1", "spendy123");

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final CookieUtil cookies;
    private final RateLimiter rateLimiter;
    private final AppProperties props;
    private final CategorySeeder categorySeeder;
    private final RecoveryCodeRepository recoveryCodes;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       RefreshTokenService refreshTokens, CookieUtil cookies, RateLimiter rateLimiter,
                       AppProperties props, CategorySeeder categorySeeder, RecoveryCodeRepository recoveryCodes) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.cookies = cookies;
        this.rateLimiter = rateLimiter;
        this.props = props;
        this.categorySeeder = categorySeeder;
        this.recoveryCodes = recoveryCodes;
    }

    public record Session(UserDTOs.TokenRes token, UUID familyId) {}
    public record RegisterOutcome(UserDTOs.TokenRes token, UUID familyId, List<String> recoveryCodes) {}

    @Transactional
    public RegisterOutcome register(UserDTOs.RegisterReq req, String ip, String userAgent, HttpServletResponse res) {
        rateLimiter.check("ip:" + ip);
        if (req.password() == null || req.password().length() < 8) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("password", "Password must be at least 8 characters"));
        }
        if (COMMON_PASSWORDS.contains(req.password().toLowerCase())) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("password", "That password is too common — choose a less predictable one"));
        }
        if (users.existsByEmailLower(req.email())) {
            throw new ApiError(422, ErrorCode.DOMAIN_RULE, "Please check the highlighted fields",
                Map.of("email", "That email is already registered"));
        }
        User user = new User();
        user.id = UUID.randomUUID();
        user.email = req.email().trim().toLowerCase();
        user.passwordHash = encoder.encode(req.password());
        user.displayName = req.displayName().trim();
        user.institution = req.institution() == null || req.institution().isBlank()
            ? null : req.institution().trim();
        users.save(user);
        categorySeeder.seedDefaults(user);
        List<String> codes = generateRecoveryCodes(user);
        Session session = issueSession(user, ip, userAgent, res);
        return new RegisterOutcome(session.token(), session.familyId(), codes);
    }

    @Transactional
    public Session login(UserDTOs.LoginReq req, String ip, String userAgent, HttpServletResponse res) {
        rateLimiter.check("ip:" + ip, "acct:" + req.email().trim().toLowerCase());
        User user = users.findByEmailLower(req.email()).orElse(null);
        if (user == null || !encoder.matches(req.password(), user.passwordHash)) {
            rateLimiter.record("ip:" + ip, "acct:" + req.email().trim().toLowerCase());
            throw new ApiError(401, ErrorCode.INVALID_CREDENTIALS, "Incorrect email or password");
        }
        return issueSession(user, ip, userAgent, res);
    }

    @Transactional
    public Session refresh(jakarta.servlet.http.HttpServletRequest http, HttpServletResponse res) {
        String raw = cookies.readRefreshCookie(http);
        String csrf = http.getHeader("X-CSRF-Token");
        String origin = http.getHeader("Origin");
        String host = http.getHeader("Host");
        String ip = AuthController.ip(http);
        String userAgent = http.getHeader("User-Agent");
        // same-origin check when the Origin header is present
        if (origin != null && !origin.isBlank() && host != null && !origin.endsWith("://" + host)
                && !props.getCorsOrigins().contains(origin)) {
            throw new ApiError(401, ErrorCode.UNAUTHENTICATED, "Invalid request");
        }
        var row = refreshTokens.verify(raw, csrf);
        var rotated = refreshTokens.rotate(row, row.deviceLabel, userAgent);
        User user = users.findById(row.userId).orElseThrow(() ->
            new ApiError(401, ErrorCode.UNAUTHENTICATED, "Please sign in to continue"));
        cookies.setRefreshCookie(res, rotated.refreshToken(), 7 * 24 * 3600);
        cookies.setCsrfCookie(res, rotated.csrfToken(), 7 * 24 * 3600);
        return new Session(tokenRes(user, rotated.csrfToken()), row.familyId);
    }

    @Transactional
    public void logout(jakarta.servlet.http.HttpServletRequest http, HttpServletResponse res) {
        UUID familyId = refreshTokens.resolveFamilyId(cookies.readRefreshCookie(http));
        if (familyId != null) refreshTokens.revokeFamily(familyId);
        cookies.clearRefreshCookie(res);
    }

    @Transactional
    public Session verifyRecoveryCode(UserDTOs.RecoveryVerifyReq req, String ip, String userAgent,
                                      HttpServletResponse res) {
        rateLimiter.check("ip:" + ip, "acct:" + (req.email() == null ? "" : req.email().trim().toLowerCase()));
        List<RecoveryCode> candidates = recoveryCodes.findByUsedAtIsNull();
        String candidateHash = sha256(normalizeCode(req.code()));
        RecoveryCode match = candidates.stream()
            .filter(c -> c.codeHash.equals(candidateHash))
            .filter(c -> req.email() == null || req.email().isBlank()
                || users.findById(c.userId).map(u -> u.email.equals(req.email().trim().toLowerCase())).orElse(false))
            .findFirst()
            .orElseThrow(() -> {
                rateLimiter.record("ip:" + ip);
                return new ApiError(401, ErrorCode.INVALID_CREDENTIALS, "That recovery code is not valid");
            });
        match.usedAt = java.time.Instant.now();
        recoveryCodes.save(match);
        User user = users.findById(match.userId).orElseThrow();
        return issueSession(user, ip, userAgent, res);
    }

    /**
     * Sets a new password immediately after a recovery-code sign-in: allowed
     * only within 10 minutes of a consumed recovery code, so the current
     * password is not required (the user has forgotten it).
     */
    @Transactional
    public void resetPasswordAfterRecovery(UUID userId, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("newPassword", "Password must be at least 8 characters"));
        }
        var latest = recoveryCodes.findTopByUserIdAndUsedAtIsNotNullOrderByUsedAtDesc(userId)
            .orElseThrow(() -> new ApiError(401, ErrorCode.UNAUTHENTICATED,
                "Verify a recovery code again before resetting your password"));
        if (latest.usedAt.isBefore(java.time.Instant.now().minus(java.time.Duration.ofMinutes(10)))) {
            throw new ApiError(401, ErrorCode.UNAUTHENTICATED,
                "Recovery window expired — verify a recovery code again");
        }
        User user = users.findById(userId).orElseThrow();
        user.passwordHash = encoder.encode(newPassword);
        user.updatedAt = java.time.Instant.now();
        users.save(user);
        refreshTokens.revokeAllForUser(userId);
    }

    /** Issues session tokens for a user; also sets the refresh cookie. */
    @Transactional
    public Session issueSession(User user, String ip, String userAgent, HttpServletResponse res) {
        String accessToken = jwt.issue(user.id);
        var issued = refreshTokens.issue(user.id, null, deviceLabel(userAgent), userAgent);
        cookies.setRefreshCookie(res, issued.refreshToken(), 7 * 24 * 3600);
        cookies.setCsrfCookie(res, issued.csrfToken(), 7 * 24 * 3600);
        return new Session(tokenRes(user, issued.csrfToken()), issued.row().familyId);
    }

    public UserDTOs.TokenRes tokenRes(User user, String csrfToken) {
        return new UserDTOs.TokenRes(jwt.issue(user.id), csrfToken, props.getJwtTtlMinutes() * 60L, toRes(user));
    }

    public UserDTOs.UserRes toRes(User user) {
        return new UserDTOs.UserRes(user.id, user.email, user.displayName, user.institution, user.currency);
    }

    private List<String> generateRecoveryCodes(User user) {
        List<String> codes = new ArrayList<>();
        SecureRandom random = new SecureRandom();
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int i = 0; i < 10; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < 8; j++) {
                if (j == 4) sb.append('-');
                sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            String code = sb.toString();
            codes.add(code);
            RecoveryCode row = new RecoveryCode();
            row.id = UUID.randomUUID();
            row.userId = user.id;
            row.codeHash = sha256(code);
            row.createdAt = java.time.Instant.now();
            recoveryCodes.save(row);
        }
        return codes;
    }

    static String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase().replaceAll("\\s", "");
    }

    static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String deviceLabel(String userAgent) {
        if (userAgent == null) return "Web browser";
        String ua = userAgent.toLowerCase();
        if (ua.contains("android")) return "Spendy app · Android";
        if (ua.contains("iphone") || ua.contains("ipad")) return "Spendy app · iOS";
        if (ua.contains("mac")) return "Chrome · macOS";
        if (ua.contains("windows")) return "Chrome · Windows";
        if (ua.contains("linux")) return "Chrome · Linux";
        return "Web browser";
    }
}
