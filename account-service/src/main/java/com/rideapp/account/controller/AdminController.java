package com.rideapp.account.controller;

import lombok.RequiredArgsConstructor;
import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.enums.ApprovalStatus;
import com.rideapp.account.enums.UserStatus;
import com.rideapp.account.model.AdminDriverDetailResponse;
import com.rideapp.account.model.AdminDriverSummaryResponse;
import com.rideapp.account.model.DriverDocumentResponse;
import com.rideapp.account.model.PageResponse;
import com.rideapp.account.model.RejectRequest;
import com.rideapp.account.model.UserResponse;
import com.rideapp.account.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Admin web: review driver applications and documents, suspend users.
 * Until auth is integrated, X-User-Id must belong to a user with role ADMIN.
 */
@RestController
@RequestMapping(ApiPaths.ADMIN)
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @Operation(summary = "List driver applications",
            description = "Filter by status (default PENDING). Oldest first, with how many documents wait for review. "
                    + "Paged: page from 0, size default 20 (max 100).")
    @GetMapping(ApiPaths.ADMIN_DRIVERS)
    public PageResponse<AdminDriverSummaryResponse> listDrivers(
            @RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
            @RequestParam(value = "status", defaultValue = "PENDING") ApprovalStatus status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return adminService.listDrivers(adminId, status, page, size);
    }

    @Operation(summary = "Review one driver",
            description = "Profile, vehicles, current documents, and what still blocks approval.")
    @GetMapping(ApiPaths.ADMIN_DRIVER)
    public AdminDriverDetailResponse getDriver(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                               @PathVariable("driverId") UUID driverId) {
        return adminService.getDriver(adminId, driverId);
    }

    @Operation(summary = "Approve a driver",
            description = "Only when every required document is approved and current and a vehicle is added; "
                    + "otherwise 409 with what is missing.")
    @PostMapping(ApiPaths.ADMIN_DRIVER_APPROVE)
    public AdminDriverDetailResponse approveDriver(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                                   @PathVariable("driverId") UUID driverId) {
        return adminService.approveDriver(adminId, driverId);
    }

    @Operation(summary = "Reject a driver", description = "The reason is shown to the driver.")
    @PostMapping(ApiPaths.ADMIN_DRIVER_REJECT)
    public AdminDriverDetailResponse rejectDriver(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                                  @PathVariable("driverId") UUID driverId,
                                                  @Valid @RequestBody RejectRequest request) {
        return adminService.rejectDriver(adminId, driverId, request.reason());
    }

    @Operation(summary = "View a driver's document file")
    @GetMapping(ApiPaths.ADMIN_DOCUMENT_FILE)
    public ResponseEntity<Resource> downloadDocument(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                                     @PathVariable("documentId") UUID documentId) {
        return DriverDocumentController.fileResponse(adminService.downloadDocument(adminId, documentId));
    }

    @Operation(summary = "Approve a document", description = "Refused if the document has expired.")
    @PostMapping(ApiPaths.ADMIN_DOCUMENT_APPROVE)
    public DriverDocumentResponse approveDocument(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                                  @PathVariable("documentId") UUID documentId) {
        return adminService.approveDocument(adminId, documentId);
    }

    @Operation(summary = "Reject a document", description = "The reason is shown to the driver, who can upload a new one.")
    @PostMapping(ApiPaths.ADMIN_DOCUMENT_REJECT)
    public DriverDocumentResponse rejectDocument(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                                 @PathVariable("documentId") UUID documentId,
                                                 @Valid @RequestBody RejectRequest request) {
        return adminService.rejectDocument(adminId, documentId, request.reason());
    }

    @Operation(summary = "Suspend a user", description = "They can no longer log in. Admins can't suspend themselves.")
    @PostMapping(ApiPaths.ADMIN_USER_SUSPEND)
    public UserResponse suspendUser(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                    @PathVariable("userId") UUID userId) {
        return adminService.setUserStatus(adminId, userId, UserStatus.SUSPENDED);
    }

    @Operation(summary = "Reinstate a suspended user")
    @PostMapping(ApiPaths.ADMIN_USER_REINSTATE)
    public UserResponse reinstateUser(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID adminId,
                                      @PathVariable("userId") UUID userId) {
        return adminService.setUserStatus(adminId, userId, UserStatus.ACTIVE);
    }
}
