package com.atlashish.prenotazioni.notification;

import com.atlashish.prenotazioni.booking.BookingRepository;
import com.atlashish.prenotazioni.config.SalonProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Reminds customers of tomorrow's appointments, once each. */
@Component
public class ReminderJob {

    private final BookingRepository bookings;
    private final ApplicationEventPublisher events;
    private final SalonProperties salon;
    private final Clock clock;

    ReminderJob(BookingRepository bookings, ApplicationEventPublisher events, SalonProperties salon, Clock clock) {
        this.bookings = bookings;
        this.events = events;
        this.salon = salon;
        this.clock = clock;
    }

    @Scheduled(cron = "0 */10 * * * *")
    @Transactional
    public void remind() {
        LocalDateTime now = LocalDateTime.now(clock);
        for (var booking : bookings.findToRemind(now, now.plusHours(salon.reminderHours()))) {
            booking.markReminded(now);
            events.publishEvent(BookingNotice.of(BookingNotice.Kind.REMINDER, booking));
        }
    }
}
