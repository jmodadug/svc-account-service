package com.rideapp.account.entity;

import com.rideapp.account.enums.DocumentStatus;
import com.rideapp.account.enums.DocumentType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A file a driver uploaded (licence, insurance, photos) and its review result. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // JPA needs an empty constructor
@Table(name = "driver_documents")
public class DriverDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "driver_id", nullable = false, updatable = false)
    private UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 20, updatable = false)
    private DocumentType type;

    /** Where DocumentStorage keeps the file. Never sent to the apps. */
    @Column(name = "storage_key", nullable = false, length = 500, updatable = false)
    private String storageKey;

    @Column(name = "file_name", nullable = false, length = 255, updatable = false)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 100, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private DocumentStatus status = DocumentStatus.PENDING;

    @Column(name = "expires_at", updatable = false)
    private LocalDate expiresOn;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", length = 300)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public DriverDocument(UUID driverId, DocumentType type, String storageKey, String fileName, String contentType,
                          long sizeBytes, LocalDate expiresOn) {
        this.driverId = driverId;
        this.type = type;
        this.storageKey = storageKey;
        this.fileName = fileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.expiresOn = expiresOn;
    }

    public void approve(UUID adminId, Instant now) {
        status = DocumentStatus.APPROVED;
        reviewedBy = adminId;
        reviewedAt = now;
        rejectionReason = null;
    }

    public void reject(UUID adminId, String reason, Instant now) {
        status = DocumentStatus.REJECTED;
        reviewedBy = adminId;
        reviewedAt = now;
        rejectionReason = reason;
    }

    /** A newer upload of the same type takes over. */
    public void replace() {
        status = DocumentStatus.REPLACED;
    }

    public boolean isExpired(LocalDate today) {
        return expiresOn != null && expiresOn.isBefore(today);
    }
}
