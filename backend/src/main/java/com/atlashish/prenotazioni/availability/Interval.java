package com.atlashish.prenotazioni.availability;

import java.time.LocalDateTime;

/** Half-open time span: an appointment ending at 10:00 does not clash with one starting at 10:00. */
public record Interval(LocalDateTime start, LocalDateTime end) {

    boolean overlaps(Interval other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
