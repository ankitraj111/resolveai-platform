package com.resolveai.organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Multi-tenant customer support organization.
 */
@Entity
@Table(name = "organizations")
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 50)
    private String plan = "FREE";

    @Column(name = "daily_ai_quota", nullable = false)
    private int dailyAiQuota = 100;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Organization() {
    }

    public Organization(String name, String plan, int dailyAiQuota) {
        this.name = name;
        this.plan = plan;
        this.dailyAiQuota = dailyAiQuota;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPlan() {
        return plan;
    }

    public int getDailyAiQuota() {
        return dailyAiQuota;
    }

    public void setDailyAiQuota(int dailyAiQuota) {
        this.dailyAiQuota = dailyAiQuota;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
