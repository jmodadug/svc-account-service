package com.rideapp.account.repository;

import com.rideapp.account.entity.Vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByDriverIdOrderByCreatedAtDesc(UUID driverId);

    boolean existsByPlate(String plate);
}
