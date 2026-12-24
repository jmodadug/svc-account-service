package com.rideapp.account.model.response;

import java.math.BigDecimal;

/** Driver part of a user: plan, approval and track record. */
public record DriverResponse(String plan, String approvalStatus, BigDecimal rating, int tripCount) {
}
