package com.spendy.group;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GroupExpenseRepository extends JpaRepository<GroupExpense, UUID> {
    List<GroupExpense> findByGroupIdOrderByOccurredOnDescCreatedAtDesc(UUID groupId);

    List<GroupExpense> findByPaidBy(UUID paidBy);

    void deleteByGroupId(UUID groupId);
}
