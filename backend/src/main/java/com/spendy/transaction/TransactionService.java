package com.spendy.transaction;

import com.spendy.category.CategoryRepository;
import com.spendy.common.api.ApiError;
import com.spendy.common.api.ErrorCode;
import com.spendy.common.api.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TransactionService {
    static final List<String> METHODS = List.of("Cash", "JazzCash", "Easypaisa", "SadaPay", "Bank Transfer", "Debit Card", "Raast");
    private static final int PAGE_SIZE = 100;

    private final TransactionRepository repo;
    private final CategoryRepository categories;

    public TransactionService(TransactionRepository repo, CategoryRepository categories) {
        this.repo = repo;
        this.categories = categories;
    }

    public TransactionDTOs.TransactionRes toRes(Transaction t) {
        String categoryName = t.categoryId == null ? "Other"
            : repo.findCategoryName(t.categoryId, t.userId).orElse("Other");
        return new TransactionDTOs.TransactionRes(t.id, t.amountPaisa, t.categoryId, categoryName,
            t.occurredAt, t.paymentMethod, t.description, t.note, t.rowVersion, t.updatedAt);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(UUID userId, String month, UUID categoryId,
                                    String search, int page, int size) {
        LocalDate from = null;
        LocalDate to = null;
        if (month != null && !month.isBlank()) {
            LocalDate first = LocalDate.parse(month + "-01");
            from = first;
            to = first.plusMonths(1).minusDays(1);
        }
        if (search != null && search.isBlank()) search = null;
        if (size <= 0 || size > PAGE_SIZE) size = PAGE_SIZE;
        if (page < 1) page = 1;
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "occurredAt", "createdAt"));
        var spec = new TransactionSpecifications(userId, from, to, categoryId, search);
        var rows = repo.findAll(spec, pageable);
        Map<String, Object> meta = Map.of(
            "page", page, "size", size, "totalElements", rows.getTotalElements());
        return ApiResponseUtil.data(rows.getContent().stream().map(this::toRes).toList(), meta);
    }

    @Transactional(readOnly = true)
    public TransactionDTOs.TransactionRes get(UUID userId, UUID id) {
        return toRes(find(userId, id));
    }

    /** Current-month total and count for the Personal Expenses summary card. */
    @Transactional(readOnly = true)
    public TransactionDTOs.MonthSummaryRes monthSummary(UUID userId) {
        YearMonth current = YearMonth.now();
        LocalDate from = current.atDay(1);
        LocalDate to = current.atEndOfMonth();
        return new TransactionDTOs.MonthSummaryRes(current.toString(),
            repo.sumExpenses(userId, from, to),
            repo.countByUserIdAndDeletedAtIsNullAndOccurredAtBetween(userId, from, to));
    }

    @Transactional
    public TransactionDTOs.TransactionRes create(UUID userId, TransactionDTOs.CreateReq req) {
        Transaction t = new Transaction();
        t.id = UUID.randomUUID();
        t.userId = userId;
        t.clientMutationId = UUID.randomUUID();
        applyFields(t, req.amountPaisa(), req.categoryId(), req.occurredAt(),
            req.paymentMethod(), req.description(), req.note());
        t.occurredAtTs = t.occurredAt.atStartOfDay(ZoneOffset.UTC).toInstant();
        repo.save(t);
        return toRes(t);
    }

    @Transactional
    public TransactionDTOs.TransactionRes update(UUID userId, UUID id, TransactionDTOs.UpdateReq req) {
        Transaction t = find(userId, id);
        if (req.amountPaisa() != null && req.amountPaisa() <= 0) {
            throw new ApiError(422, ErrorCode.DOMAIN_RULE, "Enter an amount greater than 0");
        }
        if (req.occurredAt() != null && req.occurredAt().isAfter(LocalDate.now().plusDays(1))) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("occurredAt", "Date cannot be in the future"));
        }
        if (req.amountPaisa() != null) t.amountPaisa = req.amountPaisa();
        if (req.categoryId() != null) {
            validateCategory(userId, req.categoryId());
            t.categoryId = req.categoryId();
        }
        if (req.occurredAt() != null) {
            t.occurredAt = req.occurredAt();
            t.occurredAtTs = req.occurredAt().atStartOfDay(ZoneOffset.UTC).toInstant();
        }
        if (req.paymentMethod() != null) {
            requireMethod(req.paymentMethod());
            t.paymentMethod = req.paymentMethod();
        }
        if (req.description() != null && !req.description().isBlank()) t.description = req.description().trim();
        if (req.note() != null) t.note = req.note().isBlank() ? null : req.note().trim();
        t.rowVersion++;
        t.updatedAt = java.time.Instant.now();
        repo.save(t);
        return toRes(t);
    }

    @Transactional
    public TransactionDTOs.TransactionRes delete(UUID userId, UUID id) {
        Transaction t = find(userId, id);
        t.deletedAt = java.time.Instant.now();
        t.rowVersion++;
        t.updatedAt = t.deletedAt;
        repo.save(t);
        return toRes(t);
    }

    Transaction find(UUID userId, UUID id) {
        Transaction t = repo.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Not found"));
        if (t.deletedAt != null) throw new ResourceNotFoundException("Not found");
        return t;
    }

    private void applyFields(Transaction t, Long amountPaisa, UUID categoryId,
                             LocalDate occurredAt, String paymentMethod, String description, String note) {
        if (amountPaisa == null || amountPaisa <= 0) {
            throw new ApiError(422, ErrorCode.DOMAIN_RULE, "Enter an amount greater than 0");
        }
        requireMethod(paymentMethod == null ? "Cash" : paymentMethod);
        if (description == null || description.isBlank()) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("description", "Enter a title"));
        }
        validateCategory(t.userId, categoryId);
        t.amountPaisa = amountPaisa;
        t.categoryId = categoryId;
        t.occurredAt = occurredAt != null ? occurredAt : LocalDate.now();
        t.paymentMethod = paymentMethod == null || paymentMethod.isBlank() ? "Cash" : paymentMethod;
        t.description = description.trim();
        t.note = note == null || note.isBlank() ? null : note.trim();
    }

    void validateCategory(UUID userId, UUID categoryId) {
        if (categoryId == null) return;
        if (categories.findByIdAndUserId(categoryId, userId).isEmpty()) {
            throw new ApiError(404, ErrorCode.NOT_FOUND, "Not found");
        }
    }

    void requireMethod(String method) {
        if (!METHODS.contains(method)) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("paymentMethod", "Choose one of the approved payment methods"));
        }
    }
}
