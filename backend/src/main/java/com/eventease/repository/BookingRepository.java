package com.eventease.repository;

import com.eventease.entity.Booking;
import com.eventease.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("SELECT b FROM Booking b JOIN FETCH b.event e JOIN FETCH b.user u JOIN FETCH b.hold h " +
           "WHERE b.user.id = :userId AND b.idempotencyKey = :idempotencyKey")
    Optional<Booking> findByUserIdAndIdempotencyKeyWithDetails(@Param("userId") Long userId,
                                                               @Param("idempotencyKey") String idempotencyKey);

    @Query("SELECT b FROM Booking b JOIN FETCH b.event e JOIN FETCH b.user u JOIN FETCH b.hold h " +
           "WHERE b.user.id = :userId ORDER BY b.createdAt DESC")
    List<Booking> findByUserIdWithDetailsOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.event e JOIN FETCH b.user u JOIN FETCH b.hold h " +
           "WHERE b.event.id = :eventId ORDER BY b.createdAt DESC")
    List<Booking> findByEventIdWithDetailsOrderByCreatedAtDesc(@Param("eventId") Long eventId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.event e JOIN FETCH b.user u JOIN FETCH b.hold h " +
           "WHERE b.id = :bookingId")
    Optional<Booking> findByIdWithDetails(@Param("bookingId") Long bookingId);

    boolean existsByEventId(Long eventId);

    @Query("SELECT COALESCE(SUM(b.quantity), 0) FROM Booking b WHERE b.event.id = :eventId AND b.status = :status")
    int sumQuantityByEventIdAndStatus(@Param("eventId") Long eventId, @Param("status") BookingStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Booking b SET b.status = 'CANCELLED', b.cancelledAt = :cancelledAt " +
           "WHERE b.id = :bookingId AND b.user.id = :userId AND b.status = 'CONFIRMED'")
    int markCancelledIfConfirmedAndOwned(@Param("bookingId") Long bookingId,
                                         @Param("userId") Long userId,
                                         @Param("cancelledAt") Instant cancelledAt);
}
