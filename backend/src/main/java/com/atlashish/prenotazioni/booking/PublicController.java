package com.atlashish.prenotazioni.booking;

import com.atlashish.prenotazioni.availability.AvailabilityService;
import com.atlashish.prenotazioni.booking.BookingDtos.PublicBookingRequest;
import com.atlashish.prenotazioni.booking.BookingDtos.PublicBookingView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.PublicStaffView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.ServiceView;
import com.atlashish.prenotazioni.catalog.CatalogService;
import com.atlashish.prenotazioni.config.SalonProperties;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Everything a customer can do without an account. */
@RestController
@RequestMapping("/api/public")
class PublicController {

    private static final int MAX_DAYS_PER_REQUEST = 31;

    record SalonView(String name, String tagline, String address, String phone, LocalDate today,
                     String timeZone, int maxDaysAhead,
                     int cancelNoticeHours) {
    }

    private final CatalogService catalog;
    private final AvailabilityService availability;
    private final BookingService bookings;
    private final SalonProperties salon;
    private final Clock clock;

    PublicController(CatalogService catalog, AvailabilityService availability, BookingService bookings,
                     SalonProperties salon, Clock clock) {
        this.catalog = catalog;
        this.availability = availability;
        this.bookings = bookings;
        this.salon = salon;
        this.clock = clock;
    }

    @GetMapping("/salon")
    SalonView salon() {
        return new SalonView(salon.name(), salon.tagline(), salon.address(), salon.phone(), LocalDate.now(clock),
                salon.timeZone().getId(), salon.maxDaysAhead(), salon.cancelNoticeHours());
    }

    @GetMapping("/services")
    List<ServiceView> services() {
        return catalog.activeServices();
    }

    @GetMapping("/staff")
    List<PublicStaffView> staff() {
        return catalog.activeStaff();
    }

    @GetMapping("/availability")
    List<AvailabilityService.Day> availability(@RequestParam Long serviceId,
                                               @RequestParam(required = false) Long staffId,
                                               @RequestParam LocalDate from,
                                               @RequestParam(defaultValue = "14") int days) {
        return availability.days(serviceId, staffId, from, Math.max(1, Math.min(days, MAX_DAYS_PER_REQUEST)));
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    PublicBookingView book(@Valid @RequestBody PublicBookingRequest request) {
        return bookings.bookOnline(request);
    }

    @GetMapping("/bookings/{token}")
    PublicBookingView booking(@PathVariable UUID token) {
        return bookings.findByToken(token);
    }

    @PostMapping("/bookings/{token}/cancel")
    PublicBookingView cancel(@PathVariable UUID token) {
        return bookings.cancelByToken(token);
    }
}
