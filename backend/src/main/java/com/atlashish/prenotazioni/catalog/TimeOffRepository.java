package com.atlashish.prenotazioni.catalog;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface TimeOffRepository extends JpaRepository<TimeOff, Long> {

    @EntityGraph(attributePaths = "staff")
    @Query("select t from TimeOff t where t.startsAt < :to and t.endsAt > :from order by t.startsAt")
    List<TimeOff> findOverlapping(LocalDateTime from, LocalDateTime to);
}
