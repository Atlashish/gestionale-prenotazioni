package com.atlashish.prenotazioni.booking;

import com.atlashish.prenotazioni.availability.AvailabilityService;
import com.atlashish.prenotazioni.booking.BookingDtos.AdminBookingRequest;
import com.atlashish.prenotazioni.booking.BookingDtos.AdminBookingView;
import com.atlashish.prenotazioni.booking.BookingDtos.MoveRequest;
import com.atlashish.prenotazioni.booking.BookingDtos.PublicBookingRequest;
import com.atlashish.prenotazioni.booking.BookingDtos.PublicBookingView;
import com.atlashish.prenotazioni.catalog.ServiceOffering;
import com.atlashish.prenotazioni.catalog.ServiceOfferingRepository;
import com.atlashish.prenotazioni.catalog.StaffMember;
import com.atlashish.prenotazioni.catalog.StaffMemberRepository;
import com.atlashish.prenotazioni.config.ApiException;
import com.atlashish.prenotazioni.config.SalonProperties;
import com.atlashish.prenotazioni.notification.BookingNotice;
import com.atlashish.prenotazioni.security.CurrentUser;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class BookingService {

    /** PostgreSQL: exclusion constraint violated, or deadlock between two clashing inserts. */
    private static final Set<String> CLASH_STATES = Set.of("23P01", "40P01");

    private final BookingRepository bookings;
    private final ServiceOfferingRepository services;
    private final StaffMemberRepository staff;
    private final AvailabilityService availability;
    private final ApplicationEventPublisher events;
    private final SalonProperties salon;
    private final Clock clock;

    BookingService(BookingRepository bookings, ServiceOfferingRepository services, StaffMemberRepository staff,
                   AvailabilityService availability, ApplicationEventPublisher events, SalonProperties salon,
                   Clock clock) {
        this.bookings = bookings;
        this.services = services;
        this.staff = staff;
        this.availability = availability;
        this.events = events;
        this.salon = salon;
        this.clock = clock;
    }

    public PublicBookingView bookOnline(PublicBookingRequest r) {
        requireReasonableUse(r.customerEmail().strip());
        StaffMember member = availability.findStaffFor(r.serviceId(), r.staffId(), r.startsAt())
                .orElseThrow(BookingService::slotTaken);
        return publicView(create(findService(r.serviceId()), member, r.startsAt(), r.customer()));
    }

    /** Anyone can type anyone's address: this keeps the form from flooding a stranger's inbox. */
    private void requireReasonableUse(String email) {
        long recent = bookings.countCreatedSince(email, LocalDateTime.now(clock).minusDays(1));
        if (recent >= salon.maxDailyBookingsPerEmail()) {
            throw ApiException.rejected("Troppe prenotazioni con questa email. Chiama il salone: " + salon.phone() + ".");
        }
    }

    /** The desk may book outside opening hours or at short notice, but never on top of another booking. */
    public AdminBookingView bookAtDesk(AdminBookingRequest r, CurrentUser user) {
        requireOwnAgenda(user, r.staffId());
        return AdminBookingView.of(create(findService(r.serviceId()), findStaff(r.staffId()), r.startsAt(), r.customer()));
    }

    private Booking create(ServiceOffering service, StaffMember member, LocalDateTime startsAt, Customer customer) {
        LocalDateTime now = LocalDateTime.now(clock);
        Booking booking = new Booking(service, member, startsAt, customer, now);
        skipReminderIfTooClose(booking, now);
        saveOrReportClash(booking);
        notifyCustomer(BookingNotice.Kind.CONFIRMED, booking);
        return booking;
    }

    @Transactional(readOnly = true)
    public PublicBookingView findByToken(UUID token) {
        return publicView(requireByToken(token));
    }

    public PublicBookingView cancelByToken(UUID token) {
        Booking booking = requireByToken(token);
        if (!isCancellable(booking)) {
            throw ApiException.rejected("Questa prenotazione non si può più annullare online. Chiama il salone: "
                    + salon.phone() + ".");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        notifyCustomer(BookingNotice.Kind.CANCELLED, booking);
        return publicView(booking);
    }

    @Transactional(readOnly = true)
    public List<AdminBookingView> agenda(LocalDateTime from, LocalDateTime to, CurrentUser user) {
        return bookings.findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(from, to).stream()
                .filter(b -> user.canSee(b.getStaff().getId()))
                .map(AdminBookingView::of)
                .toList();
    }

    public AdminBookingView changeStatus(Long id, BookingStatus status, CurrentUser user) {
        Booking booking = requireOwn(id, user);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.rejected("La prenotazione è annullata: creane una nuova.");
        }
        boolean finished = status == BookingStatus.COMPLETED || status == BookingStatus.NO_SHOW;
        if (finished && booking.getStartsAt().isAfter(LocalDateTime.now(clock))) {
            throw ApiException.rejected("L'appuntamento non è ancora iniziato.");
        }
        booking.setStatus(status);
        if (status == BookingStatus.CANCELLED) {
            notifyCustomer(BookingNotice.Kind.CANCELLED, booking);
        }
        return AdminBookingView.of(booking);
    }

    public AdminBookingView move(Long id, MoveRequest r, CurrentUser user) {
        Booking booking = requireOwn(id, user);
        requireOwnAgenda(user, r.staffId());
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw ApiException.rejected("Si possono spostare solo le prenotazioni confermate.");
        }
        booking.moveTo(findStaff(r.staffId()), r.startsAt());
        skipReminderIfTooClose(booking, LocalDateTime.now(clock));
        saveOrReportClash(booking);
        notifyCustomer(BookingNotice.Kind.MOVED, booking);
        return AdminBookingView.of(booking);
    }

    private void saveOrReportClash(Booking booking) {
        try {
            bookings.saveAndFlush(booking);
        } catch (RuntimeException e) {
            for (Throwable t = e; t != null; t = t.getCause()) {
                if (t instanceof SQLException sql && CLASH_STATES.contains(sql.getSQLState())) {
                    throw slotTaken();
                }
            }
            throw e;
        }
    }

    /** The confirmation just sent is reminder enough for an appointment within the reminder window. */
    private void skipReminderIfTooClose(Booking booking, LocalDateTime now) {
        if (!booking.getStartsAt().isAfter(now.plusHours(salon.reminderHours()))) {
            booking.markReminded(now);
        }
    }

    private void notifyCustomer(BookingNotice.Kind kind, Booking booking) {
        if (booking.getCustomerEmail() != null) {
            events.publishEvent(BookingNotice.of(kind, booking));
        }
    }

    private PublicBookingView publicView(Booking b) {
        return new PublicBookingView(b.getToken(), b.getService().getName(), b.getStaff().getName(), b.getStartsAt(),
                b.getEndsAt(), b.getPriceCents(), b.getStatus(), isCancellable(b));
    }

    private boolean isCancellable(Booking b) {
        return b.getStatus() == BookingStatus.CONFIRMED
                && !b.getStartsAt().isBefore(LocalDateTime.now(clock).plusHours(salon.cancelNoticeHours()));
    }

    private Booking requireByToken(UUID token) {
        return bookings.findByToken(token).orElseThrow(BookingService::bookingNotFound);
    }

    /** Someone else's booking looks the same as a missing one. */
    private Booking requireOwn(Long id, CurrentUser user) {
        return bookings.findById(id).filter(b -> user.canSee(b.getStaff().getId()))
                .orElseThrow(BookingService::bookingNotFound);
    }

    private static void requireOwnAgenda(CurrentUser user, Long staffId) {
        if (!user.canSee(staffId)) {
            throw ApiException.rejected("Puoi gestire solo la tua agenda.");
        }
    }

    private ServiceOffering findService(Long id) {
        return services.findById(id).orElseThrow(() -> ApiException.notFound("Servizio non trovato."));
    }

    private StaffMember findStaff(Long id) {
        return staff.findById(id).orElseThrow(() -> ApiException.notFound("Collaboratore non trovato."));
    }

    private static ApiException slotTaken() {
        return ApiException.conflict("Questo orario non è più libero. Scegline un altro.");
    }

    private static ApiException bookingNotFound() {
        return ApiException.notFound("Prenotazione non trovata.");
    }
}
