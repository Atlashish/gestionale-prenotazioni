package com.atlashish.prenotazioni.booking;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public final class BookingDtos {

    /** Blank passes here because @NotBlank already reports it, with a clearer message. */
    private static final String PHONE = "\\s*|\\+?[0-9 ]{6,20}";

    /**
     * The name ends up in an email to an address nobody has verified: no line breaks, links or
     * domains, so the form cannot be used to send messages in the salon's name.
     */
    private static final String NAME = "(?:[\\p{L}\\p{M}'’ -]|\\.(?= |$))*";

    private BookingDtos() {
    }

    public record PublicBookingRequest(
            @NotNull(message = "Scegli un servizio") Long serviceId,
            Long staffId,
            @NotNull(message = "Scegli un orario") LocalDateTime startsAt,
            @NotBlank(message = "Scrivi nome e cognome") @Size(max = 120)
            @Pattern(regexp = NAME, message = "Usa solo lettere, spazi, apostrofi e trattini") String customerName,
            @NotBlank(message = "Scrivi la tua email") @Email(message = "Email non valida") @Size(max = 160) String customerEmail,
            @NotBlank(message = "Scrivi il tuo telefono") @Pattern(regexp = PHONE, message = "Telefono non valido") String customerPhone,
            @Size(max = 500, message = "Massimo 500 caratteri") String notes,
            @AssertTrue(message = "Serve il consenso per gestire la prenotazione") boolean privacyAccepted) {

        Customer customer() {
            return new Customer(customerName, customerEmail, customerPhone, notes);
        }
    }

    /** Bookings taken by phone or at the desk: the email is optional. */
    public record AdminBookingRequest(
            @NotNull(message = "Scegli un servizio") Long serviceId,
            @NotNull(message = "Scegli con chi") Long staffId,
            @NotNull(message = "Scegli giorno e ora") LocalDateTime startsAt,
            @NotBlank(message = "Scrivi il nome") @Size(max = 120) String customerName,
            @Email(message = "Email non valida") @Size(max = 160) String customerEmail,
            @NotBlank(message = "Scrivi il telefono") @Pattern(regexp = PHONE, message = "Telefono non valido") String customerPhone,
            @Size(max = 500, message = "Massimo 500 caratteri") String notes) {

        Customer customer() {
            return new Customer(customerName, customerEmail, customerPhone, notes);
        }
    }

    public record StatusRequest(@NotNull BookingStatus status) {
    }

    public record MoveRequest(@NotNull Long staffId, @NotNull LocalDateTime startsAt) {
    }

    /** What the customer sees through their private link: no contact details. */
    public record PublicBookingView(UUID token, String serviceName, String staffName, LocalDateTime startsAt,
                                    LocalDateTime endsAt, int priceCents, BookingStatus status, boolean cancellable) {
    }

    public record AdminBookingView(Long id, Long serviceId, String serviceName, Long staffId, String staffName,
                                   LocalDateTime startsAt, LocalDateTime endsAt, int priceCents, BookingStatus status,
                                   String customerName, String customerEmail, String customerPhone, String notes) {
        static AdminBookingView of(Booking b) {
            return new AdminBookingView(b.getId(), b.getService().getId(), b.getService().getName(),
                    b.getStaff().getId(), b.getStaff().getName(), b.getStartsAt(), b.getEndsAt(), b.getPriceCents(),
                    b.getStatus(), b.getCustomerName(), b.getCustomerEmail(), b.getCustomerPhone(), b.getNotes());
        }
    }
}
