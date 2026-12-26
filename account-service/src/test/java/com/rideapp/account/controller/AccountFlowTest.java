package com.rideapp.account.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.rideapp.account.entity.User;
import com.rideapp.account.enums.UserRole;
import com.rideapp.account.repository.UserRepository;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through the HTTP API against a real PostgreSQL
 * (your local Postgres, a service container in CI). Each test uses a fresh phone number.
 */
@SpringBootTest(properties = "app.otp.expose-code=true")
class AccountFlowTest {

    /** TEMPORARY until auth is integrated: the app sends the logged-in user's id in this header. */
    private static final String USER_ID = "X-User-Id";

    @Autowired
    WebApplicationContext context;

    @Autowired
    UserRepository userRepository;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(com.rideapp.account.config.RequestLoggingFilter.class))
                .build();
    }

    @Test
    void newRiderSignsUpCompletesProfileAndSavesAPlace() throws Exception {
        String phone = randomPhone();
        String code = sendCode(phone);

        MvcResult login = mvc.perform(post("/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"code\":\"" + code + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newUser").value(true))
                .andExpect(jsonPath("$.user.role").value("RIDER"))
                .andExpect(jsonPath("$.user.profileComplete").value(false))
                .andReturn();
        String userId = JsonPath.read(login.getResponse().getContentAsString(), "$.user.id");

        mvc.perform(patch("/v1/profile").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"  Maya \",\"lastName\":\" Chen  Li \",\"gender\":\"FEMALE\","
                                + "\"email\":\"Maya." + phone.substring(2) + "@Example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Maya"))
                .andExpect(jsonPath("$.lastName").value("Chen Li"))
                .andExpect(jsonPath("$.gender").value("FEMALE"))
                .andExpect(jsonPath("$.email").value("maya." + phone.substring(2) + "@example.com"))
                .andExpect(jsonPath("$.profileComplete").value(true));

        MvcResult place = mvc.perform(post("/v1/saved-places").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\":\"Home\",\"address\":\"1 Dickson St, Fayetteville, AR\","
                                + "\"lat\":36.0662,\"lng\":-94.1606}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("Home"))
                .andReturn();
        String placeId = JsonPath.read(place.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/v1/saved-places").header(USER_ID, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(delete("/v1/saved-places/" + placeId).header(USER_ID, userId))
                .andExpect(status().isOk());
    }

    @Test
    void savedNameIsReturnedWithTheProfile() throws Exception {
        String phone = randomPhone();
        String userId = login(phone, sendCode(phone));
        mvc.perform(patch("/v1/profile").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"Sam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileComplete").value(false));   // last name still missing
        mvc.perform(patch("/v1/profile").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lastName\":\"Ortiz\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/v1/profile").header(USER_ID, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.firstName").value("Sam"))
                .andExpect(jsonPath("$.lastName").value("Ortiz"))
                .andExpect(jsonPath("$.profileComplete").value(true))
                // empty fields are left out of the JSON, not sent as null
                .andExpect(content().string(not(containsString("\"gender\""))))
                .andExpect(content().string(not(containsString("\"driver\""))));

        mvc.perform(patch("/v1/profile").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"gender\":\"ROBOT\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void wrongCodeCountsDownTries() throws Exception {
        String phone = randomPhone();
        String code = sendCode(phone);
        String wrong = code.equals("000000") ? "111111" : "000000";

        mvc.perform(post("/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"code\":\"" + wrong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("That code isn't right. 4 tries left."));

        // The right code still works afterwards.
        login(phone, code);
    }

    @Test
    void secondCodeTooSoonIsRefused() throws Exception {
        String phone = randomPhone();
        sendCode(phone);
        mvc.perform(post("/v1/auth/otp/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void riderAppliesToDriveAndAddsVehicle() throws Exception {
        String phone = randomPhone();
        String userId = login(phone, sendCode(phone));

        // Name is required first.
        mvc.perform(post("/v1/driver").header(USER_ID, userId))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/v1/profile").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"Alex\",\"lastName\":\"Rivera\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/v1/driver").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plan\":\"PRO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DRIVER"))
                .andExpect(jsonPath("$.driver.plan").value("PRO"))
                .andExpect(jsonPath("$.driver.approvalStatus").value("PENDING"));

        String plate = "T" + ThreadLocalRandom.current().nextInt(100000, 999999);
        mvc.perform(post("/v1/vehicles").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"make\":\"Toyota\",\"model\":\"Camry\",\"year\":2022,\"color\":\"Silver\","
                                + "\"plate\":\"" + plate.toLowerCase() + "\",\"vehicleType\":\"SEDAN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plate").value(plate));

        mvc.perform(get("/v1/vehicles").header(USER_ID, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void profileEndpointsNeedTheUserIdHeader() throws Exception {
        mvc.perform(get("/v1/profile")).andExpect(status().isBadRequest());
    }

    @Test
    void everyResponseCarriesARequestId() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(header().exists("X-Request-Id"));
        // an id sent by the caller (e.g. the API gateway) is kept, so logs of both match
        mvc.perform(get("/actuator/health").header("X-Request-Id", "gateway-1234-abcd"))
                .andExpect(header().string("X-Request-Id", "gateway-1234-abcd"));
        // anything odd is replaced, so it can't inject text into the logs
        mvc.perform(get("/actuator/health").header("X-Request-Id", "bad id\nfake log line"))
                .andExpect(header().string("X-Request-Id", not(containsString("fake"))));
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void apiDocsArePublic() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/profile']").exists());
    }

    // ------------------------------------------------------------------ helpers

    private String sendCode(String phone) throws Exception {
        MvcResult sent = mvc.perform(post("/v1/auth/otp/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(phone))
                .andReturn();
        return JsonPath.read(sent.getResponse().getContentAsString(), "$.devCode");
    }

    private MvcResult verify(String phone, String code) throws Exception {
        return mvc.perform(post("/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"code\":\"" + code + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
    }

    // ------------------------------------------------------------------ driver documents + admin review

    @Test
    void driverUploadsDocumentsAndAdminApproves() throws Exception {
        String driverId = newDriverWithVehicle();
        String adminId = newAdmin();

        // Licence without expiry date, or a PDF as profile photo, is refused.
        mvc.perform(upload(driverId, "LICENSE", null, "image/jpeg")).andExpect(status().isBadRequest());
        mvc.perform(upload(driverId, "PROFILE_PHOTO", null, "application/pdf")).andExpect(status().isBadRequest());
        mvc.perform(upload(driverId, "INSURANCE", LocalDate.now().minusDays(1).toString(), "application/pdf"))
                .andExpect(status().isBadRequest());

        String expiry = LocalDate.now().plusYears(1).toString();
        String licenseId = uploadedId(driverId, "LICENSE", expiry, "image/jpeg");
        uploadedId(driverId, "INSURANCE", expiry, "application/pdf");
        uploadedId(driverId, "REGISTRATION", expiry, "image/png");
        uploadedId(driverId, "VEHICLE_PHOTO", null, "image/jpeg");
        uploadedId(driverId, "PROFILE_PHOTO", null, "image/png");

        mvc.perform(get("/v1/driver/documents").header(USER_ID, driverId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        // The driver and the admin can both open the file.
        mvc.perform(get("/v1/driver/documents/" + licenseId + "/file").header(USER_ID, driverId))
                .andExpect(status().isOk());
        mvc.perform(get("/v1/admin/documents/" + licenseId + "/file").header(USER_ID, adminId))
                .andExpect(status().isOk());

        // Too early to approve the driver: documents are still pending.
        mvc.perform(post("/v1/admin/drivers/" + driverId + "/approve").header(USER_ID, adminId))
                .andExpect(status().isConflict());

        // Paged list: page 0, at most `size` rows, totals included; size is capped at app.paging.max-size.
        mvc.perform(get("/v1/admin/drivers?size=1").header(USER_ID, adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].documentsWaitingForReview").exists())
                .andExpect(jsonPath("$.totalElements").isNumber());
        mvc.perform(get("/v1/admin/drivers?size=5000").header(USER_ID, adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
        mvc.perform(get("/v1/admin/drivers?page=-1").header(USER_ID, adminId))
                .andExpect(status().isBadRequest());

        MvcResult detail = mvc.perform(get("/v1/admin/drivers/" + driverId).header(USER_ID, adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readyToApprove").value(false))
                .andExpect(jsonPath("$.vehicles.length()").value(1))
                .andReturn();
        java.util.List<String> docIds = JsonPath.read(detail.getResponse().getContentAsString(), "$.documents[*].id");
        for (String docId : docIds) {
            mvc.perform(post("/v1/admin/documents/" + docId + "/approve").header(USER_ID, adminId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("APPROVED"));
        }

        mvc.perform(post("/v1/admin/drivers/" + driverId + "/approve").header(USER_ID, adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readyToApprove").value(true))
                .andExpect(jsonPath("$.user.driver.approvalStatus").value("APPROVED"));
    }

    @Test
    void rejectedDocumentCanBeUploadedAgain() throws Exception {
        String driverId = newDriverWithVehicle();
        String adminId = newAdmin();
        String expiry = LocalDate.now().plusYears(1).toString();
        String first = uploadedId(driverId, "LICENSE", expiry, "image/jpeg");

        mvc.perform(post("/v1/admin/documents/" + first + "/reject").header(USER_ID, adminId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Photo is blurry\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Photo is blurry"));

        uploadedId(driverId, "LICENSE", expiry, "image/jpeg");
        mvc.perform(get("/v1/driver/documents").header(USER_ID, driverId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))          // the rejected one was replaced
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        // The replaced upload can't be reviewed any more.
        mvc.perform(post("/v1/admin/documents/" + first + "/approve").header(USER_ID, adminId))
                .andExpect(status().isConflict());
    }

    @Test
    void adminEndpointsNeedAnAdmin() throws Exception {
        String driverId = newDriverWithVehicle();
        mvc.perform(get("/v1/admin/drivers").header(USER_ID, driverId)).andExpect(status().isForbidden());
        mvc.perform(post("/v1/admin/users/" + driverId + "/suspend").header(USER_ID, driverId))
                .andExpect(status().isForbidden());
        mvc.perform(get("/v1/admin/drivers").header(USER_ID, UUID.randomUUID().toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminSuspendsAndReinstatesAUser() throws Exception {
        String phone = randomPhone();
        String userId = login(phone, sendCode(phone));
        String adminId = newAdmin();

        mvc.perform(post("/v1/admin/users/" + userId + "/suspend").header(USER_ID, adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        mvc.perform(post("/v1/admin/users/" + adminId + "/suspend").header(USER_ID, adminId))
                .andExpect(status().isBadRequest());   // not yourself
        mvc.perform(post("/v1/admin/users/" + userId + "/reinstate").header(USER_ID, adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void ridersCannotUploadDriverDocuments() throws Exception {
        String phone = randomPhone();
        String userId = login(phone, sendCode(phone));
        mvc.perform(upload(userId, "PROFILE_PHOTO", null, "image/png")).andExpect(status().isForbidden());
    }

    /** A signed-up user who applied to drive and added a car. */
    private String newDriverWithVehicle() throws Exception {
        String phone = randomPhone();
        String userId = login(phone, sendCode(phone));
        mvc.perform(patch("/v1/profile").header(USER_ID, userId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Jo\",\"lastName\":\"Driver\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/v1/driver").header(USER_ID, userId)).andExpect(status().isOk());
        String plate = "D" + ThreadLocalRandom.current().nextInt(100000, 999999);
        mvc.perform(post("/v1/vehicles").header(USER_ID, userId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"make\":\"Honda\",\"model\":\"Civic\",\"year\":2021,\"color\":\"Blue\","
                                + "\"plate\":\"" + plate + "\",\"vehicleType\":\"SEDAN\"}"))
                .andExpect(status().isOk());
        return userId;
    }

    /** Admins are made by hand for now (see README); the test does the same through the repository. */
    private String newAdmin() throws Exception {
        String phone = randomPhone();
        String adminId = login(phone, sendCode(phone));
        User admin = userRepository.findById(UUID.fromString(adminId)).orElseThrow();
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);
        return adminId;
    }

    private org.springframework.test.web.servlet.RequestBuilder upload(String userId, String type, String expiresOn,
                                                                     String contentType) {
        var request = multipart("/v1/driver/documents")
                .file(new MockMultipartFile("file", type.toLowerCase() + ".bin", contentType, new byte[]{1, 2, 3}))
                .param("type", type)
                .header(USER_ID, userId);
        if (expiresOn != null) {
            request.param("expiresOn", expiresOn);
        }
        return request;
    }

    private String uploadedId(String userId, String type, String expiresOn, String contentType) throws Exception {
        MvcResult result = mvc.perform(upload(userId, type, expiresOn, contentType))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value(type))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    /** Logs in and returns the user id. */
    private String login(String phone, String code) throws Exception {
        return JsonPath.read(verify(phone, code).getResponse().getContentAsString(), "$.user.id");
    }

    /** A random valid NW Arkansas number in E.164 form. */
    private static String randomPhone() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return "+1479" + r.nextInt(2, 10) + String.format("%06d", r.nextInt(1_000_000));
    }

    @Test
    void browsersMayCallOnlyFromListedWebsites() throws Exception {
        // app.cors.allowed-origins lists the rider web app on http://localhost:8090
        mvc.perform(options("/v1/auth/otp/send")
                        .header("Origin", "http://localhost:8090")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-user-id,x-request-id"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8090"));

        mvc.perform(options("/v1/auth/otp/send")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
