package com.eventease.service;

import com.eventease.dto.response.HoldResponse;
import com.eventease.entity.Event;
import com.eventease.entity.Hold;
import com.eventease.entity.HoldStatus;
import com.eventease.entity.User;
import com.eventease.exception.ConflictException;
import com.eventease.exception.ForbiddenOperationException;
import com.eventease.exception.ResourceNotFoundException;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import com.eventease.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class HoldTxService {

    private final HoldRepository holdRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    private final long holdTtlSeconds;

    public HoldTxService(HoldRepository holdRepository,
                         EventRepository eventRepository,
                         UserRepository userRepository,
                         Clock clock,
                         @Value("${app.holds.ttl-seconds:120}") long holdTtlSeconds) {
        this.holdRepository = holdRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.clock = clock;
        this.holdTtlSeconds = holdTtlSeconds;
    }

    /**
     * G1: Atomic seat decrement occurs inside PostgreSQL before inserting the hold.
     * If 0 rows are updated, either the event does not exist or seats are insufficient.
     */
    @Transactional
    public HoldResponse createHoldTx(Long userId, Long eventId, int quantity) {
        int updated = eventRepository.decrementAvailableSeats(eventId, quantity);
        if (updated == 0) {
            if (!eventRepository.existsById(eventId)) {
                throw new ResourceNotFoundException("Event not found with id: " + eventId);
            }
            throw new ConflictException("INSUFFICIENT_SEATS",
                    "Not enough seats available to hold " + quantity + " seat(s)");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        Instant now = clock.instant();
        Hold hold = new Hold();
        hold.setUser(user);
        hold.setEvent(event);
        hold.setQuantity(quantity);
        hold.setStatus(HoldStatus.ACTIVE);
        hold.setCreatedAt(now);
        hold.setExpiresAt(now.plusSeconds(holdTtlSeconds));

        Hold saved = holdRepository.save(hold);
        return HoldResponse.from(saved);
    }

    @Transactional
    public HoldResponse cancelHoldTx(Long userId, Long holdId) {
        Hold hold = holdRepository.findByIdWithDetails(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));

        if (!hold.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You do not have permission to cancel this hold");
        }

        int updated = holdRepository.markCancelledIfActiveAndOwned(holdId, userId);
        if (updated == 0) {
            throw new ConflictException("HOLD_NOT_ACTIVE",
                    "Hold cannot be cancelled because its status is " + hold.getStatus());
        }

        eventRepository.incrementAvailableSeats(hold.getEvent().getId(), hold.getQuantity());
        Hold updatedHold = holdRepository.findByIdWithDetails(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));
        return HoldResponse.from(updatedHold);
    }
}
