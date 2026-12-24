package com.rideapp.account.constants;

/** URL paths used by the controllers and the security rules. */
public final class ApiPaths {

    public static final String API_V1 = "/api/v1";

    public static final String AUTH = API_V1 + "/auth";
    public static final String AUTH_ALL = AUTH + "/**";
    public static final String OTP_SEND = "/otp/send";
    public static final String OTP_VERIFY = "/otp/verify";
    public static final String REFRESH = "/refresh";
    public static final String LOGOUT = "/logout";

    public static final String ME = API_V1 + "/me";
    public static final String SAVED_PLACES = "/saved-places";
    public static final String SAVED_PLACE_BY_ID = "/saved-places/{placeId}";
    public static final String DRIVER = "/driver";
    public static final String DRIVER_PLAN = "/driver/plan";
    public static final String VEHICLES = "/vehicles";

    public static final String ADMIN_ALL = API_V1 + "/admin/**";
    public static final String HEALTH_ALL = "/actuator/health/**";
    public static final String INFO = "/actuator/info";

    /** Swagger UI and the OpenAPI document (springdoc). */
    public static final String SWAGGER_UI = "/swagger-ui.html";
    public static final String SWAGGER_UI_ALL = "/swagger-ui/**";
    public static final String API_DOCS_ALL = "/v3/api-docs/**";

    private ApiPaths() {
    }
}
