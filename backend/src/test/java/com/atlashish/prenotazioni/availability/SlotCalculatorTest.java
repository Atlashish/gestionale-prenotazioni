package com.atlashish.prenotazioni.availability;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SlotCalculatorTest {

    private static final LocalDateTime DAY = LocalDateTime.parse("2026-03-04T00:00");

    @Test
    void appointmentMustEndWithinTheShift() {
        assertThat(free(List.of(span("09:00", "10:00")), List.of(), 45)).containsExactly("09:00", "09:15");
    }

    @Test
    void appointmentCannotRunThroughTheLunchBreak() {
        assertThat(free(List.of(span("12:00", "13:00"), span("14:00", "15:00")), List.of(), 60))
                .containsExactly("12:00", "14:00");
    }

    @Test
    void backToBackAppointmentsAreAllowed() {
        assertThat(free(List.of(span("09:00", "11:00")), List.of(span("09:30", "10:00")), 30))
                .containsExactly("09:00", "10:00", "10:15", "10:30");
    }

    @Test
    void slotsOutsideTheBookingWindowAreShownAsTaken() {
        var slots = SlotCalculator.slots(List.of(span("09:00", "10:00")), List.of(), Duration.ofMinutes(15),
                Duration.ofMinutes(15), at("09:20"), at("09:40"));
        assertThat(slots).hasSize(4);
        assertThat(slots.entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey))
                .containsExactly(at("09:30"));
    }

    private static List<String> free(List<Interval> shifts, List<Interval> busy, int minutes) {
        return SlotCalculator.slots(shifts, busy, Duration.ofMinutes(minutes), Duration.ofMinutes(15), DAY,
                        DAY.plusDays(1)).entrySet().stream()
                .filter(Map.Entry::getValue).map(e -> e.getKey().toLocalTime().toString()).toList();
    }

    private static Interval span(String from, String to) {
        return new Interval(at(from), at(to));
    }

    private static LocalDateTime at(String time) {
        return DAY.with(LocalTime.parse(time));
    }
}
