package com.atlashish.prenotazioni.booking;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            select b from Booking b
            where b.startsAt < :to and b.endsAt > :from and b.status <> CANCELLED""")
    List<Booking> findActiveOverlapping(LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(LocalDateTime from, LocalDateTime to);

    @Query("select count(b) from Booking b where lower(b.customerEmail) = lower(:email) and b.createdAt > :since")
    long countCreatedSince(String email, LocalDateTime since);

    @EntityGraph(attributePaths = {"service", "staff"})
    Optional<Booking> findByToken(UUID token);

    @EntityGraph(attributePaths = {"service", "staff"})
    @Query("""
            select b from Booking b
            where b.status = CONFIRMED and b.reminderSentAt is null and b.customerEmail is not null
              and b.startsAt > :now and b.startsAt <= :until""")
    List<Booking> findToRemind(LocalDateTime now, LocalDateTime until);
}
