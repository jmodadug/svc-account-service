package com.rideapp.account.model;

import java.util.List;

/**
 * Everything an admin needs to review one driver.
 * readyToApprove = every required document is approved and not expired, and there is at least one vehicle.
 * missing lists what still stops approval, in plain words.
 */
public record AdminDriverDetailResponse(UserResponse user, List<VehicleResponse> vehicles,
                                        List<DriverDocumentResponse> documents, boolean readyToApprove,
                                        List<String> missing) {
}
