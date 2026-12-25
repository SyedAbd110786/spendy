package com.spendy.group;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class GroupDTOs {
    private GroupDTOs() {}

    public record CreateReq(@NotBlank(message = "Enter a group name") String name,
                            @NotBlank(message = "Choose a group type") String type,
                            @NotEmpty(message = "Add at least one member") List<UUID> memberIds) {}

    public record MemberBrief(UUID userId, String displayName, String initials) {}

    public record GroupSummaryRes(UUID id, String name, String type, int memberCount,
                                  List<MemberBrief> members, int extraMemberCount,
                                  long myNetPaisa) {}

    public record GroupsRes(long youOwePaisa, long owedToYouPaisa, int activeCount,
                            List<GroupSummaryRes> groups) {}

    public record MemberRes(UUID userId, String displayName, String email, String initials,
                            String role, long netPaisa) {}

    public record ExpenseRes(UUID id, String description, String category, UUID paidById,
                             String paidByName, LocalDate occurredOn, long amountPaisa,
                             long mySharePaisa, boolean settled) {}

    public record GroupDetailRes(UUID id, String name, String type, int memberCount,
                                 long myBalancePaisa, String balanceSubtitle,
                                 List<MemberRes> members, List<ExpenseRes> expenses) {}

    public record AddExpenseReq(@NotNull(message = "Enter an amount") @Positive(message = "Enter an amount greater than 0") Long amountPaisa,
                                @NotBlank(message = "Enter a title") String description,
                                @NotBlank(message = "Choose a category") String category,
                                LocalDate occurredOn,
                                String paymentMethod) {}

    public record SettlementReq(@NotNull(message = "Choose who you are paying") UUID toUserId,
                                @NotNull(message = "Enter an amount") @Positive(message = "Enter an amount greater than 0") Long amountPaisa,
                                @NotBlank(message = "Choose a payment method") String method,
                                String note) {}

    public record UserSearchRes(UUID id, String displayName, String email, String initials) {}
}
