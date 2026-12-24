package com.rideapp.account.model.response;

import java.util.UUID;

/** The signed-in user as the apps see them. driver is null for riders who never applied to drive. */
public record UserResponse(UUID id, String phone, String email, String name, String role, String status,
                           boolean profileComplete, DriverResponse driver) {
}
