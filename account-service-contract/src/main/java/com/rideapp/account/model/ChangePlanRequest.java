package com.rideapp.account.model;

import com.rideapp.account.enums.DriverPlan;
import jakarta.validation.constraints.NotNull;

/** Body of PUT /v1/driver/plan. */
public record ChangePlanRequest(@NotNull DriverPlan plan) {
}
