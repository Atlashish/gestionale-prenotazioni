package com.atlashish.prenotazioni.notification;

import com.atlashish.prenotazioni.config.SalonProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Writes to the customer only once the booking is safely stored, and off the request thread:
 * a slow or broken mail server never blocks or undoes a booking.
 */
@Component
class CustomerMailer {

    private static final Logger log = LoggerFactory.getLogger(CustomerMailer.class);
    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("EEEE d MMMM 'alle' HH:mm", Locale.ITALIAN);

    private final JavaMailSender mail;
    private final SalonProperties salon;
    private final boolean mailConfigured;

    CustomerMailer(JavaMailSender mail, SalonProperties salon, @Value("${spring.mail.host:}") String host) {
        this.mail = mail;
        this.salon = salon;
        this.mailConfigured = StringUtils.hasText(host);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void send(BookingNotice notice) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(salon.mailFrom());
        message.setTo(notice.customerEmail());
        message.setSubject(subject(notice));
        message.setText(body(notice));
        if (!mailConfigured) {
            // The text holds personal data and the private link: it is printed for invented customers only.
            if (salon.logEmails()) {
                log.info("MAIL_HOST not set, email not sent:\n--- {}\n{}", message.getSubject(), message.getText());
            } else {
                log.warn("MAIL_HOST not set: {} email for booking #{} not sent", notice.kind(), notice.bookingId());
            }
            return;
        }
        try {
            mail.send(message);
        } catch (MailException e) {
            log.error("Could not send the {} email for booking #{}", notice.kind(), notice.bookingId(), e);
        }
    }

    private String subject(BookingNotice n) {
        return switch (n.kind()) {
            case CONFIRMED -> "Prenotazione confermata: " + n.startsAt().format(WHEN);
            case MOVED -> "Appuntamento spostato a " + n.startsAt().format(WHEN);
            case CANCELLED -> "Prenotazione annullata: " + n.startsAt().format(WHEN);
            case REMINDER -> "Promemoria: ti aspettiamo " + n.startsAt().format(WHEN);
        };
    }

    private String body(BookingNotice n) {
        String opening = switch (n.kind()) {
            case CONFIRMED -> "la tua prenotazione è confermata.";
            case MOVED -> "il tuo appuntamento è stato spostato. Ecco i nuovi dettagli.";
            case CANCELLED -> "la tua prenotazione è stata annullata.";
            case REMINDER -> "ti ricordiamo il tuo appuntamento.";
        };
        String link = n.kind() == BookingNotice.Kind.CANCELLED
                ? "Per prenotare di nuovo: " + salon.publicUrl() + "/prenota"
                : "Per rivedere o annullare la prenotazione: " + salon.publicUrl() + "/prenotazione/" + n.token();
        return """
                Ciao %s,
                %s

                %s con %s
                %s

                %s

                %s
                %s
                Tel. %s
                """.formatted(n.customerName(), opening, n.serviceName(), n.staffName(), n.startsAt().format(WHEN),
                link, salon.name(), salon.address(), salon.phone());
    }
}
