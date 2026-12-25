package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Profile limits under app.profile in application.yml.
 *
 * @param maxSavedPlaces        saved places (Home, Work...) per user
 * @param oldestVehicleAgeYears oldest car a driver may add, in years
 */
@ConfigurationProperties("app.profile")
public record ProfileProperties(int maxSavedPlaces, int oldestVehicleAgeYears) {
}
