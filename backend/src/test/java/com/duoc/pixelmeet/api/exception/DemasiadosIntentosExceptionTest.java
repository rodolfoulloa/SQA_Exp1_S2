package com.duoc.pixelmeet.api.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que la excepcion de bloqueo por intentos conserve su mensaje. */
class DemasiadosIntentosExceptionTest {

    @Test
    void conservaElMensaje() {
        // Arrange
        String mensaje = "Demasiados intentos fallidos";

        // Act
        DemasiadosIntentosException ex = new DemasiadosIntentosException(mensaje);

        // Assert
        assertThat(ex).hasMessage(mensaje).isInstanceOf(RuntimeException.class);
    }
}
