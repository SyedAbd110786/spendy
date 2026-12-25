package com.spendy.user;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    public UUID id;
    public String email;
    public String passwordHash;
    public String displayName;
    public String institution;
    public String currency = "PKR";
    public String theme = "system";
    public boolean privacyDiagnostics = false;
    public boolean emailVerified = false;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();
}
