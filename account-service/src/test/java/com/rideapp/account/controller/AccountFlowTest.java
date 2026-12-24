package com.rideapp.account.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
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
                        .content("{\"name\":\"  Maya   Chen \",\"email\":\"Maya." + phone.substring(2) + "@Example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maya Chen"))
                .andExpect(jsonPath("$.email").value("maya." + phone.substring(2) + "@example.com"))
                .andExpect(jsonPath("$.profileComplete").value(true));

        MvcResult place = mvc.perform(post("/v1/saved-places").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\":\"Home\",\"address\":\"1 Dickson St, Fayetteville, AR\","
                                + "\"lat\":36.0662,\"lng\":-94.1606}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.label").value("Home"))
                .andReturn();
        String placeId = JsonPath.read(place.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/v1/saved-places").header(USER_ID, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(delete("/v1/saved-places/" + placeId).header(USER_ID, userId))
                .andExpect(status().isNoContent());
    }

    @Test
    void savedNameIsReturnedWithTheProfile() throws Exception {
        String phone = randomPhone();
        String userId = login(phone, sendCode(phone));
        mvc.perform(patch("/v1/profile").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Sam\"}"))
                .andExpect(status().isOk());


        mvc.perform(get("/v1/profile").header(USER_ID, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.name").value("Sam"))
                .andExpect(jsonPath("$.profileComplete").value(true));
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
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Alex Rivera\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/v1/driver").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plan\":\"PRO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("DRIVER"))
                .andExpect(jsonPath("$.driver.plan").value("PRO"))
                .andExpect(jsonPath("$.driver.approvalStatus").value("PENDING"));

        String plate = "T" + ThreadLocalRandom.current().nextInt(100000, 999999);
        mvc.perform(post("/v1/vehicles").header(USER_ID, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"make\":\"Toyota\",\"model\":\"Camry\",\"year\":2022,\"color\":\"Silver\","
                                + "\"plate\":\"" + plate.toLowerCase() + "\",\"vehicleType\":\"SEDAN\"}"))
                .andExpect(status().isCreated())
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

    /** Logs in and returns the user id. */
    private String login(String phone, String code) throws Exception {
        return JsonPath.read(verify(phone, code).getResponse().getContentAsString(), "$.user.id");
    }

    /** A random valid NW Arkansas number in E.164 form. */
    private static String randomPhone() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return "+1479" + r.nextInt(2, 10) + String.format("%06d", r.nextInt(1_000_000));
    }
}
