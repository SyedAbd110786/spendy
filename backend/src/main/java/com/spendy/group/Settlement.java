package com.spendy.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** A recorded payment between two members that reduces the payer's debt. */
@Entity
@Table(name = "settlements")
public class Settlement {
    @Id
    public UUID id;
    public UUID groupId;
    public UUID paidBy;
    public UUID paidTo;
    public long amountPaisa;
    public String method = "Cash";
    public String note;
    public Instant createdAt = Instant.now();
}
