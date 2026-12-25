package com.spendy.transaction;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {
    Optional<Transaction> findByIdAndUserId(UUID id, UUID userId);

    @Query(value = """
        select coalesce(sum(amount_paisa), 0) from transactions
        where user_id = :userId and deleted_at is null
          and (CAST(:from AS date) is null or occurred_at >= CAST(:from AS date))
          and (CAST(:to AS date) is null or occurred_at <= CAST(:to AS date))
        """, nativeQuery = true)
    long sumExpenses(@Param("userId") UUID userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
        select c.name from com.spendy.category.Category c
        where c.id = :categoryId and c.userId = :userId
        """)
    Optional<String> findCategoryName(@Param("categoryId") UUID categoryId, @Param("userId") UUID userId);

    long countByUserIdAndDeletedAtIsNullAndOccurredAtBetween(UUID userId, LocalDate from, LocalDate to);

    List<Transaction> findTop4ByUserIdAndDeletedAtIsNullOrderByOccurredAtDescCreatedAtDesc(UUID userId, Pageable pageable);

    List<Transaction> findByUserIdAndDeletedAtIsNullAndOccurredAtBetween(UUID userId, LocalDate from, LocalDate to);

    List<Transaction> findByUserIdOrderByOccurredAtDesc(UUID userId);

    void deleteByUserId(UUID userId);
}
