package com.rideapp.account.model.response;

import java.util.UUID;

public record VehicleResponse(UUID id, String make, String model, int year, String color, String plate,
                              String vehicleType, boolean active) {
}
