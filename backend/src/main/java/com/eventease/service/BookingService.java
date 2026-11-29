package com.eventease.service;

import com.eventease.dto.response.BookingResponse;
import com.eventease.dto.response.HoldResponse;
import com.eventease.dto.response.MyBookingsResponse;
import com.eventease.entity.Booking;
import com.eventease.exception.BadRequestException;
import com.eventease.exception.ConflictException;
import com.eventease.repository.BookingRepository;
import com.eventease.repository.HoldRepository;
import com.eventease.util.HashUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    private final BookingConfirmationTxService txService;
    private final BookingRepository bookingRepository;
    private final HoldRepository holdRepository;
    private final HoldExpiryService holdExpiryService;

    public BookingService(BookingConfirmationTxService txService,
                          BookingRepository bookingRepository,
                          HoldRepository holdRepository,
                          HoldExpiryService holdExpiryService) {
        this.txService = txService;
        this.bookingRepository = bookingRepository;
        this.holdRepository = holdRepository;
        this.holdExpiryService = holdExpiryService;
    }

    /**
     * Non-transactional orchestrator for G3 idempotency:
     * If two concurrent requests with the same Idempotency-Key race, the loser catches
     * the unique constraint / transition conflict outside the rolled-back transaction
     * and resolves the committed booking in a fresh REQUIRES_NEW read transaction.
     */
    public BookingResponse confirmHold(Long userId, Long holdId, String rawIdempotencyKey) {
        if (rawIdempotencyKey == null || rawIdempotencyKey.isBlank()) {
            throw new BadRequestException("MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required");
        }
        String idempotencyKey = rawIdempotencyKey.trim();
        if (idempotencyKey.length() > 128) {
            throw new BadRequestException("INVALID_IDEMPOTENCY_KEY", "Idempotency-Key must not exceed 128 characters");
        }

        String fingerprint = HashUtils.sha256Hex(userId + ":" + holdId);

        Optional<Booking> existing = txService.findByUserAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return verifyFingerprintAndReturn(existing.get(), fingerprint);
        }

        try {
            return txService.confirmHoldTx(userId, holdId, idempotencyKey, fingerprint);
        } catch (DataIntegrityViolationException | ConflictException ex) {
            Optional<Booking> winner = txService.findByUserAndIdempotencyKey(userId, idempotencyKey);
            if (winner.isPresent()) {
                return verifyFingerprintAndReturn(winner.get(), fingerprint);
            }
            throw ex;
        }
    }

    public BookingResponse cancelBooking(Long userId, Long bookingId) {
        return txService.cancelBookingTx(userId, bookingId);
    }

    @Transactional(readOnly = true)
    public MyBookingsResponse getMyBookings(Long userId) {
        holdExpiryService.expireAllDueHolds();
        List<HoldResponse> holds = holdRepository.findByUserIdWithDetailsOrderByCreatedAtDesc(userId)
                .stream()
                .map(HoldResponse::from)
                .toList();
        List<BookingResponse> bookings = bookingRepository.findByUserIdWithDetailsOrderByCreatedAtDesc(userId)
                .stream()
                .map(BookingResponse::from)
                .toList();
        return new MyBookingsResponse(holds, bookings);
    }

    private BookingResponse verifyFingerprintAndReturn(Booking booking, String fingerprint) {
        if (!booking.getRequestFingerprint().equals(fingerprint)) {
            throw new ConflictException("IDEMPOTENCY_KEY_REUSED",
                    "Idempotency key has already been used for a different confirmation request");
        }
        return BookingResponse.from(booking);
    }
}
