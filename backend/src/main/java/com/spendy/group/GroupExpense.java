package com.spendy.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A shared group expense, split equally across all current group members. */
@Entity
@Table(name = "group_expenses")
public class GroupExpense {
    @Id
    public UUID id;
    public UUID groupId;
    public UUID paidBy;
    public long amountPaisa;
    public String category = "Other";
    public String description;
    public LocalDate occurredOn;
    public String paymentMethod = "Cash";
    public Instant createdAt = Instant.now();
}
