package com.rideapp.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** A one-time login code sent by SMS. Only its hash is stored. */
@Entity
@Table(name = "otp_codes")
public class OtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "attempts_left", nullable = false)
    private int attemptsLeft;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean consumed;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected OtpCode() {
    }

    public OtpCode(String phone, String codeHash, int attempts, Instant createdAt, Instant expiresAt) {
        this.phone = phone;
        this.codeHash = codeHash;
        this.attemptsLeft = attempts;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isUsable(Instant now) {
        return !consumed && attemptsLeft > 0 && now.isBefore(expiresAt);
    }

    /** Records a wrong guess; the code dies when no tries are left. */
    public void recordFailedAttempt() {
        attemptsLeft--;
        if (attemptsLeft <= 0) {
            consumed = true;
        }
    }

    public void consume() {
        consumed = true;
    }

    public String getPhone() { return phone; }
    public String getCodeHash() { return codeHash; }
    public int getAttemptsLeft() { return attemptsLeft; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isConsumed() { return consumed; }
    public Instant getCreatedAt() { return createdAt; }
}
