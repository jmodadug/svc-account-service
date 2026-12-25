package com.rideapp.account.model;

import com.rideapp.account.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Body of PATCH /v1/profile. Send only the fields to change.
 * First and last name finish sign-up; gender is optional.
 */
public record UpdateProfileRequest(
        @Size(max = UpdateProfileRequest.MAX_NAME_LENGTH) String firstName,
        @Size(max = UpdateProfileRequest.MAX_NAME_LENGTH) String lastName,
        @Email @Size(max = 254) String email,
        Gender gender) {

    public static final int MAX_NAME_LENGTH = 40;
}
