package com.rideapp.account.constants;

import java.util.Set;

/** Business limits in one place. Durations and secrets live in application.yml instead. */
public final class AppConstants {

    /** Login codes. */
    public static final int OTP_CODE_DIGITS = 6;
    public static final int OTP_MAX_CODES_PER_HOUR = 5;

    /** Profile limits. */
    public static final int MAX_SAVED_PLACES = 10;
    public static final int OLDEST_VEHICLE_AGE_YEARS = 15;

    /** Driver document uploads. */
    public static final long MAX_DOCUMENT_BYTES = 10L * 1024 * 1024;   // 10 MB
    public static final Set<String> DOCUMENT_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "application/pdf");
    public static final Set<String> PHOTO_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

    private AppConstants() {
    }
}
