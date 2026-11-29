package com.duoc.pixelmeet.api.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los valores por defecto de la configuracion del JWT. */
class JwtPropertiesTest {

    @Test
    void conservaLosValoresConfigurados() {
        // Arrange / Act
        JwtProperties props = new JwtProperties("secreto", 30, "mi-emisor");

        // Assert
        assertThat(props.secret()).isEqualTo("secreto");
        assertThat(props.expirationMinutes()).isEqualTo(30);
        assertThat(props.issuer()).isEqualTo("mi-emisor");
    }

    @Test
    void expiracionCeroONegativaUsa60Minutos() {
        // Arrange / Act
        JwtProperties cero = new JwtProperties("s", 0, "emisor");
        JwtProperties negativa = new JwtProperties("s", -5, "emisor");

        // Assert
        assertThat(cero.expirationMinutes()).isEqualTo(60);
        assertThat(negativa.expirationMinutes()).isEqualTo(60);
    }

    @Test
    void emisorNuloOVacioUsaElEmisorPorDefecto() {
        // Arrange / Act
        JwtProperties nulo = new JwtProperties("s", 60, null);
        JwtProperties vacio = new JwtProperties("s", 60, "   ");

        // Assert
        assertThat(nulo.issuer()).isEqualTo("pixelmeet-api");
        assertThat(vacio.issuer()).isEqualTo("pixelmeet-api");
    }
}
