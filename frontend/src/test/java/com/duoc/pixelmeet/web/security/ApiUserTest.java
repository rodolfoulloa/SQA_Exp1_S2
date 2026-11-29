package com.duoc.pixelmeet.web.security;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida el usuario autenticado: nombre, vencimiento del JWT y que el token no aparezca en logs. */
class ApiUserTest {

    private static ApiUser conExpiracion(Instant expira) {
        return new ApiUser("gamer1", "Camila", List.of("USER"), "secreto.jwt.firmado", expira);
    }

    @Test
    void tokenConFechaPasadaEstaVencido() {
        // Arrange
        ApiUser u = conExpiracion(Instant.now().minusSeconds(60));

        // Act
        boolean vencido = u.tokenVencido();

        // Assert
        assertThat(vencido).isTrue();
    }

    @Test
    void tokenConFechaFuturaOSinFechaNoEstaVencido() {
        // Arrange
        ApiUser vigente = conExpiracion(Instant.now().plusSeconds(3600));
        ApiUser sinFecha = conExpiracion(null);

        // Act
        boolean vigenteVencido = vigente.tokenVencido();

        // Assert
        assertThat(vigenteVencido).isFalse();
        assertThat(sinFecha.tokenVencido()).isFalse();
    }

    @Test
    void nombreEsElUsuarioYToStringNoMuestraElToken() {
        // Arrange
        ApiUser u = conExpiracion(null);

        // Act
        String texto = u.toString();

        // Assert
        assertThat(u.getName()).isEqualTo("gamer1");
        assertThat(texto).isEqualTo("ApiUser[gamer1, roles=[USER]]").doesNotContain("secreto");
    }
}
