package com.rideapp.account.integration.storage;

import org.springframework.core.io.Resource;

import java.io.InputStream;
import java.util.UUID;

/**
 * Keeps uploaded driver documents. LocalDocumentStorage writes to a folder for now;
 * an S3 version replaces it before launch without changing the services.
 */
public interface DocumentStorage {

    /** Saves the file and returns its storage key. */
    String save(UUID driverId, String extension, InputStream content);

    Resource load(String storageKey);
}
