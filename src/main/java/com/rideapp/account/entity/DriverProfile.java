package com.rideapp.account.entity;

import com.rideapp.account.enums.ApprovalStatus;
import com.rideapp.account.enums.DriverPlan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Driver-only data. Created when a user applies to drive; approved by an admin. */
@Entity
@Table(name = "driver_profiles")
public class DriverProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private DriverPlan plan = DriverPlan.COMMISSION;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 10)
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    @Column(name = "rating_avg", precision = 3, scale = 2)
    private BigDecimal ratingAvg;

    @Column(name = "trip_count", nullable = false)
    private int tripCount;

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected DriverProfile() {
    }

    public DriverProfile(UUID userId) {
        this.userId = userId;
    }

    public UUID getUserId() { return userId; }
    public DriverPlan getPlan() { return plan; }
    public void setPlan(DriverPlan plan) { this.plan = plan; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public BigDecimal getRatingAvg() { return ratingAvg; }
    public int getTripCount() { return tripCount; }
    public Instant getApprovedAt() { return approvedAt; }
}
