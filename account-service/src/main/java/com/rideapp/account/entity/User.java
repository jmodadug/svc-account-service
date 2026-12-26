package com.rideapp.account.entity;

import com.rideapp.account.enums.Gender;
import com.rideapp.account.enums.UserRole;
import com.rideapp.account.enums.UserStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Everyone who signs in: riders, drivers and admins. */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // JPA needs an empty constructor; the app uses builder()
@AllArgsConstructor(access = AccessLevel.PRIVATE)    // used only by the builder
@Table(name = "users")
public class User {

    /** Optimistic locking: saving a stale copy of this row fails with 409 instead of overwriting. */
    @Version
    private Long version;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Column(length = 254)
    @Setter
    private String email;

    @Column(name = "first_name", length = 40)
    @Setter
    private String firstName;

    @Column(name = "last_name", length = 40)
    @Setter
    private String lastName;

    /** Optional. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    @Setter
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Setter
    @Builder.Default
    private UserRole role = UserRole.RIDER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Setter
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    /** True once the user has told us their first and last name (sign-up finished). */
    public boolean isProfileComplete() {
        return firstName != null && !firstName.isBlank() && lastName != null && !lastName.isBlank();
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
