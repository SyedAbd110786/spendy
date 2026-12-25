package com.spendy.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findByUserIdAndDeletedAtIsNullOrderByTypeAscNameAsc(UUID userId);

    List<Category> findByUserIdOrderByTypeAscNameAsc(UUID userId);

    Optional<Category> findByIdAndUserId(UUID id, UUID userId);

    Optional<Category> findByUserIdAndClientMutationIdAndDeletedAtIsNull(UUID userId, UUID clientMutationId);

    boolean existsByUserIdAndNameIgnoreCaseAndTypeAndDeletedAtIsNull(UUID userId, String name, String type);

    @Query("select c from Category c where c.userId = ?1 and c.id = ?2 and c.deletedAt is null")
    Optional<Category> findLive(UUID userId, UUID id);

    void deleteByUserId(UUID userId);
}
