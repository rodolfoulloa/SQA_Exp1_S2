package com.duoc.pixelmeet.api.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que los filtros de busqueda conserven las listas recibidas. */
class FiltrosDtoTest {

    @Test
    void conservaLasListasDeValores() {
        // Arrange
        List<String> juegos = List.of("Valorant", "Tekken 8");

        // Act
        FiltrosDto dto = new FiltrosDto(juegos, List.of("Torneo"), List.of("Chile"), List.of("Santiago"),
                List.of("PRESENCIAL", "ONLINE"));

        // Assert
        assertThat(dto.videojuegos()).containsExactly("Valorant", "Tekken 8");
        assertThat(dto.tipos()).containsExactly("Torneo");
        assertThat(dto.paises()).containsExactly("Chile");
        assertThat(dto.ciudades()).containsExactly("Santiago");
        assertThat(dto.modalidades()).containsExactly("PRESENCIAL", "ONLINE");
    }
}
