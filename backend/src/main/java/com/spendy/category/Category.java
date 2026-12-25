package com.spendy.category;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "categories")
public class Category {
    @Id
    public UUID id;
    public UUID userId;
    public String name;
    public String type; // EXPENSE | INCOME
    public String tileColour = "#eceff1";
    public String glyphColour = "#607078";
    public boolean isActive = true;
    public UUID clientMutationId;
    public long rowVersion = 1;
    public Instant deletedAt;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();
}
