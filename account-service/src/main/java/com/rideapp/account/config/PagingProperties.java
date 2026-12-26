package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * List paging under app.paging in application.yml.
 *
 * @param defaultSize rows per page when the caller doesn't say
 * @param maxSize     most rows per page a caller may ask for
 */
@ConfigurationProperties("app.paging")
public record PagingProperties(int defaultSize, int maxSize) {
}
