package com.duoc.pixelmeet.api.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que la excepcion de recurso inexistente conserve su mensaje. */
class RecursoNoEncontradoExceptionTest {

    @Test
    void conservaElMensaje() {
        // Arrange
        String mensaje = "Evento no encontrado";

        // Act
        RecursoNoEncontradoException ex = new RecursoNoEncontradoException(mensaje);

        // Assert
        assertThat(ex).hasMessage(mensaje).isInstanceOf(RuntimeException.class);
    }
}
