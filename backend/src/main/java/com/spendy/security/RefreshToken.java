package com.spendy.security;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
    @Id
    public UUID id;
    public UUID userId;
    public UUID familyId;
    public String tokenHash;
    public String csrfHash;
    public String deviceLabel;
    public String userAgent;
    public Instant lastUsedAt;
    public Instant expiresAt;
    public Instant revokedAt;
    public Instant createdAt;
}
