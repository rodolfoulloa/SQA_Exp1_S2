package com.duoc.pixelmeet.api.dto;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que la respuesta del login exponga el token y los datos basicos del usuario. */
class LoginResponseTest {

    @Test
    void conservaTokenYDatosDelUsuario() {
        // Arrange
        Instant expira = Instant.parse("2026-11-01T13:00:00Z");

        // Act
        LoginResponse res = new LoginResponse("jwt", "Bearer", expira, "gamer1", "Camila Rojas", List.of("USER"));

        // Assert
        assertThat(res.token()).isEqualTo("jwt");
        assertThat(res.tipo()).isEqualTo("Bearer");
        assertThat(res.expiraEn()).isEqualTo(expira);
        assertThat(res.username()).isEqualTo("gamer1");
        assertThat(res.nombre()).isEqualTo("Camila Rojas");
        assertThat(res.roles()).containsExactly("USER");
    }
}
