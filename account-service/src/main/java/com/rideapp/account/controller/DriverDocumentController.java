package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.enums.DocumentType;
import com.rideapp.account.model.DriverDocumentResponse;
import com.rideapp.account.service.DriverDocumentService;
import com.rideapp.account.service.DriverDocumentService.StoredFile;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Driver app: upload licence, insurance, registration and photos for review. */
@RestController
@RequestMapping(path = ApiPaths.API_V1, produces = MediaType.APPLICATION_JSON_VALUE)
public class DriverDocumentController {

    private final DriverDocumentService documentService;

    public DriverDocumentController(DriverDocumentService documentService) {
        this.documentService = documentService;
    }

    @Operation(summary = "Upload a driver document",
            description = "Multipart form: type (LICENSE, INSURANCE, REGISTRATION, VEHICLE_PHOTO, PROFILE_PHOTO), "
                    + "file (JPEG, PNG or PDF; photos JPEG or PNG; 10 MB max) and expiresOn (yyyy-MM-dd, "
                    + "required for licence, insurance and registration). A new upload replaces the earlier one "
                    + "of the same type and waits for admin review. Returns 201.")
    @PostMapping(path = ApiPaths.DRIVER_DOCUMENTS, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DriverDocumentResponse upload(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                         @RequestParam("type") DocumentType type,
                                         @RequestParam(value = "expiresOn", required = false)
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiresOn,
                                         @RequestPart("file") MultipartFile file) {
        return documentService.upload(userId, type, expiresOn, file);
    }

    @Operation(summary = "List the driver's current documents", description = "Newest first, with review status.")
    @GetMapping(ApiPaths.DRIVER_DOCUMENTS)
    public List<DriverDocumentResponse> list(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId) {
        return documentService.list(userId);
    }

    @Operation(summary = "Download one of the driver's own documents")
    @GetMapping(path = ApiPaths.DRIVER_DOCUMENT_FILE, produces = MediaType.ALL_VALUE)
    public ResponseEntity<Resource> download(@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId,
                                             @PathVariable("documentId") UUID documentId) {
        return fileResponse(documentService.download(userId, documentId));
    }

    /** Sends a stored file with its type and original name. */
    static ResponseEntity<Resource> fileResponse(StoredFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(file.resource());
    }
}
