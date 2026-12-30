package com.atlashish.prenotazioni.security;

import com.atlashish.prenotazioni.config.SalonProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** On an empty database, creates the admin given in the configuration. */
@Component
@Order(1)
class FirstAdminCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminCreator.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final SalonProperties salon;

    FirstAdminCreator(AppUserRepository users, PasswordEncoder encoder, SalonProperties salon) {
        this.users = users;
        this.encoder = encoder;
        this.salon = salon;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        if (!StringUtils.hasText(salon.adminEmail()) || !StringUtils.hasText(salon.adminPassword())) {
            log.warn("No users yet: set ADMIN_EMAIL and ADMIN_PASSWORD and restart to create the first admin.");
            return;
        }
        users.save(AppUser.admin(salon.adminEmail(), encoder.encode(salon.adminPassword())));
    }
}
