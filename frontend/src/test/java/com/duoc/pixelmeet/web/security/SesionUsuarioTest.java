package com.duoc.pixelmeet.web.security;

import com.duoc.pixelmeet.web.Datos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida el acceso al usuario autenticado y a su JWT desde el contexto de seguridad. */
class SesionUsuarioTest {

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void conUsuarioAutenticadoDevuelveSuToken() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(Datos.gamer());

        // Act
        String token = SesionUsuario.token();

        // Assert
        assertThat(token).isEqualTo(Datos.TOKEN_GAMER);
        assertThat(SesionUsuario.actual().username()).isEqualTo("gamer1");
    }

    @Test
    void sinAutenticacionLanzaExcepcion() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act + Assert
        assertThatThrownBy(SesionUsuario::actual)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No hay un usuario autenticado");
    }

    @Test
    void principalQueNoEsApiUserLanzaExcepcion() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("otro", "clave"));

        // Act + Assert
        assertThatThrownBy(SesionUsuario::token).isInstanceOf(IllegalStateException.class);
    }
}
