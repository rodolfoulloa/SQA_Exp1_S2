package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los tipos de contenido multimedia de un evento. */
class TipoMediaTest {

    @Test
    void existenFotoYVideo() {
        // Arrange
        String nombre = "FOTO";

        // Act
        TipoMedia tipo = TipoMedia.valueOf(nombre);

        // Assert
        assertThat(tipo).isEqualTo(TipoMedia.FOTO);
        assertThat(TipoMedia.values()).containsExactly(TipoMedia.FOTO, TipoMedia.VIDEO);
    }
}
