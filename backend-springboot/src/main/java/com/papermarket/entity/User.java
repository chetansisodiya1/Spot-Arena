package com.papermarket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "users_auth_subject_idx", columnNames = "auth_subject"),
                @UniqueConstraint(name = "users_email_idx", columnNames = "email"),
                @UniqueConstraint(name = "users_username_idx", columnNames = "username")
        })
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "char(36)")
    public UUID id;

    @Column(nullable = false)
    public String authSubject;

    @Column(nullable = false)
    public String email;

    @Column(nullable = false)
    public String username;

    public String displayName;
    public String avatarUrl;
    public String bio;
    public String country;

    @Column(nullable = false)
    public String timezone = "UTC";

    @Column(nullable = false)
    public String status = "active";

    @Column(columnDefinition = "datetime(6)")
    public Instant emailVerifiedAt;

    @Column(nullable = false)
    public String profileVisibility = "private";

    @Column(columnDefinition = "datetime(6)")
    public Instant usernameConfirmedAt;

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant createdAt = Instant.now();

    @Column(nullable = false, columnDefinition = "datetime(6)")
    public Instant updatedAt = Instant.now();

    @Column(columnDefinition = "datetime(6)")
    public Instant lastLoginAt;

    @Column(columnDefinition = "datetime(6)")
    public Instant deletedAt;
}
