package com.spendy.transaction;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Dynamic filter for the personal expense list (all parts optional). */
public class TransactionSpecifications implements Specification<Transaction> {
    private final UUID userId;
    private final LocalDate from;
    private final LocalDate to;
    private final UUID categoryId;
    private final String search;

    public TransactionSpecifications(UUID userId, LocalDate from, LocalDate to, UUID categoryId, String search) {
        this.userId = userId;
        this.from = from;
        this.to = to;
        this.categoryId = categoryId;
        this.search = search;
    }

    @Override
    public Predicate toPredicate(jakarta.persistence.criteria.Root<Transaction> root,
                                 jakarta.persistence.criteria.CriteriaQuery<?> query,
                                 jakarta.persistence.criteria.CriteriaBuilder cb) {
        List<Predicate> where = new ArrayList<>();
        where.add(cb.equal(root.get("userId"), userId));
        where.add(cb.isNull(root.get("deletedAt")));
        if (from != null) where.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
        if (to != null) where.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
        if (categoryId != null) where.add(cb.equal(root.get("categoryId"), categoryId));
        if (search != null && !search.isBlank()) {
            String like = "%" + search.toLowerCase() + "%";
            where.add(cb.or(
                cb.like(cb.lower(root.get("description")), like),
                cb.like(cb.lower(cb.coalesce(root.get("note"), "")), like)));
        }
        return cb.and(where.toArray(new Predicate[0]));
    }
}
