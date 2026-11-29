package com.eventease;

import com.eventease.dto.request.CreateEventRequest;
import com.eventease.dto.request.RegisterRequest;
import com.eventease.entity.Role;
import com.eventease.repository.BookingRepository;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import com.eventease.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class Phase4EventIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private HoldRepository holdRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanup() {
        bookingRepository.deleteAll();
        holdRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String registerAndGetToken(String name, String email, Role role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(name, email, "Password123!", role))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }

    @Test
    void organiserCreatesEventAndAuthenticatedUserBrowsesAvailability() throws Exception {
        String organiserToken = registerAndGetToken("Org One", "org@example.com", Role.ORGANISER);
        String userToken = registerAndGetToken("User One", "user@example.com", Role.USER);

        CreateEventRequest req = new CreateEventRequest(
                "Spring Boot Summit",
                "Hands-on technical workshop covering PostgreSQL concurrency.",
                "Main Auditorium",
                Instant.now().plus(10, ChronoUnit.DAYS),
                100
        );

        // Regular USER cannot create events -> 403
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // ORGANISER creates event -> 201
        MvcResult createRes = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + organiserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.capacity").value(100))
                .andExpect(jsonPath("$.data.availableSeats").value(100))
                .andReturn();

        long eventId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // USER browses event list, details, and availability
        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Spring Boot Summit"));

        mockMvc.perform(get("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.availableSeats").value(100));

        mockMvc.perform(get("/api/events/" + eventId + "/availability")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCapacity").value(100))
                .andExpect(jsonPath("$.data.availableSeats").value(100))
                .andExpect(jsonPath("$.data.activeHolds").value(0))
                .andExpect(jsonPath("$.data.confirmedBookings").value(0));

        // ORGANISER lists own events
        mockMvc.perform(get("/api/organiser/events")
                        .header("Authorization", "Bearer " + organiserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(eventId));
    }
}
