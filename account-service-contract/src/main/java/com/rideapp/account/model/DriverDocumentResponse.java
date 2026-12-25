package com.rideapp.account.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** An uploaded driver document and where it stands in review. */
public record DriverDocumentResponse(UUID id, String type, String status, String fileName, String contentType,
                                     long sizeBytes, LocalDate expiresOn, String rejectionReason,
                                     Instant uploadedAt, Instant reviewedAt) {
}
