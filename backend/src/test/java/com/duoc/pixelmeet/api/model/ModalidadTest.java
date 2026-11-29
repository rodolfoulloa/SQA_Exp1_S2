package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida las modalidades de evento disponibles. */
class ModalidadTest {

    @Test
    void soloExistenPresencialYOnline() {
        // Arrange
        String nombre = "ONLINE";

        // Act
        Modalidad modalidad = Modalidad.valueOf(nombre);

        // Assert
        assertThat(modalidad).isEqualTo(Modalidad.ONLINE);
        assertThat(Modalidad.values()).containsExactly(Modalidad.PRESENCIAL, Modalidad.ONLINE);
        assertThatThrownBy(() -> Modalidad.valueOf("HIBRIDA")).isInstanceOf(IllegalArgumentException.class);
    }
}
