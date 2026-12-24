package com.rideapp.account.model.request;

import com.rideapp.account.enums.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/v1/me/vehicles. */
public record VehicleRequest(
        @NotBlank @Size(max = 40) String make,
        @NotBlank @Size(max = 40) String model,
        @NotNull Integer year,
        @NotBlank @Size(max = 20) String color,
        @NotBlank @Size(max = 12) String plate,
        @NotNull VehicleType vehicleType) {
}
