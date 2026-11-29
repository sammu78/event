package com.eventease.repository;

import com.eventease.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    @Query("SELECT e FROM Event e JOIN FETCH e.organiser ORDER BY e.eventDate ASC")
    List<Event> findAllWithOrganiserOrderByEventDateAsc();

    @Query("SELECT e FROM Event e JOIN FETCH e.organiser WHERE e.organiser.id = :organiserId ORDER BY e.createdAt DESC")
    List<Event> findByOrganiserIdOrderByCreatedAtDesc(@Param("organiserId") Long organiserId);

    @Query("SELECT e FROM Event e JOIN FETCH e.organiser WHERE e.id = :eventId")
    java.util.Optional<Event> findByIdWithOrganiser(@Param("eventId") Long eventId);

    /**
     * G1: Atomic conditional seat reservation.
     * PostgreSQL locks the event row during UPDATE, preventing overselling under concurrency.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Event e SET e.availableSeats = e.availableSeats - :quantity " +
           "WHERE e.id = :eventId AND e.availableSeats >= :quantity")
    int decrementAvailableSeats(@Param("eventId") Long eventId, @Param("quantity") int quantity);

    /**
     * G5: Atomic seat release when a hold expires/cancels or a booking is cancelled.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Event e SET e.availableSeats = e.availableSeats + :quantity WHERE e.id = :eventId")
    int incrementAvailableSeats(@Param("eventId") Long eventId, @Param("quantity") int quantity);
}
