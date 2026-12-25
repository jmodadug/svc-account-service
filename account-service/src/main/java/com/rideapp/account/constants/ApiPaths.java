package com.rideapp.account.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * URL paths used by the controllers. One path per resource (a noun); the HTTP method says what happens:
 * GET reads, POST creates, PUT replaces, PATCH changes some fields, DELETE removes.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)   // static helpers only
public final class ApiPaths {

    public static final String API_V1 = "/v1";

    /** TEMPORARY until auth is integrated: the signed-in user's id, sent by the app after login. */
    public static final String USER_ID_HEADER = "X-User-Id";

    /** Ties log lines of one request together; sent back on every response. */
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    public static final String AUTH = API_V1 + "/auth";
    public static final String OTP_SEND = "/otp/send";
    public static final String OTP_VERIFY = "/otp/verify";

    public static final String PROFILE = "/profile";
    public static final String SAVED_PLACES = "/saved-places";
    public static final String SAVED_PLACE_BY_ID = "/saved-places/{placeId}";
    public static final String DRIVER = "/driver";
    public static final String DRIVER_PLAN = "/driver/plan";
    public static final String VEHICLES = "/vehicles";
    public static final String DRIVER_DOCUMENTS = "/driver/documents";
    public static final String DRIVER_DOCUMENT_FILE = "/driver/documents/{documentId}/file";

    /** Admin web only: every call needs an ADMIN user. */
    public static final String ADMIN = API_V1 + "/admin";
    public static final String ADMIN_DRIVERS = "/drivers";
    public static final String ADMIN_DRIVER = "/drivers/{driverId}";
    public static final String ADMIN_DRIVER_APPROVE = "/drivers/{driverId}/approve";
    public static final String ADMIN_DRIVER_REJECT = "/drivers/{driverId}/reject";
    public static final String ADMIN_DOCUMENT_FILE = "/documents/{documentId}/file";
    public static final String ADMIN_DOCUMENT_APPROVE = "/documents/{documentId}/approve";
    public static final String ADMIN_DOCUMENT_REJECT = "/documents/{documentId}/reject";
    public static final String ADMIN_USER_SUSPEND = "/users/{userId}/suspend";
    public static final String ADMIN_USER_REINSTATE = "/users/{userId}/reinstate";

}
