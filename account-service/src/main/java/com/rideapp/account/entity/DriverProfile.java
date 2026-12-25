package com.rideapp.account.entity;

import com.rideapp.account.enums.ApprovalStatus;
import com.rideapp.account.enums.DriverPlan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Driver-only data. Created when a user applies to drive; approved by an admin. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // JPA needs an empty constructor
@Table(name = "driver_profiles")
public class DriverProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    @Setter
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

    @Column(name = "applied_at", nullable = false, updatable = false)
    private Instant appliedAt = Instant.now();

    /** Admin who approved or rejected the application. */
    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "rejection_reason", length = 300)
    private String rejectionReason;

    public DriverProfile(UUID userId) {
        this.userId = userId;
    }

    public void approve(UUID adminId, Instant now) {
        approvalStatus = ApprovalStatus.APPROVED;
        approvedAt = now;
        reviewedBy = adminId;
        rejectionReason = null;
    }

    public void reject(UUID adminId, String reason) {
        approvalStatus = ApprovalStatus.REJECTED;
        approvedAt = null;
        reviewedBy = adminId;
        rejectionReason = reason;
    }

    /** A rejected driver who uploads a new document goes back into the review queue. */
    public void backToPending() {
        if (approvalStatus == ApprovalStatus.REJECTED) {
            approvalStatus = ApprovalStatus.PENDING;
            rejectionReason = null;
        }
    }
}
