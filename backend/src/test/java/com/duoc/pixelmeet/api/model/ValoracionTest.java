package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la creacion y actualizacion de una valoracion. */
class ValoracionTest {

    @Test
    void actualizarCambiaLasEstrellas() {
        // Arrange
        Valoracion v = new Valoracion(new Evento(), new Usuario(), 3, LocalDateTime.of(2026, 11, 1, 12, 0));

        // Act
        v.actualizar(5, LocalDateTime.of(2026, 11, 2, 12, 0));

        // Assert
        assertThat(v.getEstrellas()).isEqualTo(5);
        assertThat(v.getId()).isNull();
        assertThat(new Valoracion().getEstrellas()).isZero();
    }
}
