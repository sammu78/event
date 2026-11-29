package com.eventease.service;

import com.eventease.repository.HoldRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class HoldExpiryService {

    private final HoldRepository holdRepository;
    private final HoldExpiryWorkerService workerService;
    private final Clock clock;

    public HoldExpiryService(HoldRepository holdRepository,
                             HoldExpiryWorkerService workerService,
                             Clock clock) {
        this.holdRepository = holdRepository;
        this.workerService = workerService;
        this.clock = clock;
    }

    public int expireAllDueHolds() {
        Instant now = clock.instant();
        List<Long> dueIds = holdRepository.findExpiredActiveHoldIds(now);
        int expiredCount = 0;
        for (Long holdId : dueIds) {
            if (workerService.expireSingleHold(holdId)) {
                expiredCount++;
            }
        }
        return expiredCount;
    }

    public int expireDueHoldsForEvent(Long eventId) {
        Instant now = clock.instant();
        List<Long> dueIds = holdRepository.findExpiredActiveHoldIdsByEvent(eventId, now);
        int expiredCount = 0;
        for (Long holdId : dueIds) {
            if (workerService.expireSingleHold(holdId)) {
                expiredCount++;
            }
        }
        return expiredCount;
    }

    public boolean expireHoldIfDue(Long holdId) {
        return workerService.expireSingleHold(holdId);
    }
}
