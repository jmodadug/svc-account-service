package com.rideapp.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** Rider-only data. One row per user, created at sign-up. */
@Entity
@Table(name = "rider_profiles")
public class RiderProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "rating_avg", precision = 3, scale = 2)
    private BigDecimal ratingAvg;

    @Column(name = "trip_count", nullable = false)
    private int tripCount;

    protected RiderProfile() {
    }

    public RiderProfile(UUID userId) {
        this.userId = userId;
    }

    public UUID getUserId() { return userId; }
    public BigDecimal getRatingAvg() { return ratingAvg; }
    public int getTripCount() { return tripCount; }
}
