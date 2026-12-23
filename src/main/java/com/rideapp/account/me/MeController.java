package com.rideapp.account.me;

import com.rideapp.account.driver.DriverPlan;
import com.rideapp.account.driver.Vehicle;
import com.rideapp.account.driver.VehicleType;
import com.rideapp.account.place.SavedPlace;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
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
@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    public record UpdateProfileRequest(@Size(max = 80) String name, @Email @Size(max = 254) String email) {
    }

    public record SavedPlaceRequest(
            @NotBlank @Size(max = 30) String label,
            @NotBlank @Size(max = 200) String address,
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) {
    }

    public record SavedPlaceView(UUID id, String label, String address, double lat, double lng) {
        static SavedPlaceView of(SavedPlace p) {
            return new SavedPlaceView(p.getId(), p.getLabel(), p.getAddress(), p.getLat(), p.getLng());
        }
    }

    public record DriverApplicationRequest(DriverPlan plan) {
    }

    public record PlanRequest(@NotNull DriverPlan plan) {
    }

    public record VehicleRequest(
            @NotBlank @Size(max = 40) String make,
            @NotBlank @Size(max = 40) String model,
            @NotNull Integer year,
            @NotBlank @Size(max = 20) String color,
            @NotBlank @Size(max = 12) String plate,
            @NotNull VehicleType vehicleType) {
    }

    public record VehicleView(UUID id, String make, String model, int year, String color, String plate,
                              String vehicleType, boolean active) {
        static VehicleView of(Vehicle v) {
            return new VehicleView(v.getId(), v.getMake(), v.getModel(), v.getYear(), v.getColor(), v.getPlate(),
                    v.getVehicleType().name(), v.isActive());
        }
    }

    private final MeService me;

    public MeController(MeService me) {
        this.me = me;
    }

    @GetMapping
    public UserView get(@AuthenticationPrincipal Jwt jwt) {
        return me.get(userId(jwt));
    }

    /** Fill in name (finishes sign-up) and/or email. Send only the fields to change. */
    @PatchMapping
    public UserView update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest body) {
        return me.updateProfile(userId(jwt), body.name(), body.email());
    }

    @GetMapping("/saved-places")
    public List<SavedPlaceView> places(@AuthenticationPrincipal Jwt jwt) {
        return me.places(userId(jwt)).stream().map(SavedPlaceView::of).toList();
    }

    @PostMapping("/saved-places")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedPlaceView addPlace(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SavedPlaceRequest body) {
        return SavedPlaceView.of(me.addPlace(userId(jwt), body.label(), body.address(), body.lat(), body.lng()));
    }

    @DeleteMapping("/saved-places/{placeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlace(@AuthenticationPrincipal Jwt jwt, @PathVariable("placeId") UUID placeId) {
        me.deletePlace(userId(jwt), placeId);
    }

    /** Apply to become a driver (plan defaults to COMMISSION). */
    @PostMapping("/driver")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView applyToDrive(@AuthenticationPrincipal Jwt jwt, @RequestBody(required = false)
                                 DriverApplicationRequest body) {
        return me.applyToDrive(userId(jwt), body == null ? null : body.plan());
    }

    @PutMapping("/driver/plan")
    public UserView changePlan(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PlanRequest body) {
        return me.changePlan(userId(jwt), body.plan());
    }

    @GetMapping("/vehicles")
    public List<VehicleView> vehicles(@AuthenticationPrincipal Jwt jwt) {
        return me.vehicles(userId(jwt)).stream().map(VehicleView::of).toList();
    }

    @PostMapping("/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleView addVehicle(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody VehicleRequest body) {
        return VehicleView.of(me.addVehicle(userId(jwt), body.make(), body.model(), body.year(), body.color(),
                body.plate(), body.vehicleType()));
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
