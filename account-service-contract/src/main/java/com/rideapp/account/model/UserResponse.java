package com.rideapp.account.model;

import java.util.UUID;

/**
 * A user as the apps see them. profileComplete = first and last name are set.
 * driver is null for users who never applied to drive.
 */
public record UserResponse(UUID id, String phone, String email, String firstName, String lastName, String gender,
                           String role, String status, boolean profileComplete, DriverResponse driver) {
}
