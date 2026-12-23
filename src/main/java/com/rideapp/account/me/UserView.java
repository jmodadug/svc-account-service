package com.rideapp.account.me;

import com.rideapp.account.driver.DriverProfile;
import com.rideapp.account.user.User;

import java.math.BigDecimal;
import java.util.UUID;

/** The signed-in user as the apps see them. driver is null for riders who never applied to drive. */
public record UserView(UUID id, String phone, String email, String name, String role, String status,
                       boolean profileComplete, DriverView driver) {

    public record DriverView(String plan, String approvalStatus, BigDecimal rating, int tripCount) {
        static DriverView of(DriverProfile d) {
            return d == null ? null
                    : new DriverView(d.getPlan().name(), d.getApprovalStatus().name(), d.getRatingAvg(), d.getTripCount());
        }
    }

    public static UserView of(User u, DriverProfile driver) {
        return new UserView(u.getId(), u.getPhone(), u.getEmail(), u.getName(), u.getRole().name(),
                u.getStatus().name(), u.isProfileComplete(), DriverView.of(driver));
    }
}
