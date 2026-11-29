package com.eventease.service;

import com.eventease.dto.response.BookingResponse;
import com.eventease.entity.Booking;
import com.eventease.entity.BookingStatus;
import com.eventease.entity.Hold;
import com.eventease.entity.HoldStatus;
import com.eventease.exception.ConflictException;
import com.eventease.exception.ForbiddenOperationException;
import com.eventease.exception.ResourceNotFoundException;
import com.eventease.repository.BookingRepository;
import com.eventease.repository.EventRepository;
import com.eventease.repository.HoldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class BookingConfirmationTxService {

    private final HoldRepository holdRepository;
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final HoldExpiryService holdExpiryService;
    private final Clock clock;

    public BookingConfirmationTxService(HoldRepository holdRepository,
                                        BookingRepository bookingRepository,
                                        EventRepository eventRepository,
                                        HoldExpiryService holdExpiryService,
                                        Clock clock) {
        this.holdRepository = holdRepository;
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.holdExpiryService = holdExpiryService;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<Booking> findByUserAndIdempotencyKey(Long userId, String idempotencyKey) {
        return bookingRepository.findByUserIdAndIdempotencyKeyWithDetails(userId, idempotencyKey);
    }

    @Transactional
    public BookingResponse confirmHoldTx(Long userId, Long holdId, String idempotencyKey, String fingerprint) {
        Optional<Booking> existingOpt = bookingRepository.findByUserIdAndIdempotencyKeyWithDetails(userId, idempotencyKey);
        if (existingOpt.isPresent()) {
            Booking existing = existingOpt.get();
            if (existing.getRequestFingerprint().equals(fingerprint)) {
                return BookingResponse.from(existing);
            }
            throw new ConflictException("IDEMPOTENCY_KEY_REUSED",
                    "Idempotency key has already been used for a different confirmation request");
        }

        Hold hold = holdRepository.findByIdWithDetails(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));

        if (!hold.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You do not have permission to confirm this hold");
        }

        if (hold.getStatus() == HoldStatus.EXPIRED) {
            throw new ConflictException("HOLD_EXPIRED", "This hold has expired and cannot be confirmed");
        }
        if (hold.getStatus() == HoldStatus.CANCELLED) {
            throw new ConflictException("HOLD_CANCELLED", "This hold was cancelled and cannot be confirmed");
        }
        if (hold.getStatus() == HoldStatus.CONFIRMED) {
            throw new ConflictException("HOLD_ALREADY_CONFIRMED", "This hold has already been confirmed");
        }

        Instant now = clock.instant();
        if (!hold.getExpiresAt().isAfter(now)) {
            // Commits EXPIRED status + seat release in REQUIRES_NEW so throwing below does not roll it back.
            holdExpiryService.expireHoldIfDue(holdId);
            throw new ConflictException("HOLD_EXPIRED", "This hold has expired and cannot be confirmed");
        }

        int transitioned = holdRepository.markConfirmedIfActiveAndOwned(holdId, userId, now);
        if (transitioned == 0) {
            if (holdExpiryService.expireHoldIfDue(holdId)) {
                throw new ConflictException("HOLD_EXPIRED", "This hold has expired and cannot be confirmed");
            }
            throw new ConflictException("HOLD_NOT_ACTIVE", "Hold is no longer active for confirmation");
        }

        Hold confirmedHold = holdRepository.findByIdWithDetails(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found with id: " + holdId));

        Booking booking = new Booking();
        booking.setUser(confirmedHold.getUser());
        booking.setEvent(confirmedHold.getEvent());
        booking.setHold(confirmedHold);
        booking.setQuantity(confirmedHold.getQuantity());
        booking.setIdempotencyKey(idempotencyKey);
        booking.setRequestFingerprint(fingerprint);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCreatedAt(now);

        Booking saved = bookingRepository.saveAndFlush(booking);
        return BookingResponse.from(saved);
    }

    @Transactional
    public BookingResponse cancelBookingTx(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You do not have permission to cancel this booking");
        }

        Instant now = clock.instant();
        int updated = bookingRepository.markCancelledIfConfirmedAndOwned(bookingId, userId, now);
        if (updated == 0) {
            throw new ConflictException("BOOKING_ALREADY_CANCELLED", "Booking has already been cancelled");
        }

        eventRepository.incrementAvailableSeats(booking.getEvent().getId(), booking.getQuantity());
        Booking reloaded = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
        return BookingResponse.from(reloaded);
    }
}
