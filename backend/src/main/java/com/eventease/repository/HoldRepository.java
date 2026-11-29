package com.eventease.repository;

import com.eventease.entity.Hold;
import com.eventease.entity.HoldStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface HoldRepository extends JpaRepository<Hold, Long> {

    @Query("SELECT h FROM Hold h JOIN FETCH h.event e JOIN FETCH h.user u WHERE h.user.id = :userId ORDER BY h.createdAt DESC")
    List<Hold> findByUserIdWithDetailsOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT h FROM Hold h JOIN FETCH h.event e JOIN FETCH h.user u WHERE h.id = :holdId")
    java.util.Optional<Hold> findByIdWithDetails(@Param("holdId") Long holdId);

    boolean existsByEventId(Long eventId);

    @Query("SELECT COALESCE(SUM(h.quantity), 0) FROM Hold h WHERE h.event.id = :eventId AND h.status = :status")
    int sumQuantityByEventIdAndStatus(@Param("eventId") Long eventId, @Param("status") HoldStatus status);

    @Query("SELECT h.id FROM Hold h WHERE h.status = 'ACTIVE' AND h.expiresAt <= :now ORDER BY h.expiresAt ASC")
    List<Long> findExpiredActiveHoldIds(@Param("now") Instant now);

    @Query("SELECT h.id FROM Hold h WHERE h.event.id = :eventId AND h.status = 'ACTIVE' AND h.expiresAt <= :now")
    List<Long> findExpiredActiveHoldIdsByEvent(@Param("eventId") Long eventId, @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Hold h SET h.status = 'EXPIRED' " +
           "WHERE h.id = :holdId AND h.status = 'ACTIVE' AND h.expiresAt <= :now")
    int markExpiredIfActive(@Param("holdId") Long holdId, @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Hold h SET h.status = 'CONFIRMED' " +
           "WHERE h.id = :holdId AND h.user.id = :userId AND h.status = 'ACTIVE' AND h.expiresAt > :now")
    int markConfirmedIfActiveAndOwned(@Param("holdId") Long holdId,
                                      @Param("userId") Long userId,
                                      @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Hold h SET h.status = 'CANCELLED' " +
           "WHERE h.id = :holdId AND h.user.id = :userId AND h.status = 'ACTIVE'")
    int markCancelledIfActiveAndOwned(@Param("holdId") Long holdId, @Param("userId") Long userId);
}
