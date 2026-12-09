package com.lattecosmos.brb;

import com.lattecosmos.brb.dates.ContactRepository;
import com.lattecosmos.brb.dates.DatePlanRepository;
import com.lattecosmos.brb.persistence.PokeRepository;
import com.lattecosmos.brb.persistence.StatusRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full stack: HTTP → interceptors → controllers → services → H2 (in memory). */
@SpringBootTest(properties = {
        "app.owner-token=test-owner",
        "app.viewer-key=test-viewer",
        "spring.datasource.url=jdbc:h2:mem:brb-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    StatusRecordRepository statusRepo;
    @Autowired
    PokeRepository pokeRepo;
    @Autowired
    DatePlanRepository dateRepo;
    @Autowired
    ContactRepository contactRepo;

    @BeforeEach
    void cleanDatabase() {
        statusRepo.deleteAll();
        pokeRepo.deleteAll();
        dateRepo.deleteAll();
        contactRepo.deleteAll();
    }

    private static MockHttpServletRequestBuilder asOwner(MockHttpServletRequestBuilder b) {
        return b.header("Authorization", "Bearer test-owner");
    }

    private static MockHttpServletRequestBuilder asViewer(MockHttpServletRequestBuilder b) {
        return b.param("k", "test-viewer");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void ownerEndpointsRejectMissingOrWrongToken() throws Exception {
        mvc.perform(get("/api/owner/status")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/owner/status").header("Authorization", "Bearer nope"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void viewerEndpointsRejectWrongKey() throws Exception {
        mvc.perform(get("/api/view/status").param("k", "nope")).andExpect(status().isUnauthorized());
    }

    @Test
    void vaguePrivacyHidesTheDetailsFromHim() throws Exception {
        mvc.perform(asOwner(json(post("/api/owner/status"),
                        "{\"activity\":\"LEETCODE\",\"minutes\":45,\"privacy\":\"VAGUE\",\"note\":\"two sum\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manual.activity").value("LEETCODE"))
                .andExpect(jsonPath("$.whatHeSees.scene").value("FOCUS"));

        mvc.perform(asViewer(get("/api/view/status")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scene").value("FOCUS"))
                .andExpect(jsonPath("$.note").doesNotExist())
                .andExpect(jsonPath("$.endsAt").exists());
    }

    @Test
    void drivingOverridesThenManualStatusComesBack() throws Exception {
        mvc.perform(asOwner(json(post("/api/owner/status"),
                "{\"activity\":\"CODING\",\"minutes\":60,\"privacy\":\"DETAILED\"}"))).andExpect(status().isOk());

        mvc.perform(asOwner(post("/api/owner/driving/start"))).andExpect(status().isOk());
        mvc.perform(asViewer(get("/api/view/status"))).andExpect(jsonPath("$.scene").value("DRIVING"));

        mvc.perform(asOwner(post("/api/owner/driving/stop"))).andExpect(status().isOk());
        mvc.perform(asViewer(get("/api/view/status"))).andExpect(jsonPath("$.scene").value("CODING"));
    }

    @Test
    void endingEarlyShowsJustDone() throws Exception {
        mvc.perform(asOwner(json(post("/api/owner/status"),
                "{\"activity\":\"STUDY\",\"minutes\":30}"))).andExpect(status().isOk());
        mvc.perform(asOwner(post("/api/owner/status/end")))
                .andExpect(jsonPath("$.manual").doesNotExist())
                .andExpect(jsonPath("$.whatHeSees.scene").value("JUST_DONE"));
    }

    @Test
    void justEndedStatusCanStillBeExtended() throws Exception {
        mvc.perform(asOwner(json(post("/api/owner/status"),
                "{\"activity\":\"STUDY\",\"minutes\":30}"))).andExpect(status().isOk());
        mvc.perform(asOwner(post("/api/owner/status/end"))).andExpect(status().isOk());
        mvc.perform(asOwner(json(post("/api/owner/status/extend"), "{\"minutes\":15}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manual.activity").value("STUDY"))
                .andExpect(jsonPath("$.whatHeSees.scene").value("STUDY"));
    }

    @Test
    void extendWithoutRunningStatusIsAConflict() throws Exception {
        mvc.perform(asOwner(json(post("/api/owner/status/extend"), "{\"minutes\":15}")))
                .andExpect(status().isConflict());
    }

    @Test
    void validationErrorsAreReadable() throws Exception {
        mvc.perform(asOwner(json(post("/api/owner/status"), "{\"activity\":\"STUDY\",\"minutes\":2}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("minutes must be at least 5"));
    }

    @Test
    void pokesWaitUntilIReadThem() throws Exception {
        mvc.perform(asViewer(json(post("/api/view/poke"), "{\"message\":\"miss you\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delivered").value(true));

        mvc.perform(asOwner(get("/api/owner/pokes")))
                .andExpect(jsonPath("$[0].message").value("miss you"));
        mvc.perform(asOwner(post("/api/owner/pokes/read"))).andExpect(jsonPath("$.marked").value(1));
        mvc.perform(asOwner(get("/api/owner/status"))).andExpect(jsonPath("$.unreadPokes").value(0));
    }

    // ---------- date plans ----------

    private static String dateJson(String title, Instant start) {
        return "{\"title\":\"" + title + "\",\"startAt\":\"" + start + "\",\"durationMinutes\":180,"
                + "\"location\":\"Newtown\",\"note\":\"book a table\"}";
    }

    @Test
    void heAddsADate_bothSidesSeeIt_andCalendarHasIt() throws Exception {
        Instant start = Instant.now().plus(Duration.ofDays(3));
        mvc.perform(asViewer(json(post("/api/view/dates"), dateJson("Dinner", start))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value("HIM"))
                .andExpect(jsonPath("$.googleCalendarUrl").value(containsString("calendar.google.com")));

        mvc.perform(asOwner(get("/api/owner/dates")))
                .andExpect(jsonPath("$[0].title").value("Dinner"))
                .andExpect(jsonPath("$[0].location").value("Newtown"));

        mvc.perform(asViewer(get("/api/view/calendar.ics")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SUMMARY:Dinner")))
                .andExpect(content().string(containsString("X-WR-CALNAME:")));
    }

    @Test
    void datesInThePastAreRejected() throws Exception {
        mvc.perform(asViewer(json(post("/api/view/dates"), dateJson("Oops", Instant.now().minusSeconds(3600)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Pick a time in the future"));
    }

    @Test
    void cancellingRemovesThePlan() throws Exception {
        Instant start = Instant.now().plus(Duration.ofDays(1));
        String body = mvc.perform(asOwner(json(post("/api/owner/dates"), dateJson("Movie", start))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mvc.perform(asViewer(delete("/api/view/dates/" + id))).andExpect(status().isNoContent());
        mvc.perform(asViewer(delete("/api/view/dates/" + id))).andExpect(status().isNotFound());
        mvc.perform(asOwner(get("/api/owner/dates"))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void contactsCanBeSavedAndCleared() throws Exception {
        mvc.perform(asViewer(json(put("/api/view/contacts"), "{\"me\":\"Me@Example.com\",\"him\":\"him@example.com\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.me").value("me@example.com"));
        mvc.perform(asOwner(json(put("/api/owner/contacts"), "{\"me\":\"me@example.com\",\"him\":\"\"}")))
                .andExpect(jsonPath("$.him").doesNotExist());
        mvc.perform(asViewer(json(put("/api/view/contacts"), "{\"me\":\"not-an-email\"}")))
                .andExpect(status().isBadRequest());
    }
}
