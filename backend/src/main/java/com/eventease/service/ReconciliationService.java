package com.eventease.service;

import com.eventease.dto.response.EventReconciliationResponse;
import com.eventease.entity.BookingStatus;
import com.eventease.entity.Event;
import com.eventease.entity.HoldStatus;
import com.eventease.exception.ResourceNotFoundException;
import com.eventease.repository.BookingRepository;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * G5: Verifies the inventory invariant:
 * available_seats == capacity - SUM(ACTIVE holds) - SUM(CONFIRMED bookings).
 * Reports any discrepancies explicitly without silently masking them.
 */
@Service
public class ReconciliationService {

    private final EventRepository eventRepository;
    private final HoldRepository holdRepository;
    private final BookingRepository bookingRepository;

    public ReconciliationService(EventRepository eventRepository,
                                 HoldRepository holdRepository,
                                 BookingRepository bookingRepository) {
        this.eventRepository = eventRepository;
        this.holdRepository = holdRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public EventReconciliationResponse reconcileEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
        return compute(event);
    }

    @Transactional(readOnly = true)
    public List<EventReconciliationResponse> reconcileAllEvents() {
        return eventRepository.findAllWithOrganiserOrderByEventDateAsc()
                .stream()
                .map(this::compute)
                .toList();
    }

    private EventReconciliationResponse compute(Event event) {
        int activeHolds = holdRepository.sumQuantityByEventIdAndStatus(event.getId(), HoldStatus.ACTIVE);
        int confirmedBookings = bookingRepository.sumQuantityByEventIdAndStatus(event.getId(), BookingStatus.CONFIRMED);
        int expectedAvailable = event.getCapacity() - activeHolds - confirmedBookings;
        int discrepancy = event.getAvailableSeats() - expectedAvailable;

        return new EventReconciliationResponse(
                event.getId(),
                event.getName(),
                event.getCapacity(),
                event.getAvailableSeats(),
                activeHolds,
                confirmedBookings,
                expectedAvailable,
                discrepancy,
                discrepancy == 0 && event.getAvailableSeats() >= 0 && event.getAvailableSeats() <= event.getCapacity()
        );
    }
}
