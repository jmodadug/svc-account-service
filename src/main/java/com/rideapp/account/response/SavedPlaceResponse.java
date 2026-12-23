package com.rideapp.account.response;

import java.util.UUID;

public record SavedPlaceResponse(UUID id, String label, String address, double lat, double lng) {
}
