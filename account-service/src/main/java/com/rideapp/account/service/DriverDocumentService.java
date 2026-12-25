package com.rideapp.account.service;

import com.rideapp.account.constants.AppConstants;
import com.rideapp.account.entity.DriverDocument;
import com.rideapp.account.entity.DriverProfile;
import com.rideapp.account.enums.DocumentStatus;
import com.rideapp.account.enums.DocumentType;
import com.rideapp.account.exception.ApiException;
import com.rideapp.account.integration.storage.DocumentStorage;
import com.rideapp.account.mapper.ResponseMapper;
import com.rideapp.account.model.DriverDocumentResponse;
import com.rideapp.account.repository.DriverDocumentRepository;
import com.rideapp.account.repository.DriverProfileRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/** Driver side of document uploads: upload, list, download own files. */
@Service
public class DriverDocumentService {

    private final DriverDocumentRepository documentRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final DocumentStorage storage;
    private final Clock clock;

    public DriverDocumentService(DriverDocumentRepository documentRepository,
                                 DriverProfileRepository driverProfileRepository, DocumentStorage storage,
                                 Clock clock) {
        this.documentRepository = documentRepository;
        this.driverProfileRepository = driverProfileRepository;
        this.storage = storage;
        this.clock = clock;
    }

    /**
     * Saves a new document. An earlier upload of the same type that is still pending or was rejected
     * is marked REPLACED, so each type has one current document. An approved one is replaced too
     * (e.g. renewed insurance) and goes back to review.
     */
    @Transactional
    public DriverDocumentResponse upload(UUID driverId, DocumentType type, LocalDate expiresOn, MultipartFile file) {
        DriverProfile driver = driverProfileRepository.findById(driverId)
                .orElseThrow(() -> ApiException.forbidden("Apply to drive first"));
        validate(type, expiresOn, file);

        String storageKey;
        try (InputStream in = file.getInputStream()) {
            storageKey = storage.save(driverId, extension(file.getContentType()), in);
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read the uploaded file");
        }

        documentRepository.findByDriverIdAndTypeAndStatusIn(driverId, type,
                        EnumSet.of(DocumentStatus.PENDING, DocumentStatus.REJECTED, DocumentStatus.APPROVED))
                .forEach(DriverDocument::replace);

        DriverDocument doc = documentRepository.save(DriverDocument.builder()
                .driverId(driverId)
                .type(type)
                .storageKey(storageKey)
                .fileName(originalName(file))
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .expiresOn(type.expires() ? expiresOn : null)
                .build());
        driver.backToPending();
        return ResponseMapper.toDocumentResponse(doc);
    }

    public List<DriverDocumentResponse> list(UUID driverId) {
        if (!driverProfileRepository.existsById(driverId)) {
            throw ApiException.forbidden("Apply to drive first");
        }
        return documentRepository.findByDriverIdAndStatusNotOrderByCreatedAtDesc(driverId, DocumentStatus.REPLACED)
                .stream().map(ResponseMapper::toDocumentResponse).toList();
    }

    /** The driver's own file. */
    public StoredFile download(UUID driverId, UUID documentId) {
        DriverDocument doc = documentRepository.findById(documentId)
                .filter(d -> d.getDriverId().equals(driverId))
                .orElseThrow(() -> ApiException.notFound("Document"));
        return new StoredFile(storage.load(doc.getStorageKey()), doc.getContentType(), doc.getFileName());
    }

    private void validate(DocumentType type, LocalDate expiresOn, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Choose a file to upload");
        }
        if (file.getSize() > AppConstants.MAX_DOCUMENT_BYTES) {
            throw ApiException.badRequest("The file is too large (10 MB maximum)");
        }
        var allowed = type == DocumentType.PROFILE_PHOTO || type == DocumentType.VEHICLE_PHOTO
                ? AppConstants.PHOTO_CONTENT_TYPES : AppConstants.DOCUMENT_CONTENT_TYPES;
        if (file.getContentType() == null || !allowed.contains(file.getContentType())) {
            throw ApiException.badRequest(allowed.contains("application/pdf")
                    ? "Upload a JPEG, PNG or PDF file" : "Upload a JPEG or PNG photo");
        }
        if (type.expires()) {
            if (expiresOn == null) {
                throw ApiException.badRequest("Enter the expiry date shown on the document");
            }
            if (!expiresOn.isAfter(LocalDate.now(clock))) {
                throw ApiException.badRequest("This document has expired. Upload a current one");
            }
        }
    }

    private static String extension(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "application/pdf" -> ".pdf";
            default -> "";
        };
    }

    private static String originalName(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "document";
        }
        name = name.replaceAll("[\\\\/]", "_").strip();
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    /** A file ready to send back: its bytes, type and original name. */
    public record StoredFile(Resource resource, String contentType, String fileName) {
    }
}
