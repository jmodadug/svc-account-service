package com.rideapp.account.enums;

public enum DocumentStatus {
    PENDING, APPROVED, REJECTED,
    /** An older upload of the same type that a newer upload replaced. */
    REPLACED
}
