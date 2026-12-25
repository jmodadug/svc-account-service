package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.model.ChangePlanRequest;
import com.rideapp.account.model.DriverApplicationRequest;
import com.rideapp.account.model.SavedPlaceRequest;
import com.rideapp.account.model.SavedPlaceResponse;
import com.rideapp.account.model.UpdateProfileRequest;
import com.rideapp.account.model.UserResponse;
import com.rideapp.account.model.VehicleRequest;
import com.rideapp.account.model.VehicleResponse;
import com.rideapp.account.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * The signed-in user's own account: profile, saved places, driver application and vehicles.
 * Until auth is integrated, the user id comes from the X-User-Id header; later it comes from the access token.
 */
@Slf4j
@RestController
@RequestMapping(path = ApiPaths.API_V1, produces = MediaType.APPLICATION_JSON_VALUE)
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Operation(summary = "Get the signed-in user's profile",
            description = "Includes driver details (plan, approval status) if the user has applied to drive.")
    @GetMapping(ApiPaths.PROFILE)
    public UserResponse getProfile(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        log.debug("Profile requested by user {}", userId);
        return profileService.getProfile(userId);
    }

    @Operation(summary = "Update name and/or email",
            description = "Send only the fields to change. Setting the name finishes sign-up for a new user.")
    @PatchMapping(ApiPaths.PROFILE)
    public UserResponse updateProfile(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(userId, request);
    }

    @Operation(summary = "List the user's saved places", description = "Home, work and other saved addresses.")
    @GetMapping(ApiPaths.SAVED_PLACES)
    public List<SavedPlaceResponse> getSavedPlaces(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        return profileService.getSavedPlaces(userId);
    }

    @Operation(summary = "Save a place", description = "Adds a place (e.g. Home, Work) to the user's saved places. Returns 201.")
    @PostMapping(ApiPaths.SAVED_PLACES)
    @ResponseStatus(HttpStatus.CREATED)
    public SavedPlaceResponse addSavedPlace(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                            @Valid @RequestBody SavedPlaceRequest request) {
        return profileService.addSavedPlace(userId, request);
    }

    @Operation(summary = "Delete a saved place", description = "Only the user's own places can be deleted. Returns 204 with no body.")
    @DeleteMapping(ApiPaths.SAVED_PLACE_BY_ID)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSavedPlace(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                 @PathVariable("placeId") UUID placeId) {
        profileService.deleteSavedPlace(userId, placeId);
    }

    @Operation(summary = "Apply to become a driver",
            description = "Creates a driver profile waiting for approval. Plan defaults to COMMISSION if not sent. Returns 201.")
    @PostMapping(ApiPaths.DRIVER)
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse applyToDrive(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                     @RequestBody(required = false) DriverApplicationRequest request) {
        return profileService.applyToDrive(userId, request == null ? null : request.plan());
    }

    @Operation(summary = "Change the driver's plan", description = "Switch between COMMISSION and PRO ($50/month).")
    @PutMapping(ApiPaths.DRIVER_PLAN)
    public UserResponse changePlan(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                   @Valid @RequestBody ChangePlanRequest request) {
        return profileService.changePlan(userId, request.plan());
    }

    @Operation(summary = "List the driver's vehicles")
    @GetMapping(ApiPaths.VEHICLES)
    public List<VehicleResponse> getVehicles(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        return profileService.getVehicles(userId);
    }

    @Operation(summary = "Add a vehicle", description = "Make, model, year, plate and ride type. Waits for approval. Returns 201.")
    @PostMapping(ApiPaths.VEHICLES)
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse addVehicle(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                      @Valid @RequestBody VehicleRequest request) {
        return profileService.addVehicle(userId, request);
    }
}
