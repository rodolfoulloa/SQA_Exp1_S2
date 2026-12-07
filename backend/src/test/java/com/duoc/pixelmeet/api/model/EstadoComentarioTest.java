package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los estados de moderacion que puede tener un comentario. */
class EstadoComentarioTest {

    @Test
    void incluyePublicadoEnRevisionYRechazado() {
        // Arrange
        String nombre = "EN_REVISION";

        // Act
        EstadoComentario estado = EstadoComentario.valueOf(nombre);

        // Assert
        assertThat(estado).isEqualTo(EstadoComentario.EN_REVISION);
        assertThat(EstadoComentario.values()).containsExactly(EstadoComentario.PUBLICADO,
                EstadoComentario.EN_REVISION, EstadoComentario.RECHAZADO);
    }
}
