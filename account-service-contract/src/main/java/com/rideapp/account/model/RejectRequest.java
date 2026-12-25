package com.rideapp.account.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Why an admin rejected a document or a driver. Shown to the driver. */
public record RejectRequest(@NotBlank @Size(max = 300) String reason) {
}
