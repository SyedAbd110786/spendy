package com.spendy.transaction;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A personal expense. Group-shared spending lives in group_expenses. */
@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    public UUID id;
    public UUID userId;
    public UUID clientMutationId;
    public long amountPaisa;
    public UUID categoryId;
    public LocalDate occurredAt;
    public Instant occurredAtTs;
    public String paymentMethod;
    public String description;
    public String note;
    public long rowVersion = 1;
    public Instant deletedAt;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();
}
