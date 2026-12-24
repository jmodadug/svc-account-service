package com.rideapp.account.model.request;

import com.rideapp.account.enums.DriverPlan;
import jakarta.validation.constraints.NotNull;

/** Body of PUT /api/v1/me/driver/plan. */
public record ChangePlanRequest(@NotNull DriverPlan plan) {
}
