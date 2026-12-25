package com.spendy.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecoveryCodeRepository extends JpaRepository<RecoveryCode, UUID> {
    List<RecoveryCode> findByUsedAtIsNull();
    List<RecoveryCode> findByUserId(UUID userId);
    Optional<RecoveryCode> findTopByUserIdAndUsedAtIsNotNullOrderByUsedAtDesc(UUID userId);

    void deleteByUserId(UUID userId);
}
