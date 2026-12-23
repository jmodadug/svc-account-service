package com.rideapp.account.constants;

/** Business limits in one place. Durations and secrets live in application.yml instead. */
public final class AppConstants {

    /** Login codes. */
    public static final int OTP_CODE_DIGITS = 6;
    public static final int OTP_MAX_CODES_PER_HOUR = 5;

    /** Refresh tokens: random bytes before encoding. */
    public static final int REFRESH_TOKEN_BYTES = 32;

    /** JWT claim holding RIDER, DRIVER or ADMIN. */
    public static final String JWT_ROLE_CLAIM = "role";
    public static final String ROLE_PREFIX = "ROLE_";

    /** Profile limits. */
    public static final int MAX_NAME_LENGTH = 80;
    public static final int MAX_SAVED_PLACES = 10;
    public static final int OLDEST_VEHICLE_AGE_YEARS = 15;

    private AppConstants() {
    }
}
