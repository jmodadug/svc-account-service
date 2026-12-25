package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.model.ChangePlanRequest;
import com.rideapp.account.model.DriverApplicationRequest;
import com.rideapp.account.model.SavedPlaceRequest;
import com.rideapp.account.model.UpdateProfileRequest;
import com.rideapp.account.model.VehicleRequest;
import com.rideapp.account.model.SavedPlaceResponse;
import com.rideapp.account.model.UserResponse;
import com.rideapp.account.model.VehicleResponse;
import com.rideapp.account.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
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

/** The signed-in user's own account. The user id always comes from the access token, never the request. */
@Slf4j
@RestController
@RequestMapping(ApiPaths.API_V1)
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Operation(summary = "Get the signed-in user's profile, with driver details if they drive")
    @GetMapping(path = ApiPaths.PROFILE, produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('')")
    public UserResponse getProfile(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        log.debug("Profile requested by user {}", userId);
        return profileService.getProfile(userId);
    }

    /** Fill in name (finishes sign-up) and/or email. Send only the fields to change. */
    @Operation(summary = "")
    @PatchMapping(path = ApiPaths.PROFILE_UPDATE, produces = MediaType.APPLICATION_JSON_VALUE)
    public UserResponse updateProfile(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(userId, request);
    }

    @Operation(summary = "")
    @GetMapping(path = ApiPaths.SAVED_PLACES, produces = MediaType.APPLICATION_JSON_VALUE)
    public List<SavedPlaceResponse> getSavedPlaces(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        return profileService.getSavedPlaces(userId);
    }

    @Operation(summary = "")
    @PostMapping(path = ApiPaths.SAVED_PLACES_UPDATE, produces = MediaType.APPLICATION_JSON_VALUE)
    public SavedPlaceResponse addSavedPlace(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                            @Valid @RequestBody SavedPlaceRequest request) {
        return profileService.addSavedPlace(userId, request);
    }

    @Operation(summary = "")
    @DeleteMapping(path = ApiPaths.SAVED_PLACE_BY_ID, produces = MediaType.APPLICATION_JSON_VALUE)
    public void deleteSavedPlace(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId, @PathVariable("placeId") UUID placeId) {
        profileService.deleteSavedPlace(userId, placeId);
    }

    /** Apply to become a driver (plan defaults to COMMISSION). */
    @Operation(summary = "")
    @PostMapping(path = ApiPaths.DRIVER, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse applyToDrive(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                     @RequestBody(required = false) DriverApplicationRequest request) {
        return profileService.applyToDrive(userId, request == null ? null : request.plan());
    }

    @Operation(summary = "")
    @PutMapping(ApiPaths.DRIVER_PLAN)
    public UserResponse changePlan(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId, @Valid @RequestBody ChangePlanRequest request) {
        return profileService.changePlan(userId, request.plan());
    }

    @Operation(summary = "")
    @GetMapping(ApiPaths.VEHICLES)
    public List<VehicleResponse> getVehicles(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        return profileService.getVehicles(userId);
    }

    @Operation(summary = "")
    @PostMapping(ApiPaths.VEHICLES)
    public VehicleResponse addVehicle(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId, @Valid @RequestBody VehicleRequest request) {
        return profileService.addVehicle(userId, request);
    }
}
