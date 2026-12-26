package com.rideapp.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/** Rider-only data. One row per user, created at sign-up. */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // JPA needs an empty constructor; the app uses builder()
@AllArgsConstructor(access = AccessLevel.PRIVATE)    // used only by the builder
@Table(name = "rider_profiles")
public class RiderProfile {

    /** Optimistic locking: saving a stale copy of this row fails with 409 instead of overwriting. */
    @Version
    private Long version;

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "rating_avg", precision = 3, scale = 2)
    private BigDecimal ratingAvg;

    @Column(name = "trip_count", nullable = false)
    private int tripCount;

}
