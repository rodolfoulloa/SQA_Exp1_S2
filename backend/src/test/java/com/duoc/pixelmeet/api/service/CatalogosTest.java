package com.duoc.pixelmeet.api.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida las listas blancas de juegos y avatares del perfil. */
class CatalogosTest {

    @Test
    void lasListasBlancasTienenLosValoresEsperadosYSonInmutables() {
        // Arrange
        String juego = "Valorant";

        // Act
        boolean juegoPermitido = Catalogos.JUEGOS.contains(juego);

        // Assert
        assertThat(juegoPermitido).isTrue();
        assertThat(Catalogos.JUEGOS).hasSize(12).doesNotHaveDuplicates();
        assertThat(Catalogos.AVATARES).containsExactly("avatar-1", "avatar-2", "avatar-3", "avatar-4");
        assertThatThrownBy(() -> Catalogos.JUEGOS.add("Otro")).isInstanceOf(UnsupportedOperationException.class);
    }
}
