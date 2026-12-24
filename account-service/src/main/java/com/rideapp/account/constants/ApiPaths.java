package com.rideapp.account.constants;

/** URL paths used by the controllers. Open paths and admin rules are in application.yml (rideapp.auth). */
public final class ApiPaths {

    public static final String API_V1 = "/v1";

    public static final String AUTH = API_V1 + "/auth";
    public static final String OTP_SEND = "/otp/send";
    public static final String OTP_VERIFY = "/otp/verify";
    public static final String REFRESH = "/refresh";
    public static final String LOGOUT = "/logout";

    public static final String PROFILE = "/profile";
    public static final String SAVED_PLACES = "/saved-places";
    public static final String SAVED_PLACE_BY_ID = "/saved-places/{placeId}";
    public static final String DRIVER = "/driver";
    public static final String DRIVER_PLAN = "/driver/plan";
    public static final String VEHICLES = "/vehicles";

    private ApiPaths() {
    }
}
