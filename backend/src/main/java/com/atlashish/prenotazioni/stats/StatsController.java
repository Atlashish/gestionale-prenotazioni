package com.atlashish.prenotazioni.stats;

import com.atlashish.prenotazioni.booking.Booking;
import com.atlashish.prenotazioni.booking.BookingRepository;
import com.atlashish.prenotazioni.booking.BookingStatus;
import com.atlashish.prenotazioni.config.ApiException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
class StatsController {

    /** Revenue counts completed appointments only; no-show rate is over appointments already dealt with. */
    record Stats(long completed, long upcoming, long noShows, long cancelled, long revenueCents,
                 List<DayRevenue> days, List<Share> services, List<Share> staff) {
    }

    record DayRevenue(LocalDate date, long revenueCents) {
    }

    record Share(String name, long count, long revenueCents) {
    }

    private final BookingRepository bookings;

    StatsController(BookingRepository bookings) {
        this.bookings = bookings;
    }

    @GetMapping("/api/admin/stats")
    @Transactional(readOnly = true)
    Stats stats(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        if (to.isBefore(from) || from.plusYears(1).isBefore(to)) {
            throw ApiException.rejected("Scegli un periodo di al massimo un anno.");
        }
        List<Booking> all = bookings.findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Map<BookingStatus, Long> byStatus = all.stream()
                .collect(Collectors.groupingBy(Booking::getStatus, Collectors.counting()));
        List<Booking> completed = all.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).toList();

        Map<LocalDate, Long> perDay = completed.stream().collect(Collectors.groupingBy(
                b -> b.getStartsAt().toLocalDate(), Collectors.summingLong(Booking::getPriceCents)));
        List<DayRevenue> days = new ArrayList<>();
        from.datesUntil(to.plusDays(1)).forEach(d -> days.add(new DayRevenue(d, perDay.getOrDefault(d, 0L))));

        return new Stats(completed.size(),
                byStatus.getOrDefault(BookingStatus.CONFIRMED, 0L),
                byStatus.getOrDefault(BookingStatus.NO_SHOW, 0L),
                byStatus.getOrDefault(BookingStatus.CANCELLED, 0L),
                revenue(completed), days,
                shares(completed, b -> b.getService().getName()),
                shares(completed, b -> b.getStaff().getName()));
    }

    private static List<Share> shares(List<Booking> bookings, Function<Booking, String> by) {
        return bookings.stream().collect(Collectors.groupingBy(by)).entrySet().stream()
                .map(e -> new Share(e.getKey(), e.getValue().size(), revenue(e.getValue())))
                .sorted(Comparator.comparingLong(Share::revenueCents).reversed())
                .toList();
    }

    private static long revenue(List<Booking> bookings) {
        return bookings.stream().mapToLong(Booking::getPriceCents).sum();
    }
}
