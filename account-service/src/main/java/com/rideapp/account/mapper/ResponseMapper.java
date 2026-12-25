package com.rideapp.account.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import com.rideapp.account.entity.DriverDocument;
import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.entity.SavedPlace;
import com.rideapp.account.entity.User;
import com.rideapp.account.entity.Vehicle;
import com.rideapp.account.model.DriverDocumentResponse;
import com.rideapp.account.model.DriverResponse;
import com.rideapp.account.model.SavedPlaceResponse;
import com.rideapp.account.model.UserResponse;
import com.rideapp.account.model.VehicleResponse;

/** Turns entities into API responses. Entities never leave the service layer as-is. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)   // static helpers only
public final class ResponseMapper {

    public static UserResponse toUserResponse(User user, DriverProfile driver) {
        return new UserResponse(user.getId(), user.getPhone(), user.getEmail(), user.getFirstName(),
                user.getLastName(), user.getGender() == null ? null : user.getGender().name(),
                user.getRole().name(), user.getStatus().name(), user.isProfileComplete(), toDriverResponse(driver));
    }

    public static DriverResponse toDriverResponse(DriverProfile driver) {
        if (driver == null) {
            return null;
        }
        return new DriverResponse(driver.getPlan().name(), driver.getApprovalStatus().name(),
                driver.getRejectionReason(), driver.getRatingAvg(), driver.getTripCount());
    }

    public static SavedPlaceResponse toSavedPlaceResponse(SavedPlace place) {
        return new SavedPlaceResponse(place.getId(), place.getLabel(), place.getAddress(), place.getLat(),
                place.getLng());
    }

    public static DriverDocumentResponse toDocumentResponse(DriverDocument doc) {
        return new DriverDocumentResponse(doc.getId(), doc.getType().name(), doc.getStatus().name(), doc.getFileName(),
                doc.getContentType(), doc.getSizeBytes(), doc.getExpiresOn(), doc.getRejectionReason(),
                doc.getCreatedAt(), doc.getReviewedAt());
    }

    public static VehicleResponse toVehicleResponse(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getMake(), vehicle.getModel(), vehicle.getYear(),
                vehicle.getColor(), vehicle.getPlate(), vehicle.getVehicleType().name(), vehicle.isActive());
    }
}
