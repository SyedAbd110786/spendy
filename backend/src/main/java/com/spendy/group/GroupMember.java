package com.spendy.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "group_members")
public class GroupMember {
    @Id
    public UUID id;
    public UUID groupId;
    public UUID userId;
    public String role = "MEMBER"; // OWNER | MEMBER
    public Instant joinedAt = Instant.now();
}
