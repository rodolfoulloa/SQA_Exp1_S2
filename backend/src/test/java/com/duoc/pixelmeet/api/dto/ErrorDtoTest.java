package com.duoc.pixelmeet.api.dto;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la fabrica del formato unico de error. */
class ErrorDtoTest {

    @Test
    void deArmaElErrorSinCamposYConFechaActual() {
        // Arrange
        Instant antes = Instant.now();

        // Act
        ErrorDto dto = ErrorDto.de(404, "Not Found", "Evento no encontrado", "/api/eventos/99");

        // Assert
        assertThat(dto.estado()).isEqualTo(404);
        assertThat(dto.error()).isEqualTo("Not Found");
        assertThat(dto.mensaje()).isEqualTo("Evento no encontrado");
        assertThat(dto.ruta()).isEqualTo("/api/eventos/99");
        assertThat(dto.campos()).isNull();
        assertThat(dto.fecha()).isAfterOrEqualTo(antes);
    }
}
