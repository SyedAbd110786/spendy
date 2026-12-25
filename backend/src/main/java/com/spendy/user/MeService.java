package com.spendy.user;

import com.spendy.group.GroupService;
import com.spendy.category.CategoryRepository;
import com.spendy.common.api.ApiError;
import com.spendy.common.api.ErrorCode;
import com.spendy.security.CookieUtil;
import com.spendy.security.RefreshToken;
import com.spendy.security.RefreshTokenService;
import com.spendy.transaction.TransactionRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Profile, password, sessions, export and the account purge. */
@Service
public class MeService {
    private final UserRepository users;
    private final AuthService auth;
    private final PasswordEncoder encoder;
    private final RefreshTokenService refreshTokens;
    private final CookieUtil cookies;
    private final TransactionRepository transactions;
    private final CategoryRepository categories;
    private final RecoveryCodeRepository recoveryCodes;
    private final GroupService groupService;

    public MeService(UserRepository users, AuthService auth, PasswordEncoder encoder,
                     RefreshTokenService refreshTokens, CookieUtil cookies, TransactionRepository transactions,
                     CategoryRepository categories, RecoveryCodeRepository recoveryCodes,
                     GroupService groupService) {
        this.users = users;
        this.auth = auth;
        this.encoder = encoder;
        this.refreshTokens = refreshTokens;
        this.cookies = cookies;
        this.transactions = transactions;
        this.categories = categories;
        this.recoveryCodes = recoveryCodes;
        this.groupService = groupService;
    }

    public UserDTOs.UserRes toRes(User user) {
        return auth.toRes(user);
    }

    @Transactional
    public UserDTOs.UserRes updateProfile(UUID userId, UserDTOs.ProfileReq req) {
        User user = users.findById(userId).orElseThrow(() -> new ApiError(404, ErrorCode.NOT_FOUND, "Not found"));
        if (req.displayName() != null && !req.displayName().isBlank()) {
            String name = req.displayName().trim();
            if (name.length() > 80) {
                throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                    Map.of("displayName", "Name must be 80 characters or fewer"));
            }
            user.displayName = name;
        }
        if (req.institution() != null) {
            String inst = req.institution().trim();
            user.institution = inst.isBlank() ? null : (inst.length() > 120 ? inst.substring(0, 120) : inst);
        }
        user.updatedAt = java.time.Instant.now();
        users.save(user);
        return auth.toRes(user);
    }

    @Transactional
    public void changePassword(UUID userId, UserDTOs.PasswordReq req, UUID currentFamilyId) {
        User user = users.findById(userId).orElseThrow(() -> new ApiError(404, ErrorCode.NOT_FOUND, "Not found"));
        if (!encoder.matches(req.currentPassword(), user.passwordHash)) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("currentPassword", "Current password is incorrect"));
        }
        if (req.newPassword() == null || req.newPassword().length() < 8) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("newPassword", "Password must be at least 8 characters"));
        }
        user.passwordHash = encoder.encode(req.newPassword());
        user.updatedAt = java.time.Instant.now();
        users.save(user);
        if (currentFamilyId != null) refreshTokens.revokeAllOthers(userId, currentFamilyId);
        else refreshTokens.revokeAllForUser(userId);
    }

    public UUID currentFamilyId(HttpServletRequest http) {
        return refreshTokens.resolveFamilyId(cookies.readRefreshCookie(http));
    }

    public List<RefreshTokenService.SessionView> activeSessions(UUID userId) {
        return refreshTokens.activeSessions(userId);
    }

    @Transactional
    public void revokeSession(UUID userId, UUID sessionId) {
        RefreshToken token = refreshTokens.byId(sessionId)
            .orElseThrow(() -> new ApiError(404, ErrorCode.NOT_FOUND, "Not found"));
        if (!refreshTokens.owns(userId, token)) {
            throw new ApiError(404, ErrorCode.NOT_FOUND, "Not found");
        }
        refreshTokens.revokeFamily(token.familyId);
    }

    @Transactional
    public void revokeOtherSessions(UUID userId, UUID currentFamilyId) {
        if (currentFamilyId != null) refreshTokens.revokeAllOthers(userId, currentFamilyId);
    }

    @Transactional(readOnly = true)
    public String exportCsv(UUID userId) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Spendy export - ").append(users.findById(userId).map(u -> u.email).orElse("")).append('\n');
        sb.append("type,category,date,amount_paisa,description\n");
        transactions.findByUserIdOrderByOccurredAtDesc(userId).forEach(t ->
            sb.append("expense,")
              .append(t.categoryId == null ? "Other" : categoryName(userId, t.categoryId)).append(",")
              .append(t.occurredAt).append(",").append(t.amountPaisa).append(",\"")
              .append(q(t.description)).append("\"\n"));
        return sb.toString();
    }

    /** Permanent purge in a single transaction. */
    @Transactional
    public void deleteAccount(UUID userId, UserDTOs.DeleteAccountReq req) {
        User user = users.findById(userId).orElseThrow(() -> new ApiError(404, ErrorCode.NOT_FOUND, "Not found"));
        if (!user.email.equalsIgnoreCase(req.confirmEmail().trim())) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("confirmEmail", "Type your email exactly to confirm deletion"));
        }
        transactions.deleteByUserId(userId);
        categories.deleteByUserId(userId);
        recoveryCodes.deleteByUserId(userId);
        groupService.purgeUserData(userId);
        refreshTokens.revokeAllForUser(userId);
        users.delete(user);
    }

    public void clearCookie(HttpServletResponse res) {
        cookies.clearRefreshCookie(res);
    }

    private String categoryName(UUID userId, UUID categoryId) {
        return transactions.findCategoryName(categoryId, userId).orElse("Other");
    }

    static String q(String value) {
        return value == null ? "" : value.replace("\"", "\"\"");
    }
}
