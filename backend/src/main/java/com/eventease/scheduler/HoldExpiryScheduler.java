package com.eventease.scheduler;

import com.eventease.service.HoldExpiryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryScheduler.class);

    private final HoldExpiryService holdExpiryService;

    public HoldExpiryScheduler(HoldExpiryService holdExpiryService) {
        this.holdExpiryService = holdExpiryService;
    }

    @Scheduled(fixedDelayString = "${app.holds.expiry-check-interval-ms:10000}")
    public void processExpiredHolds() {
        int expired = holdExpiryService.expireAllDueHolds();
        if (expired > 0) {
            log.debug("Scheduled expiry processed {} hold(s)", expired);
        }
    }
}
