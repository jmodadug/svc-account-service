package com.rideapp.account.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Body of PATCH /v1/profile. Send only the fields to change. */
public record UpdateProfileRequest(
        @Size(max = UpdateProfileRequest.MAX_NAME_LENGTH) String name,
        @Email @Size(max = 254) String email) {

    public static final int MAX_NAME_LENGTH = 80;
}
