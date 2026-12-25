package com.rideapp.account.model;

import java.time.Instant;
import java.util.UUID;

/** One row in the admin's list of driver applications. */
public record AdminDriverSummaryResponse(UUID driverId, String firstName, String lastName, String phone,
                                         String plan, String approvalStatus, Instant appliedAt,
                                         int documentsWaitingForReview) {
}
