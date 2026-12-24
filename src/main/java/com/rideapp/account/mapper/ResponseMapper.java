package com.rideapp.account.mapper;

import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.entity.SavedPlace;
import com.rideapp.account.entity.User;
import com.rideapp.account.entity.Vehicle;
import com.rideapp.account.model.response.DriverResponse;
import com.rideapp.account.model.response.SavedPlaceResponse;
import com.rideapp.account.model.response.UserResponse;
import com.rideapp.account.model.response.VehicleResponse;

/** Turns entities into API responses. Entities never leave the service layer as-is. */
public final class ResponseMapper {

    private ResponseMapper() {
    }

    public static UserResponse toUserResponse(User user, DriverProfile driver) {
        return new UserResponse(user.getId(), user.getPhone(), user.getEmail(), user.getName(),
                user.getRole().name(), user.getStatus().name(), user.isProfileComplete(), toDriverResponse(driver));
    }

    public static DriverResponse toDriverResponse(DriverProfile driver) {
        if (driver == null) {
            return null;
        }
        return new DriverResponse(driver.getPlan().name(), driver.getApprovalStatus().name(), driver.getRatingAvg(),
                driver.getTripCount());
    }

    public static SavedPlaceResponse toSavedPlaceResponse(SavedPlace place) {
        return new SavedPlaceResponse(place.getId(), place.getLabel(), place.getAddress(), place.getLat(),
                place.getLng());
    }

    public static VehicleResponse toVehicleResponse(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getMake(), vehicle.getModel(), vehicle.getYear(),
                vehicle.getColor(), vehicle.getPlate(), vehicle.getVehicleType().name(), vehicle.isActive());
    }
}
