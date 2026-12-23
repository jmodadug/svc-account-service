package com.rideapp.account.repository;

import com.rideapp.account.entity.DriverProfile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DriverProfileRepository extends JpaRepository<DriverProfile, UUID> {
}
