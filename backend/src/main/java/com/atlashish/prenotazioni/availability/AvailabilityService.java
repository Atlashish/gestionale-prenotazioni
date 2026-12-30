package com.atlashish.prenotazioni.availability;

import com.atlashish.prenotazioni.booking.Booking;
import com.atlashish.prenotazioni.booking.BookingRepository;
import com.atlashish.prenotazioni.catalog.ServiceOffering;
import com.atlashish.prenotazioni.catalog.ServiceOfferingRepository;
import com.atlashish.prenotazioni.catalog.StaffMember;
import com.atlashish.prenotazioni.catalog.StaffMemberRepository;
import com.atlashish.prenotazioni.catalog.TimeOff;
import com.atlashish.prenotazioni.catalog.TimeOffRepository;
import com.atlashish.prenotazioni.config.ApiException;
import com.atlashish.prenotazioni.config.SalonProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
public class AvailabilityService {

    public record Slot(LocalTime time, boolean free) {
    }

    public record Day(LocalDate date, List<Slot> slots) {
    }

    private final ServiceOfferingRepository services;
    private final StaffMemberRepository staff;
    private final TimeOffRepository timeOff;
    private final BookingRepository bookings;
    private final SalonProperties salon;
    private final Clock clock;

    AvailabilityService(ServiceOfferingRepository services, StaffMemberRepository staff, TimeOffRepository timeOff,
                        BookingRepository bookings, SalonProperties salon, Clock clock) {
        this.services = services;
        this.staff = staff;
        this.timeOff = timeOff;
        this.bookings = bookings;
        this.salon = salon;
        this.clock = clock;
    }

    /** Slots for a range of days. Without a staff id a slot is free if anyone can take it. */
    public List<Day> days(Long serviceId, Long staffId, LocalDate from, int count) {
        ServiceOffering service = activeService(serviceId);
        List<StaffMember> candidates = candidates(serviceId, staffId);
        Occupancy occupancy = occupancy(from, from.plusDays(count));

        List<Day> days = new ArrayList<>();
        for (LocalDate date = from; date.isBefore(from.plusDays(count)); date = date.plusDays(1)) {
            SortedMap<LocalDateTime, Boolean> merged = new TreeMap<>();
            for (StaffMember member : candidates) {
                slots(member, date, service, occupancy)
                        .forEach((start, free) -> merged.merge(start, free, Boolean::logicalOr));
            }
            days.add(new Day(date, merged.entrySet().stream()
                    .map(e -> new Slot(e.getKey().toLocalTime(), e.getValue())).toList()));
        }
        return days;
    }

    /** Who can take this exact appointment. With no preference, whoever has the lightest day. */
    public Optional<StaffMember> findStaffFor(Long serviceId, Long staffId, LocalDateTime start) {
        ServiceOffering service = activeService(serviceId);
        LocalDate date = start.toLocalDate();
        Occupancy occupancy = occupancy(date, date.plusDays(1));
        return candidates(serviceId, staffId).stream()
                .filter(member -> slots(member, date, service, occupancy).getOrDefault(start, false))
                .min(Comparator.comparingLong(member -> occupancy.bookingsOf(member.getId())));
    }

    private SortedMap<LocalDateTime, Boolean> slots(StaffMember member, LocalDate date, ServiceOffering service,
                                                    Occupancy occupancy) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Interval> shifts = member.getWorkingHours().stream()
                .filter(h -> h.getDay() == date.getDayOfWeek())
                .map(h -> new Interval(date.atTime(h.getStartTime()), date.atTime(h.getEndTime())))
                .toList();
        return SlotCalculator.slots(shifts, occupancy.busy(member.getId()),
                Duration.ofMinutes(service.getDurationMinutes()), Duration.ofMinutes(salon.slotMinutes()),
                now.plusHours(salon.minNoticeHours()),
                now.toLocalDate().plusDays(salon.maxDaysAhead()).atTime(LocalTime.MAX));
    }

    private ServiceOffering activeService(Long id) {
        return services.findById(id).filter(ServiceOffering::isActive)
                .orElseThrow(() -> ApiException.notFound("Questo servizio non è più disponibile."));
    }

    private List<StaffMember> candidates(Long serviceId, Long staffId) {
        return staff.findByActiveTrueOrderByName().stream()
                .filter(member -> staffId == null || member.getId().equals(staffId))
                .filter(member -> member.offers(serviceId))
                .toList();
    }

    private Occupancy occupancy(LocalDate from, LocalDate to) {
        return new Occupancy(
                bookings.findActiveOverlapping(from.atStartOfDay(), to.atStartOfDay()),
                timeOff.findOverlapping(from.atStartOfDay(), to.atStartOfDay()));
    }

    private record Occupancy(List<Booking> bookings, List<TimeOff> timeOff) {

        List<Interval> busy(Long staffId) {
            return Stream.concat(
                    bookings.stream().filter(b -> b.getStaff().getId().equals(staffId))
                            .map(b -> new Interval(b.getStartsAt(), b.getEndsAt())),
                    timeOff.stream().filter(t -> t.appliesTo(staffId))
                            .map(t -> new Interval(t.getStartsAt(), t.getEndsAt()))).toList();
        }

        long bookingsOf(Long staffId) {
            return bookings.stream().filter(b -> b.getStaff().getId().equals(staffId)).count();
        }
    }
}
