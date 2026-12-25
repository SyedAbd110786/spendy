package com.spendy.user;

import java.util.List;
import java.util.UUID;

/** Request/response DTOs for auth and account lifecycle. */
public final class UserDTOs {
    private UserDTOs() {}

    public record RegisterReq(
        @jakarta.validation.constraints.NotBlank(message = "Enter your full name") String displayName,
        @jakarta.validation.constraints.Email(message = "Enter a valid email address") @jakarta.validation.constraints.NotBlank(message = "Enter your email address") String email,
        @jakarta.validation.constraints.NotBlank(message = "Enter a password") String password,
        String institution) {}

    public record LoginReq(
        @jakarta.validation.constraints.NotBlank(message = "Enter your email address") String email,
        @jakarta.validation.constraints.NotBlank(message = "Enter your password") String password) {}

    public record UserRes(UUID id, String email, String displayName, String institution, String currency) {}

    public record TokenRes(String accessToken, String csrfToken, long expiresIn, UserRes user) {}

    public record RegisterRes(TokenRes token, List<String> recoveryCodes) {}

    public record ProfileReq(String displayName, String institution) {}

    public record PasswordReq(@jakarta.validation.constraints.NotBlank(message = "Enter your current password") String currentPassword,
                              @jakarta.validation.constraints.NotBlank(message = "Enter a new password") String newPassword) {}

    public record RecoveryVerifyReq(String email,
                                    @jakarta.validation.constraints.NotBlank(message = "Enter a recovery code") String code) {}

    public record RecoveryResetReq(@jakarta.validation.constraints.NotBlank(message = "Enter a new password") String newPassword) {}

    public record DeleteAccountReq(@jakarta.validation.constraints.NotBlank(message = "Type your email to confirm") String confirmEmail) {}

    public record SimpleRes(String message) {}
}
