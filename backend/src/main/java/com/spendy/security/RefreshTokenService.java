package com.spendy.security;

import com.spendy.common.api.ApiError;
import com.spendy.common.api.ErrorCode;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Refresh-token sessions: rotation, reuse detection, revocation (D2, Blueprint 15.2). */
@Service
public class RefreshTokenService {
    private final RefreshTokenRepository repo;

    public record SessionView(UUID id, String deviceLabel, String userAgent, Instant createdAt, Instant lastUsedAt) {}
    public record Issued(String refreshToken, String csrfToken, RefreshToken row) {}

    public RefreshTokenService(RefreshTokenRepository repo) {
        this.repo = repo;
    }

    public Issued issue(UUID userId, UUID familyId, String deviceLabel, String userAgent) {
        String raw = randomToken();
        String csrf = randomToken();
        RefreshToken row = new RefreshToken();
        row.id = UUID.randomUUID();
        row.userId = userId;
        row.familyId = familyId != null ? familyId : row.id;
        row.tokenHash = sha256(raw);
        row.csrfHash = sha256(csrf);
        row.deviceLabel = deviceLabel == null ? "Web browser" : deviceLabel;
        row.userAgent = userAgent == null ? "" : userAgent.substring(0, Math.min(userAgent.length(), 200));
        row.lastUsedAt = Instant.now();
        row.expiresAt = Instant.now().plusSeconds(7 * 24 * 3600);
        row.createdAt = Instant.now();
        repo.save(row);
        return new Issued(raw, csrf, row);
    }

    /** Verifies a presented refresh token + CSRF double-submit; reuse revokes the family.
     *  Runs in its own committed transaction so the revocation survives the 401. */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW,
        noRollbackFor = ApiError.class)
    public RefreshToken verify(String rawToken, String csrfToken) {
        RefreshToken row = repo.findByTokenHash(sha256(rawToken))
            .orElseThrow(() -> new ApiError(401, ErrorCode.UNAUTHENTICATED, "Session expired, please sign in again"));
        if (row.revokedAt != null) {
            repo.revokeFamily(row.familyId, Instant.now()); // reuse of a rotated token is treated as theft (15.2)
            throw new ApiError(401, ErrorCode.UNAUTHENTICATED, "Session expired, please sign in again");
        }
        if (row.expiresAt.isBefore(Instant.now())) {
            throw new ApiError(401, ErrorCode.TOKEN_EXPIRED, "Session expired, please sign in again");
        }
        if (csrfToken == null || !sha256(csrfToken).equals(row.csrfHash)) {
            throw new ApiError(401, ErrorCode.UNAUTHENTICATED, "Invalid request");
        }
        row.lastUsedAt = Instant.now();
        return row;
    }

    @Transactional
    public Issued rotate(RefreshToken old, String deviceLabel, String userAgent) {
        old.revokedAt = Instant.now();
        repo.save(old);
        return issue(old.userId, old.familyId, deviceLabel, userAgent);
    }

    @Transactional
    public void revokeFamily(UUID familyId) {
        repo.revokeFamily(familyId, Instant.now());
    }

    @Transactional
    public void revokeAllOthers(UUID userId, UUID keepFamilyId) {
        repo.revokeOthers(userId, keepFamilyId, Instant.now());
    }

    @Transactional
    public void revokeAllForUser(UUID userId) {
        repo.revokeAllForUser(userId, Instant.now());
    }

    public List<SessionView> activeSessions(UUID userId) {
        return repo.findByUserIdAndRevokedAtIsNullAndExpiresAtAfter(userId, Instant.now()).stream()
            .map(t -> new SessionView(t.id, t.deviceLabel, t.userAgent, t.createdAt, t.lastUsedAt))
            .toList();
    }

    public Optional<RefreshToken> byId(UUID tokenId) {
        return repo.findById(tokenId);
    }

    /** Resolves the session family for a raw refresh cookie without consuming it (logout, revoke-others). */
    @Transactional(readOnly = true)
    public UUID resolveFamilyId(String rawToken) {
        if (rawToken == null) return null;
        return repo.findByTokenHash(sha256(rawToken)).map(t -> t.familyId).orElse(null);
    }

    public boolean owns(UUID userId, RefreshToken token) {
        return token != null && userId.equals(token.userId);
    }

    @Scheduled(fixedDelay = 3600_000)
    @Transactional
    public void purgeExpired() {
        repo.deleteByRevokedAtNotNullOrExpiresAtBefore(Instant.now());
    }

    static String randomToken() {
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256(String value) {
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
}
