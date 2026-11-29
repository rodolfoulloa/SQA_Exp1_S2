package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que el DTO de usuario no exponga la contrasena y ordene los roles. */
class UsuarioDtoTest {

    @Test
    void desdeOrdenaLosRolesYOmiteLaContrasena() {
        // Arrange
        Usuario u = new Usuario("admin", "admin@pixelmeet.cl", "hash-secreto", "Administrador", "admin");
        u.agregarRol(new Rol(Rol.USER));
        u.agregarRol(new Rol(Rol.ADMIN));
        u.setActivo(false);

        // Act
        UsuarioDto dto = UsuarioDto.desde(u);

        // Assert
        assertThat(dto.username()).isEqualTo("admin");
        assertThat(dto.email()).isEqualTo("admin@pixelmeet.cl");
        assertThat(dto.nombre()).isEqualTo("Administrador");
        assertThat(dto.activo()).isFalse();
        assertThat(dto.roles()).containsExactly("ADMIN", "USER");
        assertThat(dto.toString()).doesNotContain("hash-secreto");
    }
}
