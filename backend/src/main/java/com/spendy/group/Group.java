package com.spendy.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "groups")
public class Group {
    @Id
    public UUID id;
    public UUID ownerId;
    public String name;
    public String type; // HOSTEL | TRIP | STUDY | OTHER
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();
}
