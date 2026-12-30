package com.atlashish.prenotazioni;

import org.springframework.boot.SpringApplication;

/** Starts the app with invented data and a temporary database: {@code ./mvnw spring-boot:test-run}. */
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.from(PrenotazioniApplication::main)
                .with(EmbeddedPostgresConfig.class)
                .withAdditionalProfiles("demo")
                .run(args);
    }
}
