package com.eventease;

import com.eventease.scheduler.HoldExpiryScheduler;
import com.eventease.service.HoldExpiryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HoldExpirySchedulerUnitTest {

    @Mock
    private HoldExpiryService holdExpiryService;

    @InjectMocks
    private HoldExpiryScheduler scheduler;

    @Test
    void processExpiredHoldsDelegatesToExpiryService() {
        when(holdExpiryService.expireAllDueHolds()).thenReturn(3);
        scheduler.processExpiredHolds();
        verify(holdExpiryService).expireAllDueHolds();
    }
}
