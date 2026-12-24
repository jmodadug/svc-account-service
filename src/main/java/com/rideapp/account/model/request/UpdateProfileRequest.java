package com.rideapp.account.model.request;

import com.rideapp.account.constants.AppConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Body of PATCH /api/v1/me. Send only the fields to change. */
public record UpdateProfileRequest(
        @Size(max = AppConstants.MAX_NAME_LENGTH) String name,
        @Email @Size(max = 254) String email) {
}
