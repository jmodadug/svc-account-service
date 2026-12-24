package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.auth.CurrentUserId;
import com.rideapp.auth.Roles;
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
    @PreAuthorize(Roles.ANY_USER)
    public UserResponse getProfile(@CurrentUserId UUID userId) {
        log.debug("Profile requested by user {}", userId);
        return profileService.getProfile(userId);
    }

    /** Fill in name (finishes sign-up) and/or email. Send only the fields to change. */
    @PatchMapping(ApiPaths.PROFILE)
    @PreAuthorize(Roles.ANY_USER)
    public UserResponse updateProfile(@CurrentUserId UUID userId,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(userId, request);
    }

    @GetMapping(ApiPaths.SAVED_PLACES)
    @PreAuthorize(Roles.ANY_USER)
    public List<SavedPlaceResponse> getSavedPlaces(@CurrentUserId UUID userId) {
        return profileService.getSavedPlaces(userId);
    }

    @PostMapping(ApiPaths.SAVED_PLACES)
    @PreAuthorize(Roles.ANY_USER)
    @ResponseStatus(HttpStatus.CREATED)
    public SavedPlaceResponse addSavedPlace(@CurrentUserId UUID userId,
                                            @Valid @RequestBody SavedPlaceRequest request) {
        return profileService.addSavedPlace(userId, request);
    }

    @DeleteMapping(ApiPaths.SAVED_PLACE_BY_ID)
    @PreAuthorize(Roles.ANY_USER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSavedPlace(@CurrentUserId UUID userId, @PathVariable("placeId") UUID placeId) {
        profileService.deleteSavedPlace(userId, placeId);
    }

    /** Apply to become a driver (plan defaults to COMMISSION). */
    @PostMapping(ApiPaths.DRIVER)
    @PreAuthorize(Roles.ANY_USER)
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse applyToDrive(@CurrentUserId UUID userId,
                                     @RequestBody(required = false) DriverApplicationRequest request) {
        return profileService.applyToDrive(userId, request == null ? null : request.plan());
    }

    @PutMapping(ApiPaths.DRIVER_PLAN)
    @PreAuthorize(Roles.ANY_USER)
    public UserResponse changePlan(@CurrentUserId UUID userId, @Valid @RequestBody ChangePlanRequest request) {
        return profileService.changePlan(userId, request.plan());
    }

    @GetMapping(ApiPaths.VEHICLES)
    @PreAuthorize(Roles.ANY_USER)
    public List<VehicleResponse> getVehicles(@CurrentUserId UUID userId) {
        return profileService.getVehicles(userId);
    }

    @PostMapping(ApiPaths.VEHICLES)
    @PreAuthorize(Roles.ANY_USER)
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse addVehicle(@CurrentUserId UUID userId, @Valid @RequestBody VehicleRequest request) {
        return profileService.addVehicle(userId, request);
    }
}
