package com.eventease.service;

import com.eventease.dto.response.HoldResponse;
import com.eventease.entity.Hold;
import com.eventease.entity.HoldStatus;
import com.eventease.exception.ConflictException;
import com.eventease.exception.ForbiddenOperationException;
import com.eventease.exception.ResourceNotFoundException;
import com.eventease.repository.HoldRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

@Service
public class HoldService {

    private final HoldRepository holdRepository;
    private final HoldTxService holdTxService;
    private final HoldExpiryService holdExpiryService;
    private final Clock clock;

    public HoldService(HoldRepository holdRepository,
                       HoldTxService holdTxService,
                       HoldExpiryService holdExpiryService,
                       Clock clock) {
        this.holdRepository = holdRepository;
        this.holdTxService = holdTxService;
        this.holdExpiryService = holdExpiryService;
        this.clock = clock;
    }

    public HoldResponse createHold(Long userId, Long eventId, int quantity) {
        holdExpiryService.expireDueHoldsForEvent(eventId);
        return holdTxService.createHoldTx(userId, eventId, quantity);
    }

    public HoldResponse getHold(Long userId, Long holdId) {
        Hold hold = holdRepository.findByIdWithDetails(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));

        if (!hold.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You do not have permission to view this hold");
        }

        if (hold.getStatus() == HoldStatus.ACTIVE && !hold.getExpiresAt().isAfter(clock.instant())) {
            holdExpiryService.expireHoldIfDue(holdId);
            hold = holdRepository.findByIdWithDetails(holdId)
                    .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));
        }

        return HoldResponse.from(hold);
    }

    public HoldResponse cancelHold(Long userId, Long holdId) {
        Hold hold = holdRepository.findByIdWithDetails(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));

        if (!hold.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You do not have permission to cancel this hold");
        }

        Instant now = clock.instant();
        if (hold.getStatus() == HoldStatus.ACTIVE && !hold.getExpiresAt().isAfter(now)) {
            holdExpiryService.expireHoldIfDue(holdId);
            throw new ConflictException("HOLD_EXPIRED", "Hold has already expired");
        }

        return holdTxService.cancelHoldTx(userId, holdId);
    }
}
