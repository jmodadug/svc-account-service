package com.rideapp.account.service;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import com.rideapp.account.config.ProfileProperties;
import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.entity.SavedPlace;
import com.rideapp.account.entity.User;
import com.rideapp.account.entity.Vehicle;
import com.rideapp.account.enums.DriverPlan;
import com.rideapp.account.enums.UserRole;
import com.rideapp.account.exception.ApiException;
import com.rideapp.account.mapper.ResponseMapper;
import com.rideapp.account.repository.DriverProfileRepository;
import com.rideapp.account.repository.SavedPlaceRepository;
import com.rideapp.account.repository.UserRepository;
import com.rideapp.account.repository.VehicleRepository;
import com.rideapp.account.model.SavedPlaceRequest;
import com.rideapp.account.model.UpdateProfileRequest;
import com.rideapp.account.model.VehicleRequest;
import com.rideapp.account.model.SavedPlaceResponse;
import com.rideapp.account.model.UserResponse;
import com.rideapp.account.model.VehicleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Everything a signed-in user can do to their own account. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final VehicleRepository vehicleRepository;
    private final SavedPlaceRepository savedPlaceRepository;
    private final ProfileProperties profileProperties;
    private final Clock clock;

    public UserResponse getProfile(UUID userId) {
        return ResponseMapper.toUserResponse(findUser(userId), driverProfileRepository.findById(userId).orElse(null));
    }

    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        if (request.firstName() != null) {
            user.setFirstName(cleanName(request.firstName(), "first name"));
        }
        if (request.lastName() != null) {
            user.setLastName(cleanName(request.lastName(), "last name"));
        }
        if (request.gender() != null) {
            user.setGender(request.gender());
        }
        if (request.email() != null) {
            String email = request.email().trim().toLowerCase(Locale.ROOT);
            if (email.isEmpty()) {
                user.setEmail(null);
            } else {
                if (userRepository.emailTakenByOther(email, userId)) {
                    throw ApiException.conflict("That email is already used by another account");
                }
                user.setEmail(email);
            }
        }
        log.info("User {} updated profile fields {}", userId, changedFields(request));
        return ResponseMapper.toUserResponse(userRepository.save(user),
                driverProfileRepository.findById(userId).orElse(null));
    }

    // ------------------------------------------------------------------ saved places

    public List<SavedPlaceResponse> getSavedPlaces(UUID userId) {
        return savedPlaceRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(ResponseMapper::toSavedPlaceResponse)
                .toList();
    }

    public SavedPlaceResponse addSavedPlace(UUID userId, SavedPlaceRequest request) {
        int max = profileProperties.maxSavedPlaces();
        if (savedPlaceRepository.countByUserId(userId) >= max) {
            throw ApiException.badRequest("You can save up to " + max + " places");
        }
        SavedPlace place = SavedPlace.builder()
                .userId(userId)
                .label(request.label().trim())
                .address(request.address().trim())
                .lat(request.lat())
                .lng(request.lng())
                .build();
        SavedPlace saved = savedPlaceRepository.save(place);
        log.info("User {} saved place {}", userId, saved.getId());
        return ResponseMapper.toSavedPlaceResponse(saved);
    }

    public void deleteSavedPlace(UUID userId, UUID placeId) {
        SavedPlace place = savedPlaceRepository.findById(placeId)
                .filter(p -> p.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Saved place"));
        savedPlaceRepository.delete(place);
        log.info("User {} deleted saved place {}", userId, placeId);
    }

    // ------------------------------------------------------------------ driving

    /** Starts a driver application. An admin approves it after documents and checks. */
    @Transactional
    public UserResponse applyToDrive(UUID userId, DriverPlan plan) {
        User user = findUser(userId);
        if (!user.isProfileComplete()) {
            throw ApiException.badRequest("Add your first and last name before applying to drive");
        }
        if (driverProfileRepository.existsById(userId)) {
            throw ApiException.conflict("You have already applied to drive");
        }
        DriverProfile profile = DriverProfile.builder().userId(userId).build();
        if (plan != null) {
            profile.setPlan(plan);
        }
        driverProfileRepository.save(profile);
        log.info("User {} applied to drive (plan {})", userId, profile.getPlan());
        if (user.getRole() == UserRole.RIDER) {
            user.setRole(UserRole.DRIVER);
            userRepository.save(user);
        }
        return ResponseMapper.toUserResponse(user, profile);
    }

    public UserResponse changePlan(UUID userId, DriverPlan plan) {
        DriverProfile profile = findDriver(userId);
        profile.setPlan(plan);
        log.info("Driver {} changed plan to {}", userId, plan);
        return ResponseMapper.toUserResponse(findUser(userId), driverProfileRepository.save(profile));
    }

    public List<VehicleResponse> getVehicles(UUID userId) {
        findDriver(userId);
        return vehicleRepository.findByDriverIdOrderByCreatedAtDesc(userId).stream()
                .map(ResponseMapper::toVehicleResponse)
                .toList();
    }

    public VehicleResponse addVehicle(UUID userId, VehicleRequest request) {
        findDriver(userId);
        int thisYear = Year.now(clock).getValue();
        int oldestYear = thisYear - profileProperties.oldestVehicleAgeYears();
        if (request.year() < oldestYear || request.year() > thisYear + 1) {
            throw ApiException.badRequest("Vehicle must be from " + oldestYear + " or newer");
        }
        String plate = request.plate().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (vehicleRepository.existsByPlate(plate)) {
            throw ApiException.conflict("A vehicle with that plate is already registered");
        }
        Vehicle vehicle = Vehicle.builder()
                .driverId(userId)
                .make(request.make().trim())
                .model(request.model().trim())
                .year(request.year())
                .color(request.color().trim())
                .plate(plate)
                .vehicleType(request.vehicleType())
                .build();
        Vehicle saved = vehicleRepository.save(vehicle);
        log.info("Driver {} added vehicle {}", userId, saved.getId());
        return ResponseMapper.toVehicleResponse(saved);
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
    }

    private DriverProfile findDriver(UUID userId) {
        return driverProfileRepository.findById(userId)
                .orElseThrow(() -> ApiException.forbidden("Apply to drive first"));
    }

    /** Trims and collapses spaces; a name can't be blank once set. */
    private static String cleanName(String raw, String what) {
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw ApiException.badRequest("Please enter your " + what);
        }
        return name;
    }

    /** Names of the fields sent (never their values), for the log. */
    private static List<String> changedFields(UpdateProfileRequest request) {
        List<String> fields = new java.util.ArrayList<>();
        if (request.firstName() != null) fields.add("firstName");
        if (request.lastName() != null) fields.add("lastName");
        if (request.email() != null) fields.add("email");
        if (request.gender() != null) fields.add("gender");
        return fields;
    }
}
