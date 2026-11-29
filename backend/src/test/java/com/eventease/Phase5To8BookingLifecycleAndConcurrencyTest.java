package com.eventease;

import com.eventease.dto.request.CreateEventRequest;
import com.eventease.dto.request.CreateHoldRequest;
import com.eventease.dto.request.RegisterRequest;
import com.eventease.dto.request.UpdateEventRequest;
import com.eventease.dto.response.BookingResponse;
import com.eventease.dto.response.EventReconciliationResponse;
import com.eventease.dto.response.HoldResponse;
import com.eventease.entity.HoldStatus;
import com.eventease.entity.Role;
import com.eventease.repository.BookingRepository;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import com.eventease.repository.UserRepository;
import com.eventease.service.HoldExpiryService;
import com.eventease.service.ReconciliationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class Phase5To8BookingLifecycleAndConcurrencyTest extends PostgresIntegrationTestBase {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private HoldRepository holdRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private HoldExpiryService holdExpiryService;
    @Autowired private ReconciliationService reconciliationService;
    @Autowired private JdbcTemplate jdbcTemplate;

    private String organiserToken;
    private String userAToken;
    private String userBToken;

    @BeforeEach
    void setup() throws Exception {
        bookingRepository.deleteAll();
        holdRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();

        organiserToken = registerAndGetToken("Organiser", "organiser@eventease.dev", Role.ORGANISER);
        userAToken = registerAndGetToken("User A", "usera@eventease.dev", Role.USER);
        userBToken = registerAndGetToken("User B", "userb@eventease.dev", Role.USER);
    }

    private String registerAndGetToken(String name, String email, Role role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(name, email, "Password123!", role))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private long createEvent(String name, int capacity) throws Exception {
        CreateEventRequest req = new CreateEventRequest(
                name,
                "Production grade workshop on PostgreSQL locking.",
                "Auditorium A",
                Instant.now().plus(5, ChronoUnit.DAYS),
                capacity
        );
        MvcResult result = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + organiserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asLong();
    }

    private HoldResponse createHold(String token, long eventId, int qty) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/events/" + eventId + "/holds")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateHoldRequest(qty))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        return objectMapper.treeToValue(data, HoldResponse.class);
    }

    @Test
    void holdLifecycleInsufficientInventoryExpiryCancellationAndOwnership() throws Exception {
        long eventId = createEvent("Tech Fest", 5);

        // 6. Successful seat hold (3 seats)
        HoldResponse hold1 = createHold(userAToken, eventId, 3);
        assertThat(hold1.status()).isEqualTo(HoldStatus.ACTIVE);
        assertThat(hold1.quantity()).isEqualTo(3);

        // Capacity cannot be changed after holds exist
        UpdateEventRequest updateReq = new UpdateEventRequest(
                "Tech Fest", "Updated description for Tech Fest event.", "Auditorium A",
                Instant.now().plus(5, ChronoUnit.DAYS), 10);
        mockMvc.perform(put("/api/organiser/events/" + eventId)
                        .header("Authorization", "Bearer " + organiserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CAPACITY_LOCKED"));

        // 7. Insufficient inventory rejection (only 2 left, requesting 3)
        mockMvc.perform(post("/api/events/" + eventId + "/holds")
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateHoldRequest(3))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INSUFFICIENT_SEATS"));

        // 14. User B attempting to confirm User A's hold -> 403
        mockMvc.perform(post("/api/holds/" + hold1.id() + "/confirm")
                        .header("Authorization", "Bearer " + userBToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isForbidden());

        // 9. Hold cancellation & 16. Repeated hold cancellation
        mockMvc.perform(delete("/api/holds/" + hold1.id())
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(delete("/api/holds/" + hold1.id())
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isConflict());

        // Seats released exactly once -> availableSeats == 5
        mockMvc.perform(get("/api/events/" + eventId + "/availability")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.availableSeats").value(5));

        // 8. Hold expiry test (backdate expires_at in DB to simulate elapsed TTL)
        HoldResponse hold2 = createHold(userAToken, eventId, 2);
        jdbcTemplate.update("UPDATE holds SET expires_at = created_at + INTERVAL '1 second' WHERE id = ?", hold2.id());
        // Wait/force expires_at into the past
        jdbcTemplate.update("UPDATE holds SET created_at = NOW() - INTERVAL '5 minutes', expires_at = NOW() - INTERVAL '1 minute' WHERE id = ?", hold2.id());

        int expired = holdExpiryService.expireAllDueHolds();
        assertThat(expired).isEqualTo(1);

        // Expired hold cannot be confirmed
        mockMvc.perform(post("/api/holds/" + hold2.id() + "/confirm")
                        .header("Authorization", "Bearer " + userAToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("HOLD_EXPIRED"));

        // Re-running expiry does not release seats twice
        assertThat(holdExpiryService.expireAllDueHolds()).isZero();
        EventReconciliationResponse rec = reconciliationService.reconcileEvent(eventId);
        assertThat(rec.consistent()).isTrue();
        assertThat(rec.recordedAvailableSeats()).isEqualTo(5);
    }

    @Test
    void idempotentConfirmationKeyReuseConflictAndBookingCancellation() throws Exception {
        long eventId = createEvent("AI Seminar", 10);
        HoldResponse hold1 = createHold(userAToken, eventId, 2);
        HoldResponse hold2 = createHold(userAToken, eventId, 1);

        String key1 = UUID.randomUUID().toString();

        // 10. Booking confirmation
        MvcResult firstConfirm = mockMvc.perform(post("/api/holds/" + hold1.id() + "/confirm")
                        .header("Authorization", "Bearer " + userAToken)
                        .header("Idempotency-Key", key1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.quantity").value(2))
                .andReturn();
        BookingResponse booking1 = objectMapper.treeToValue(
                objectMapper.readTree(firstConfirm.getResponse().getContentAsString()).path("data"),
                BookingResponse.class);

        // 11. Repeated confirmation with same idempotency key returns identical booking
        MvcResult replayConfirm = mockMvc.perform(post("/api/holds/" + hold1.id() + "/confirm")
                        .header("Authorization", "Bearer " + userAToken)
                        .header("Idempotency-Key", key1))
                .andExpect(status().isOk())
                .andReturn();
        BookingResponse booking1Replay = objectMapper.treeToValue(
                objectMapper.readTree(replayConfirm.getResponse().getContentAsString()).path("data"),
                BookingResponse.class);
        assertThat(booking1Replay.id()).isEqualTo(booking1.id());
        assertThat(bookingRepository.count()).isEqualTo(1);

        // 13. Different request reusing same key -> 409 Conflict
        mockMvc.perform(post("/api/holds/" + hold2.id() + "/confirm")
                        .header("Authorization", "Bearer " + userAToken)
                        .header("Idempotency-Key", key1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("IDEMPOTENCY_KEY_REUSED"));

        // 15. User B attempting to cancel User A's booking -> 403 Forbidden
        mockMvc.perform(delete("/api/bookings/" + booking1.id())
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isForbidden());

        // Cancel User A's booking & verify repeated cancellation is rejected and seats released once
        mockMvc.perform(delete("/api/bookings/" + booking1.id())
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(delete("/api/bookings/" + booking1.id())
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("BOOKING_ALREADY_CANCELLED"));

        // Organiser sees booking for their event
        mockMvc.perform(get("/api/organiser/events/" + eventId + "/bookings")
                        .header("Authorization", "Bearer " + organiserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].bookingId").value(booking1.id()));

        // My bookings returns only User A's records
        mockMvc.perform(get("/api/bookings/my")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.holds.length()").value(2))
                .andExpect(jsonPath("$.data.bookings.length()").value(1));

        // 18. Reconciliation is consistent (10 - 1 active hold2 = 9)
        EventReconciliationResponse rec = reconciliationService.reconcileEvent(eventId);
        assertThat(rec.consistent()).isTrue();
        assertThat(rec.recordedAvailableSeats()).isEqualTo(9);
        assertThat(rec.activeHoldsSeats()).isEqualTo(1);
        assertThat(rec.confirmedBookingsSeats()).isEqualTo(0);
    }

    @Test
    void simultaneousConfirmationWithSameIdempotencyKeyCreatesOnlyOneBooking() throws Exception {
        long eventId = createEvent("Concurrent Confirm Conf", 5);
        HoldResponse hold = createHold(userAToken, eventId, 2);
        String key = UUID.randomUUID().toString();

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                MvcResult res = mockMvc.perform(post("/api/holds/" + hold.id() + "/confirm")
                                .header("Authorization", "Bearer " + userAToken)
                                .header("Idempotency-Key", key))
                        .andExpect(status().isOk())
                        .andReturn();
                return objectMapper.readTree(res.getResponse().getContentAsString())
                        .path("data").path("id").asLong();
            }));
        }

        ready.await(5, TimeUnit.SECONDS);
        start.countDown();

        List<Long> bookingIds = new ArrayList<>();
        for (Future<Long> f : futures) {
            bookingIds.add(f.get(15, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(bookingIds).hasSize(threads);
        assertThat(bookingIds.stream().distinct().count()).isEqualTo(1);
        assertThat(bookingRepository.count()).isEqualTo(1);
        assertThat(reconciliationService.reconcileEvent(eventId).consistent()).isTrue();
    }

    @Test
    void concurrencyStressTest100RequestsFor10SeatsZeroOverselling() throws Exception {
        long eventId = createEvent("Concert Stress Test", 10);

        int totalRequests = 100;
        ExecutorService pool = Executors.newFixedThreadPool(24);
        CountDownLatch ready = new CountDownLatch(totalRequests);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();
        AtomicInteger unexpectedCount = new AtomicInteger();
        List<Long> createdHoldIds = new CopyOnWriteArrayList<>();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < totalRequests; i++) {
            final String token = (i % 2 == 0) ? userAToken : userBToken;
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(10, TimeUnit.SECONDS);
                    MvcResult res = mockMvc.perform(post("/api/events/" + eventId + "/holds")
                                    .header("Authorization", "Bearer " + token)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"quantity\":1}"))
                            .andReturn();
                    int status = res.getResponse().getStatus();
                    if (status == 201) {
                        successCount.incrementAndGet();
                        long holdId = objectMapper.readTree(res.getResponse().getContentAsString())
                                .path("data").path("id").asLong();
                        createdHoldIds.add(holdId);
                    } else if (status == 409) {
                        conflictCount.incrementAndGet();
                    } else {
                        unexpectedCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    unexpectedCount.incrementAndGet();
                }
            }));
        }

        ready.await(10, TimeUnit.SECONDS);
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(unexpectedCount.get()).isZero();
        assertThat(successCount.get()).isEqualTo(10);
        assertThat(conflictCount.get()).isEqualTo(90);

        EventReconciliationResponse rec = reconciliationService.reconcileEvent(eventId);
        assertThat(rec.recordedAvailableSeats()).isZero();
        assertThat(rec.activeHoldsSeats()).isEqualTo(10);
        assertThat(rec.consistent()).isTrue();

        // Also test expiry & cancellation after concurrent operations
        Long firstHoldId = createdHoldIds.get(0);
        jdbcTemplate.update("UPDATE holds SET created_at = NOW() - INTERVAL '5 minutes', expires_at = NOW() - INTERVAL '1 minute' WHERE id = ?",
                firstHoldId);
        assertThat(holdExpiryService.expireAllDueHolds()).isEqualTo(1);

        EventReconciliationResponse afterExpiry = reconciliationService.reconcileEvent(eventId);
        assertThat(afterExpiry.recordedAvailableSeats()).isEqualTo(1);
        assertThat(afterExpiry.activeHoldsSeats()).isEqualTo(9);
        assertThat(afterExpiry.consistent()).isTrue();

        // Confirm a concurrently created hold using its actual owner's token, then cancel the booking
        Long secondHoldId = createdHoldIds.get(1);
        String ownerEmail = holdRepository.findByIdWithDetails(secondHoldId).orElseThrow().getUser().getEmail();
        String ownerToken = ownerEmail.equals("usera@eventease.dev") ? userAToken : userBToken;

        MvcResult confirmRes = mockMvc.perform(post("/api/holds/" + secondHoldId + "/confirm")
                        .header("Authorization", "Bearer " + ownerToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andReturn();
        long confirmedBookingId = objectMapper.readTree(confirmRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(delete("/api/bookings/" + confirmedBookingId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        EventReconciliationResponse afterCancel = reconciliationService.reconcileEvent(eventId);
        assertThat(afterCancel.recordedAvailableSeats()).isEqualTo(2);
        assertThat(afterCancel.activeHoldsSeats()).isEqualTo(8);
        assertThat(afterCancel.confirmedBookingsSeats()).isZero();
        assertThat(afterCancel.consistent()).isTrue();
    }

    @Test
    void concurrentRequestsCompetingForTheLastSeatAllowExactlyOneWinner() throws Exception {
        long eventId = createEvent("Last Seat Race", 1);

        int competitors = 20;
        ExecutorService pool = Executors.newFixedThreadPool(20);
        CountDownLatch ready = new CountDownLatch(competitors);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger rejections = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < competitors; i++) {
            final String token = (i % 2 == 0) ? userAToken : userBToken;
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(5, TimeUnit.SECONDS);
                    MvcResult res = mockMvc.perform(post("/api/events/" + eventId + "/holds")
                                    .header("Authorization", "Bearer " + token)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"quantity\":1}"))
                            .andReturn();
                    if (res.getResponse().getStatus() == 201) {
                        winners.incrementAndGet();
                    } else if (res.getResponse().getStatus() == 409) {
                        rejections.incrementAndGet();
                    }
                } catch (Exception ignored) {
                }
            }));
        }

        ready.await(5, TimeUnit.SECONDS);
        start.countDown();
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(winners.get()).isEqualTo(1);
        assertThat(rejections.get()).isEqualTo(competitors - 1);
        EventReconciliationResponse rec = reconciliationService.reconcileEvent(eventId);
        assertThat(rec.recordedAvailableSeats()).isZero();
        assertThat(rec.consistent()).isTrue();
    }
}
