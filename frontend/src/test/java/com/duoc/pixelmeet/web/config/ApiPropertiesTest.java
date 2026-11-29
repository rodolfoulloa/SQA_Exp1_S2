package com.duoc.pixelmeet.web.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los valores por defecto de la conexion con la API. */
class ApiPropertiesTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void sinValoresSeUsanLosPorDefecto(String url) {
        // Arrange
        int sinTiempo = 0;

        // Act
        ApiProperties p = new ApiProperties(url, sinTiempo, -5);

        // Assert
        assertThat(p.baseUrl()).isEqualTo("http://localhost:8080");
        assertThat(p.connectTimeoutMs()).isEqualTo(3000);
        assertThat(p.readTimeoutMs()).isEqualTo(10000);
    }

    @Test
    void valoresValidosSeRespetan() {
        // Arrange
        String url = "http://backend:8080";

        // Act
        ApiProperties p = new ApiProperties(url, 1500, 2500);

        // Assert
        assertThat(p.baseUrl()).isEqualTo(url);
        assertThat(p.connectTimeoutMs()).isEqualTo(1500);
        assertThat(p.readTimeoutMs()).isEqualTo(2500);
    }
}
