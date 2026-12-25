package com.rideapp.account.model;

import java.math.BigDecimal;

/** Driver part of a user: plan, approval (with the reason if rejected) and track record. */
public record DriverResponse(String plan, String approvalStatus, String rejectionReason, BigDecimal rating,
                             int tripCount) {
}
