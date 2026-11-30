package com.edu.parking_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Reloj del sistema como dependencia, para que las reglas que dependen de la hora actual (ingreso,
 * salida, cancelación) se puedan probar con una hora fija.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
