package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.model.request.ChangePlanRequest;
import com.rideapp.account.model.request.DriverApplicationRequest;
import com.rideapp.account.model.request.SavedPlaceRequest;
import com.rideapp.account.model.request.UpdateProfileRequest;
import com.rideapp.account.model.request.VehicleRequest;
import com.rideapp.account.model.response.SavedPlaceResponse;
import com.rideapp.account.model.response.UserResponse;
import com.rideapp.account.model.response.VehicleResponse;
import com.rideapp.account.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
@RequestMapping(ApiPaths.ME)
public class ProfileController {

    private final ProfileService profileService;

    @Autowired
    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Operation(summary = "Get the signed-in user's profile, with driver details if they drive")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('RIDER', 'DRIVER', 'ADMIN')")
    public UserResponse getProfile(@AuthenticationPrincipal Jwt jwt) {
        log.debug("Profile requested by user {}", jwt.getSubject());
        return profileService.getProfile(userId(jwt));
    }

    /** Fill in name (finishes sign-up) and/or email. Send only the fields to change. */
    @PatchMapping
    public UserResponse updateProfile(@AuthenticationPrincipal Jwt jwt,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(userId(jwt), request);
    }

    @GetMapping(ApiPaths.SAVED_PLACES)
    public List<SavedPlaceResponse> getSavedPlaces(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getSavedPlaces(userId(jwt));
    }

    @PostMapping(ApiPaths.SAVED_PLACES)
    @ResponseStatus(HttpStatus.CREATED)
    public SavedPlaceResponse addSavedPlace(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody SavedPlaceRequest request) {
        return profileService.addSavedPlace(userId(jwt), request);
    }

    @DeleteMapping(ApiPaths.SAVED_PLACE_BY_ID)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSavedPlace(@AuthenticationPrincipal Jwt jwt, @PathVariable("placeId") UUID placeId) {
        profileService.deleteSavedPlace(userId(jwt), placeId);
    }

    /** Apply to become a driver (plan defaults to COMMISSION). */
    @PostMapping(ApiPaths.DRIVER)
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse applyToDrive(@AuthenticationPrincipal Jwt jwt,
                                     @RequestBody(required = false) DriverApplicationRequest request) {
        return profileService.applyToDrive(userId(jwt), request == null ? null : request.plan());
    }

    @PutMapping(ApiPaths.DRIVER_PLAN)
    public UserResponse changePlan(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePlanRequest request) {
        return profileService.changePlan(userId(jwt), request.plan());
    }

    @GetMapping(ApiPaths.VEHICLES)
    public List<VehicleResponse> getVehicles(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getVehicles(userId(jwt));
    }

    @PostMapping(ApiPaths.VEHICLES)
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse addVehicle(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody VehicleRequest request) {
        return profileService.addVehicle(userId(jwt), request);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
