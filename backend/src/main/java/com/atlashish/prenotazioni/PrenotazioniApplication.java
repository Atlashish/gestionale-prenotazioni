package com.atlashish.prenotazioni;

import com.atlashish.prenotazioni.config.SalonProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@SpringBootApplication
@EnableConfigurationProperties(SalonProperties.class)
@EnableAsync
@EnableScheduling
public class PrenotazioniApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrenotazioniApplication.class, args);
    }

    /** All "now" checks use the salon's own time zone, wherever the server runs. */
    @Bean
    Clock clock(SalonProperties salon) {
        return Clock.system(salon.timeZone());
    }
}
