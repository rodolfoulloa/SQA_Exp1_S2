package com.duoc.pixelmeet.api.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que la excepcion de conflicto conserve el campo y el mensaje. */
class ConflictoExceptionTest {

    @Test
    void conservaCampoYMensaje() {
        // Arrange
        String campo = "correo";

        // Act
        ConflictoException ex = new ConflictoException(campo, "El correo ya está registrado");

        // Assert
        assertThat(ex.getCampo()).isEqualTo("correo");
        assertThat(ex).hasMessage("El correo ya está registrado").isInstanceOf(RuntimeException.class);
    }
}
