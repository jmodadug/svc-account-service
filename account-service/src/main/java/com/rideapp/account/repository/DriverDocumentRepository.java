package com.rideapp.account.repository;

import com.rideapp.account.entity.DriverDocument;
import com.rideapp.account.enums.DocumentStatus;
import com.rideapp.account.enums.DocumentType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DriverDocumentRepository extends JpaRepository<DriverDocument, UUID> {

    /** Current documents (not replaced), newest first. */
    List<DriverDocument> findByDriverIdAndStatusNotOrderByCreatedAtDesc(UUID driverId, DocumentStatus status);

    List<DriverDocument> findByDriverIdAndTypeAndStatusIn(UUID driverId, DocumentType type,
                                                          Collection<DocumentStatus> statuses);

    int countByDriverIdAndStatus(UUID driverId, DocumentStatus status);
}
