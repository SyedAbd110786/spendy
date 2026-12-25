package com.spendy.transaction;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class TransactionDTOs {
    private TransactionDTOs() {}

    public record TransactionRes(UUID id, long amountPaisa, UUID categoryId, String categoryName,
                                 LocalDate occurredAt, String paymentMethod,
                                 String description, String note, long rowVersion, Instant updatedAt) {}

    public record CreateReq(Long amountPaisa, UUID categoryId,
                            @com.spendy.common.validation.NotFutureDate LocalDate occurredAt,
                            String paymentMethod,
                            @jakarta.validation.constraints.NotBlank(message = "Enter a title") String description,
                            String note) {}

    public record UpdateReq(Long amountPaisa, UUID categoryId, LocalDate occurredAt, String paymentMethod,
                            String description, String note) {}

    public record MonthSummaryRes(String month, long totalPaisa, long count) {}

    public record ListRes(List<TransactionRes> transactions) {}
}
