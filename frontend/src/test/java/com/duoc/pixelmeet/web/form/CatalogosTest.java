package com.duoc.pixelmeet.web.form;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida las listas fijas de juegos y avatares que ofrece el formulario de perfil. */
class CatalogosTest {

    @Test
    void juegosYAvataresSonListasFijasSinRepetidos() {
        // Arrange + Act
        var juegos = Catalogos.JUEGOS;
        var avatares = Catalogos.AVATARES;

        // Assert
        assertThat(juegos).hasSize(12).doesNotHaveDuplicates().contains("Valorant");
        assertThat(avatares).containsExactly("avatar-1", "avatar-2", "avatar-3", "avatar-4");
        assertThatThrownBy(() -> juegos.add("Otro")).isInstanceOf(UnsupportedOperationException.class);
    }
}
