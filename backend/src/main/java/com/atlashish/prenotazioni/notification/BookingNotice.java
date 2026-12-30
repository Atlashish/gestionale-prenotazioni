package com.atlashish.prenotazioni.notification;

import com.atlashish.prenotazioni.booking.Booking;

import java.time.LocalDateTime;
import java.util.UUID;

/** A snapshot of the booking, safe to use after the transaction has ended. */
public record BookingNotice(Kind kind, Long bookingId, UUID token, String customerName, String customerEmail, String serviceName,
                            String staffName, LocalDateTime startsAt) {

    public enum Kind { CONFIRMED, MOVED, CANCELLED, REMINDER }

    public static BookingNotice of(Kind kind, Booking b) {
        return new BookingNotice(kind, b.getId(), b.getToken(), b.getCustomerName(), b.getCustomerEmail(),
                b.getService().getName(), b.getStaff().getName(), b.getStartsAt());
    }
}
