package com.spendy.user;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "recovery_codes")
public class RecoveryCode {
    @Id
    public UUID id;
    public UUID userId;
    public String codeHash;
    public Instant usedAt;
    public Instant createdAt;
}
