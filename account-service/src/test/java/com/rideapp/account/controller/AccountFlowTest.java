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

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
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

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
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
        String access = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        mvc.perform(patch("/v1/profile").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Maya   Chen \",\"email\":\"Maya." + phone.substring(2) + "@Example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maya Chen"))
                .andExpect(jsonPath("$.email").value("maya." + phone.substring(2) + "@example.com"))
                .andExpect(jsonPath("$.profileComplete").value(true));

        MvcResult place = mvc.perform(post("/v1/saved-places").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\":\"Home\",\"address\":\"1 Dickson St, Fayetteville, AR\","
                                + "\"lat\":36.0662,\"lng\":-94.1606}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.label").value("Home"))
                .andReturn();
        String placeId = JsonPath.read(place.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/v1/saved-places").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(delete("/v1/saved-places/" + placeId).header("Authorization", "Bearer " + access))
                .andExpect(status().isNoContent());
    }

    @Test
    void returningUserIsNotNewAfterRefresh() throws Exception {
        String phone = randomPhone();
        MvcResult first = verify(phone, sendCode(phone));
        String access = JsonPath.read(first.getResponse().getContentAsString(), "$.accessToken");
        String refresh = JsonPath.read(first.getResponse().getContentAsString(), "$.refreshToken");
        mvc.perform(patch("/v1/profile").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Sam\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newUser").value(false));

        mvc.perform(get("/v1/profile").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.name").value("Sam"));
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
    void refreshTokenRotatesAndReuseEndsAllSessions() throws Exception {
        String phone = randomPhone();
        MvcResult first = verify(phone, sendCode(phone));
        String refresh1 = JsonPath.read(first.getResponse().getContentAsString(), "$.refreshToken");

        MvcResult second = mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String refresh2 = JsonPath.read(second.getResponse().getContentAsString(), "$.refreshToken");

        // Reusing the old token is treated as theft: refused, and the new one stops working too.
        mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void riderAppliesToDriveAndAddsVehicle() throws Exception {
        String phone = randomPhone();
        String access = login(phone, sendCode(phone));

        // Name is required first.
        mvc.perform(post("/v1/driver").header("Authorization", "Bearer " + access))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/v1/profile").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Alex Rivera\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/v1/driver").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plan\":\"PRO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("DRIVER"))
                .andExpect(jsonPath("$.driver.plan").value("PRO"))
                .andExpect(jsonPath("$.driver.approvalStatus").value("PENDING"));

        String plate = "T" + ThreadLocalRandom.current().nextInt(100000, 999999);
        mvc.perform(post("/v1/vehicles").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"make\":\"Toyota\",\"model\":\"Camry\",\"year\":2022,\"color\":\"Silver\","
                                + "\"plate\":\"" + plate.toLowerCase() + "\",\"vehicleType\":\"SEDAN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plate").value(plate));

        mvc.perform(get("/v1/vehicles").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/v1/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/profile").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void apiDocsArePublic() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/profile']").exists())
                // the user id comes from the token, so it must not show up as a request parameter
                .andExpect(jsonPath("$.paths['/v1/profile'].get.parameters").doesNotExist());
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

    private String login(String phone, String code) throws Exception {
        return JsonPath.read(verify(phone, code).getResponse().getContentAsString(), "$.accessToken");
    }

    /** A random valid NW Arkansas number in E.164 form. */
    private static String randomPhone() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return "+1479" + r.nextInt(2, 10) + String.format("%06d", r.nextInt(1_000_000));
    }
}
