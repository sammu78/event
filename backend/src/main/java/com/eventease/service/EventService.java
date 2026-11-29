package com.eventease.service;

import com.eventease.dto.request.CreateEventRequest;
import com.eventease.dto.request.UpdateEventRequest;
import com.eventease.dto.response.EventAvailabilityResponse;
import com.eventease.dto.response.EventResponse;
import com.eventease.dto.response.OrganiserBookingResponse;
import com.eventease.entity.BookingStatus;
import com.eventease.entity.Event;
import com.eventease.entity.HoldStatus;
import com.eventease.entity.User;
import com.eventease.exception.ConflictException;
import com.eventease.exception.ForbiddenOperationException;
import com.eventease.exception.ResourceNotFoundException;
import com.eventease.repository.BookingRepository;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import com.eventease.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final HoldRepository holdRepository;
    private final BookingRepository bookingRepository;
    private final HoldExpiryService holdExpiryService;
    private final Clock clock;

    public EventService(EventRepository eventRepository,
                        UserRepository userRepository,
                        HoldRepository holdRepository,
                        BookingRepository bookingRepository,
                        HoldExpiryService holdExpiryService,
                        Clock clock) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.holdRepository = holdRepository;
        this.bookingRepository = bookingRepository;
        this.holdExpiryService = holdExpiryService;
        this.clock = clock;
    }

    @Transactional
    public EventResponse createEvent(Long organiserId, CreateEventRequest request) {
        User organiser = userRepository.findById(organiserId)
                .orElseThrow(() -> new ResourceNotFoundException("Organiser account not found"));

        Event event = new Event();
        event.setOrganiser(organiser);
        event.setName(request.name().trim());
        event.setDescription(request.description().trim());
        event.setVenue(request.venue().trim());
        event.setEventDate(request.eventDate());
        event.setCapacity(request.capacity());
        event.setAvailableSeats(request.capacity());

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved, 0, 0);
    }

    @Transactional
    public EventResponse updateEvent(Long organiserId, Long eventId, UpdateEventRequest request) {
        Event event = eventRepository.findByIdWithOrganiser(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        if (!event.getOrganiser().getId().equals(organiserId)) {
            throw new ForbiddenOperationException("You can only manage events you created");
        }

        boolean hasHoldsOrBookings = holdRepository.existsByEventId(eventId)
                || bookingRepository.existsByEventId(eventId);
        if (hasHoldsOrBookings && !event.getCapacity().equals(request.capacity())) {
            throw new ConflictException("CAPACITY_LOCKED",
                    "Event capacity cannot be modified after holds or bookings exist");
        }

        event.setName(request.name().trim());
        event.setDescription(request.description().trim());
        event.setVenue(request.venue().trim());
        event.setEventDate(request.eventDate());
        if (!hasHoldsOrBookings) {
            event.setCapacity(request.capacity());
            event.setAvailableSeats(request.capacity());
        }

        Event saved = eventRepository.save(event);
        return toEventResponse(saved);
    }

    public List<EventResponse> listEvents() {
        holdExpiryService.expireAllDueHolds();
        return eventRepository.findAllWithOrganiserOrderByEventDateAsc()
                .stream()
                .map(this::toEventResponse)
                .toList();
    }

    public EventResponse getEvent(Long eventId) {
        holdExpiryService.expireDueHoldsForEvent(eventId);
        Event event = eventRepository.findByIdWithOrganiser(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
        return toEventResponse(event);
    }

    public EventAvailabilityResponse getAvailability(Long eventId) {
        holdExpiryService.expireDueHoldsForEvent(eventId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        int activeHolds = holdRepository.sumQuantityByEventIdAndStatus(eventId, HoldStatus.ACTIVE);
        int confirmedBookings = bookingRepository.sumQuantityByEventIdAndStatus(eventId, BookingStatus.CONFIRMED);

        return new EventAvailabilityResponse(
                event.getId(),
                event.getName(),
                event.getCapacity(),
                event.getAvailableSeats(),
                activeHolds,
                confirmedBookings,
                clock.instant()
        );
    }

    public List<EventResponse> listOrganiserEvents(Long organiserId) {
        holdExpiryService.expireAllDueHolds();
        return eventRepository.findByOrganiserIdOrderByCreatedAtDesc(organiserId)
                .stream()
                .map(this::toEventResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrganiserBookingResponse> listOrganiserEventBookings(Long organiserId, Long eventId) {
        Event event = eventRepository.findByIdWithOrganiser(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        if (!event.getOrganiser().getId().equals(organiserId)) {
            throw new ForbiddenOperationException("You do not have access to bookings for this event");
        }

        return bookingRepository.findByEventIdWithDetailsOrderByCreatedAtDesc(eventId)
                .stream()
                .map(OrganiserBookingResponse::from)
                .toList();
    }

    private EventResponse toEventResponse(Event event) {
        int activeHolds = holdRepository.sumQuantityByEventIdAndStatus(event.getId(), HoldStatus.ACTIVE);
        int confirmedBookings = bookingRepository.sumQuantityByEventIdAndStatus(event.getId(), BookingStatus.CONFIRMED);
        return EventResponse.from(event, activeHolds, confirmedBookings);
    }
}
