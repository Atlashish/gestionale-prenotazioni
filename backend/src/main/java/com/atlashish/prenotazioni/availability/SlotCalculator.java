package com.atlashish.prenotazioni.availability;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/** The booking rules in their pure form: no database, no clock, easy to test. */
final class SlotCalculator {

    private SlotCalculator() {
    }

    /**
     * Every start time on the grid inside the shifts, with whether an appointment of the given
     * length can start there: it must fit in the shift, avoid busy spans and respect the notice.
     */
    static SortedMap<LocalDateTime, Boolean> slots(List<Interval> shifts, List<Interval> busy, Duration length,
                                                   Duration step, LocalDateTime earliest, LocalDateTime latest) {
        SortedMap<LocalDateTime, Boolean> slots = new TreeMap<>();
        for (Interval shift : shifts) {
            for (LocalDateTime start = shift.start(); start.isBefore(shift.end()); start = start.plus(step)) {
                Interval wanted = new Interval(start, start.plus(length));
                boolean free = !wanted.end().isAfter(shift.end())
                        && !start.isBefore(earliest)
                        && !start.isAfter(latest)
                        && busy.stream().noneMatch(wanted::overlaps);
                slots.merge(start, free, Boolean::logicalOr);
            }
        }
        return slots;
    }
}
