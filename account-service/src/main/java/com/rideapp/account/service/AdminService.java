package com.rideapp.account.service;

import lombok.RequiredArgsConstructor;
import com.rideapp.account.config.PagingProperties;
import com.rideapp.account.entity.DriverDocument;
import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.entity.User;
import com.rideapp.account.entity.Vehicle;
import com.rideapp.account.enums.ApprovalStatus;
import com.rideapp.account.enums.DocumentStatus;
import com.rideapp.account.enums.DocumentType;
import com.rideapp.account.enums.UserStatus;
import com.rideapp.account.exception.ApiException;
import com.rideapp.account.integration.storage.DocumentStorage;
import com.rideapp.account.mapper.ResponseMapper;
import com.rideapp.account.model.AdminDriverDetailResponse;
import com.rideapp.account.model.AdminDriverSummaryResponse;
import com.rideapp.account.model.DriverDocumentResponse;
import com.rideapp.account.model.PageResponse;
import com.rideapp.account.model.UserResponse;
import com.rideapp.account.repository.DriverDocumentRepository;
import com.rideapp.account.repository.DriverProfileRepository;
import com.rideapp.account.repository.UserRepository;
import com.rideapp.account.repository.VehicleRepository;
import com.rideapp.account.service.DriverDocumentService.StoredFile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Admin web: review driver applications and documents, suspend users. Every method checks the caller is ADMIN. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final DriverDocumentRepository documentRepository;
    private final VehicleRepository vehicleRepository;
    private final DocumentStorage storage;
    private final PagingProperties pagingProperties;
    private final Clock clock;

    // ------------------------------------------------------------------ driver applications

    public PageResponse<AdminDriverSummaryResponse> listDrivers(UUID adminId, ApprovalStatus status, Integer page,
                                                                Integer size) {
        requireAdmin(adminId);
        Page<DriverProfile> result = driverProfileRepository.findByApprovalStatus(status,
                pageRequest(page, size, Sort.by("appliedAt").ascending()));
        List<DriverProfile> drivers = result.getContent();
        Map<UUID, User> users = userRepository.findAllById(drivers.stream().map(DriverProfile::getUserId).toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        List<AdminDriverSummaryResponse> rows = drivers.stream().map(d -> {
            User u = users.get(d.getUserId());
            return new AdminDriverSummaryResponse(d.getUserId(), u.getFirstName(), u.getLastName(), u.getPhone(),
                    d.getPlan().name(), d.getApprovalStatus().name(), d.getAppliedAt(),
                    documentRepository.countByDriverIdAndStatus(d.getUserId(), DocumentStatus.PENDING));
        }).toList();
        return new PageResponse<>(rows, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    public AdminDriverDetailResponse getDriver(UUID adminId, UUID driverId) {
        requireAdmin(adminId);
        return detail(findDriver(driverId));
    }

    /** Approves only when every required document is approved and current, and a vehicle is added. */
    public AdminDriverDetailResponse approveDriver(UUID adminId, UUID driverId) {
        requireAdmin(adminId);
        DriverProfile driver = findDriver(driverId);
        List<String> missing = missing(driverId);
        if (!missing.isEmpty()) {
            throw ApiException.conflict("Not ready to approve: " + String.join("; ", missing));
        }
        driver.approve(adminId, Instant.now(clock));
        driverProfileRepository.save(driver);
        log.info("Admin {} approved driver {}", adminId, driverId);
        return detail(driver);
    }

    public AdminDriverDetailResponse rejectDriver(UUID adminId, UUID driverId, String reason) {
        requireAdmin(adminId);
        DriverProfile driver = findDriver(driverId);
        driver.reject(adminId, reason.trim());
        driverProfileRepository.save(driver);
        log.info("Admin {} rejected driver {}", adminId, driverId);
        return detail(driver);
    }

    // ------------------------------------------------------------------ documents

    public DriverDocumentResponse approveDocument(UUID adminId, UUID documentId) {
        requireAdmin(adminId);
        DriverDocument doc = findCurrentDocument(documentId);
        if (doc.isExpired(LocalDate.now(clock))) {
            throw ApiException.conflict("This document has expired; ask the driver to upload a current one");
        }
        doc.approve(adminId, Instant.now(clock));
        log.info("Admin {} approved document {}", adminId, documentId);
        return ResponseMapper.toDocumentResponse(documentRepository.save(doc));
    }

    public DriverDocumentResponse rejectDocument(UUID adminId, UUID documentId, String reason) {
        requireAdmin(adminId);
        DriverDocument doc = findCurrentDocument(documentId);
        doc.reject(adminId, reason.trim(), Instant.now(clock));
        log.info("Admin {} rejected document {}", adminId, documentId);
        return ResponseMapper.toDocumentResponse(documentRepository.save(doc));
    }

    public StoredFile downloadDocument(UUID adminId, UUID documentId) {
        requireAdmin(adminId);
        DriverDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> ApiException.notFound("Document"));
        return new StoredFile(storage.load(doc.getStorageKey()), doc.getContentType(), doc.getFileName());
    }

    // ------------------------------------------------------------------ users

    public UserResponse setUserStatus(UUID adminId, UUID userId, UserStatus status) {
        requireAdmin(adminId);
        if (adminId.equals(userId)) {
            throw ApiException.badRequest("You can't change your own account status");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (user.getStatus() == UserStatus.DELETED) {
            throw ApiException.conflict("This account was deleted");
        }
        user.setStatus(status);
        userRepository.save(user);
        log.info("Admin {} set user {} to {}", adminId, userId, status);
        return ResponseMapper.toUserResponse(user, driverProfileRepository.findById(userId).orElse(null));
    }

    // ------------------------------------------------------------------ helpers

    /** page from 0; size defaults to app.paging.default-size and is capped at app.paging.max-size. */
    private PageRequest pageRequest(Integer page, Integer size, Sort sort) {
        int p = page == null ? 0 : page;
        int s = size == null ? pagingProperties.defaultSize() : size;
        if (p < 0 || s < 1) {
            throw ApiException.badRequest("page must be 0 or more and size 1 or more");
        }
        return PageRequest.of(p, Math.min(s, pagingProperties.maxSize()), sort);
    }

    /** TEMPORARY until auth is integrated: the caller's role comes from the database, by the X-User-Id header. */
    private void requireAdmin(UUID adminId) {
        User admin = userRepository.findById(adminId).orElseThrow(() -> ApiException.forbidden("Admins only"));
        if (!admin.isAdmin() || admin.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.forbidden("Admins only");
        }
    }

    private DriverProfile findDriver(UUID driverId) {
        return driverProfileRepository.findById(driverId).orElseThrow(() -> ApiException.notFound("Driver"));
    }

    private DriverDocument findCurrentDocument(UUID documentId) {
        DriverDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> ApiException.notFound("Document"));
        if (doc.getStatus() == DocumentStatus.REPLACED) {
            throw ApiException.conflict("A newer upload replaced this document; review that one instead");
        }
        return doc;
    }

    private AdminDriverDetailResponse detail(DriverProfile driver) {
        UUID driverId = driver.getUserId();
        User user = userRepository.findById(driverId).orElseThrow(() -> ApiException.notFound("User"));
        List<DriverDocumentResponse> docs = documentRepository
                .findByDriverIdAndStatusNotOrderByCreatedAtDesc(driverId, DocumentStatus.REPLACED)
                .stream().map(ResponseMapper::toDocumentResponse).toList();
        List<String> missing = missing(driverId);
        return new AdminDriverDetailResponse(ResponseMapper.toUserResponse(user, driver),
                vehicleRepository.findByDriverIdOrderByCreatedAtDesc(driverId).stream()
                        .map(ResponseMapper::toVehicleResponse).toList(),
                docs, missing.isEmpty(), missing);
    }

    /** What still blocks approval, in plain words. Empty = ready. */
    private List<String> missing(UUID driverId) {
        LocalDate today = LocalDate.now(clock);
        Map<DocumentType, DriverDocument> current = documentRepository
                .findByDriverIdAndStatusNotOrderByCreatedAtDesc(driverId, DocumentStatus.REPLACED).stream()
                .collect(Collectors.toMap(DriverDocument::getType, Function.identity(), (newer, older) -> newer));
        List<String> missing = new ArrayList<>();
        for (DocumentType type : DocumentType.values()) {
            DriverDocument doc = current.get(type);
            if (doc == null) {
                missing.add(type.name() + " not uploaded");
            } else if (doc.isExpired(today)) {
                missing.add(type.name() + " expired");
            } else if (doc.getStatus() != DocumentStatus.APPROVED) {
                missing.add(type.name() + " " + doc.getStatus().name().toLowerCase());
            }
        }
        if (vehicleRepository.findByDriverIdOrderByCreatedAtDesc(driverId).stream().noneMatch(Vehicle::isActive)) {
            missing.add("no vehicle added");
        }
        return missing;
    }
}
