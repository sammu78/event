package com.eventease.service;

import com.eventease.entity.Hold;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Isolated Spring bean so REQUIRES_NEW transactions always go through the Spring AOP proxy.
 */
@Service
public class HoldExpiryWorkerService {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryWorkerService.class);

    private final HoldRepository holdRepository;
    private final EventRepository eventRepository;
    private final Clock clock;

    public HoldExpiryWorkerService(HoldRepository holdRepository,
                                   EventRepository eventRepository,
                                   Clock clock) {
        this.holdRepository = holdRepository;
        this.eventRepository = eventRepository;
        this.clock = clock;
    }

    /**
     * Atomically expires a single ACTIVE hold whose expires_at <= now and restores
     * its seats to the event in the same transaction. Returns true only if this
     * invocation actually transitioned the hold from ACTIVE to EXPIRED.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean expireSingleHold(Long holdId) {
        Instant now = clock.instant();
        int updated = holdRepository.markExpiredIfActive(holdId, now);
        if (updated == 1) {
            Hold hold = holdRepository.findByIdWithDetails(holdId)
                    .orElseThrow(() -> new IllegalStateException("Hold disappeared during expiry: " + holdId));
            eventRepository.incrementAvailableSeats(hold.getEvent().getId(), hold.getQuantity());
            log.info("Expired hold {} for event {} and released {} seat(s)",
                    holdId, hold.getEvent().getId(), hold.getQuantity());
            return true;
        }
        return false;
    }
}
