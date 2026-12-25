package com.rideapp.account.repository;

import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.enums.ApprovalStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DriverProfileRepository extends JpaRepository<DriverProfile, UUID> {

    /** Admin review queue: oldest application first. */
    List<DriverProfile> findByApprovalStatusOrderByAppliedAtAsc(ApprovalStatus status);
}
