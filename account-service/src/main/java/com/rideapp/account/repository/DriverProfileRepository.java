package com.rideapp.account.repository;

import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.enums.ApprovalStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DriverProfileRepository extends JpaRepository<DriverProfile, UUID> {

    /** Admin review queue; the caller's Pageable sorts it (oldest application first). */
    Page<DriverProfile> findByApprovalStatus(ApprovalStatus status, Pageable pageable);
}
