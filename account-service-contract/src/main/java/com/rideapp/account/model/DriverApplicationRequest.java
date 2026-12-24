package com.rideapp.account.model;

import com.rideapp.account.enums.DriverPlan;

/** Optional body of POST /v1/driver. Plan defaults to COMMISSION. */
public record DriverApplicationRequest(DriverPlan plan) {
}
