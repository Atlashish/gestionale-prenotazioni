package com.atlashish.prenotazioni.booking;

import com.atlashish.prenotazioni.booking.BookingDtos.AdminBookingRequest;
import com.atlashish.prenotazioni.booking.BookingDtos.AdminBookingView;
import com.atlashish.prenotazioni.booking.BookingDtos.MoveRequest;
import com.atlashish.prenotazioni.booking.BookingDtos.StatusRequest;
import com.atlashish.prenotazioni.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/bookings")
class BookingAdminController {

    private final BookingService bookings;

    BookingAdminController(BookingService bookings) {
        this.bookings = bookings;
    }

    @GetMapping
    List<AdminBookingView> agenda(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                  @AuthenticationPrincipal CurrentUser user) {
        return bookings.agenda(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdminBookingView create(@Valid @RequestBody AdminBookingRequest request, @AuthenticationPrincipal CurrentUser user) {
        return bookings.bookAtDesk(request, user);
    }

    @PutMapping("/{id}/status")
    AdminBookingView changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request,
                                  @AuthenticationPrincipal CurrentUser user) {
        return bookings.changeStatus(id, request.status(), user);
    }

    @PutMapping("/{id}/time")
    AdminBookingView move(@PathVariable Long id, @Valid @RequestBody MoveRequest request,
                          @AuthenticationPrincipal CurrentUser user) {
        return bookings.move(id, request, user);
    }
}
