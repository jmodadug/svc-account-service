package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.util.Set;

/**
 * Driver document uploads under app.documents in application.yml.
 *
 * @param maxSize           largest file accepted, e.g. 10MB
 * @param contentTypes      file types accepted for licence, insurance and registration
 * @param photoContentTypes file types accepted for the vehicle and profile photos
 * @param localDir          folder where LocalDocumentStorage keeps files (S3 replaces it before launch)
 */
@ConfigurationProperties("app.documents")
public record DocumentProperties(DataSize maxSize, Set<String> contentTypes, Set<String> photoContentTypes,
                                 String localDir) {
}
