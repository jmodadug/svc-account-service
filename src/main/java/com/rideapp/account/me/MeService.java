package com.rideapp.account.me;

import com.rideapp.account.common.ApiException;
import com.rideapp.account.driver.DriverPlan;
import com.rideapp.account.driver.DriverProfile;
import com.rideapp.account.driver.DriverProfileRepository;
import com.rideapp.account.driver.Vehicle;
import com.rideapp.account.driver.VehicleRepository;
import com.rideapp.account.driver.VehicleType;
import com.rideapp.account.place.SavedPlace;
import com.rideapp.account.place.SavedPlaceRepository;
import com.rideapp.account.user.User;
import com.rideapp.account.user.UserRepository;
import com.rideapp.account.user.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Everything a signed-in user can do to their own account. */
@Service
public class MeService {
    static final int MAX_SAVED_PLACES = 10;
    static final int OLDEST_VEHICLE_AGE_YEARS = 15;

    private final UserRepository users;
    private final DriverProfileRepository drivers;
    private final VehicleRepository vehicles;
    private final SavedPlaceRepository places;
    private final Clock clock;

    public MeService(UserRepository users, DriverProfileRepository drivers, VehicleRepository vehicles,
                     SavedPlaceRepository places, Clock clock) {
        this.users = users;
        this.drivers = drivers;
        this.vehicles = vehicles;
        this.places = places;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserView get(UUID userId) {
        return UserView.of(user(userId), drivers.findById(userId).orElse(null));
    }

    @Transactional
    public UserView updateProfile(UUID userId, String name, String email) {
        User user = user(userId);
        if (name != null) {
            String clean = name.trim().replaceAll("\\s+", " ");
            if (clean.isEmpty()) {
                throw ApiException.badRequest("Please enter your name");
            }
            user.setName(clean);
        }
        if (email != null) {
            String clean = email.trim().toLowerCase(Locale.ROOT);
            if (clean.isEmpty()) {
                user.setEmail(null);
            } else {
                if (users.emailTakenByOther(clean, userId)) {
                    throw ApiException.conflict("That email is already used by another account");
                }
                user.setEmail(clean);
            }
        }
        return UserView.of(users.save(user), drivers.findById(userId).orElse(null));
    }

    // ------------------------------------------------------------------ saved places

    @Transactional(readOnly = true)
    public List<SavedPlace> places(UUID userId) {
        return places.findByUserIdOrderByCreatedAtAsc(userId);
    }

    @Transactional
    public SavedPlace addPlace(UUID userId, String label, String address, double lat, double lng) {
        if (places.countByUserId(userId) >= MAX_SAVED_PLACES) {
            throw ApiException.badRequest("You can save up to " + MAX_SAVED_PLACES + " places");
        }
        return places.save(new SavedPlace(userId, label.trim(), address.trim(), lat, lng));
    }

    @Transactional
    public void deletePlace(UUID userId, UUID placeId) {
        SavedPlace place = places.findById(placeId)
                .filter(p -> p.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Saved place"));
        places.delete(place);
    }

    // ------------------------------------------------------------------ driving

    /** Starts a driver application. An admin approves it after documents and checks. */
    @Transactional
    public UserView applyToDrive(UUID userId, DriverPlan plan) {
        User user = user(userId);
        if (!user.isProfileComplete()) {
            throw ApiException.badRequest("Add your name before applying to drive");
        }
        if (drivers.existsById(userId)) {
            throw ApiException.conflict("You have already applied to drive");
        }
        DriverProfile profile = new DriverProfile(userId);
        if (plan != null) {
            profile.setPlan(plan);
        }
        drivers.save(profile);
        if (user.getRole() == UserRole.RIDER) {
            user.setRole(UserRole.DRIVER);
            users.save(user);
        }
        return UserView.of(user, profile);
    }

    @Transactional
    public UserView changePlan(UUID userId, DriverPlan plan) {
        DriverProfile profile = driver(userId);
        profile.setPlan(plan);
        return UserView.of(user(userId), drivers.save(profile));
    }

    @Transactional(readOnly = true)
    public List<Vehicle> vehicles(UUID userId) {
        driver(userId);
        return vehicles.findByDriverIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public Vehicle addVehicle(UUID userId, String make, String model, int year, String color, String rawPlate,
                              VehicleType type) {
        driver(userId);
        int thisYear = Year.now(clock).getValue();
        if (year < thisYear - OLDEST_VEHICLE_AGE_YEARS || year > thisYear + 1) {
            throw ApiException.badRequest("Vehicle must be from " + (thisYear - OLDEST_VEHICLE_AGE_YEARS)
                    + " or newer");
        }
        String plate = rawPlate.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (vehicles.existsByPlate(plate)) {
            throw ApiException.conflict("A vehicle with that plate is already registered");
        }
        return vehicles.save(new Vehicle(userId, make.trim(), model.trim(), year, color.trim(), plate, type));
    }

    private User user(UUID userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
    }

    private DriverProfile driver(UUID userId) {
        return drivers.findById(userId)
                .orElseThrow(() -> ApiException.forbidden("Apply to drive first"));
    }
}
