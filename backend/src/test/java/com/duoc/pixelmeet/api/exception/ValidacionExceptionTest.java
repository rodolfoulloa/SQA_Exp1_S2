package com.duoc.pixelmeet.api.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que la excepcion de regla de negocio conserve el campo y el mensaje. */
class ValidacionExceptionTest {

    @Test
    void conservaCampoYMensaje() {
        // Arrange
        String campo = "fechaHora";

        // Act
        ValidacionException ex = new ValidacionException(campo, "La fecha del evento debe ser futura");

        // Assert
        assertThat(ex.getCampo()).isEqualTo("fechaHora");
        assertThat(ex).hasMessage("La fecha del evento debe ser futura");
    }
}
