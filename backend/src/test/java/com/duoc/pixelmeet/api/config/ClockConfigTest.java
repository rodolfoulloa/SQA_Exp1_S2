package com.duoc.pixelmeet.api.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que el reloj de la aplicacion use la hora real de Chile. */
class ClockConfigTest {

    @Test
    void elRelojUsaLaZonaHorariaDeSantiago() {
        // Arrange
        ClockConfig config = new ClockConfig();
        Instant antes = Instant.now();

        // Act
        Clock clock = config.clock();

        // Assert
        assertThat(clock.getZone()).isEqualTo(ZoneId.of("America/Santiago"));
        assertThat(clock.instant()).isAfterOrEqualTo(antes);
    }
}
