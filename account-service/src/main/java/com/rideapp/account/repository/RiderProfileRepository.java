package com.rideapp.account.repository;

import com.rideapp.account.entity.RiderProfile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RiderProfileRepository extends JpaRepository<RiderProfile, UUID> {
}
