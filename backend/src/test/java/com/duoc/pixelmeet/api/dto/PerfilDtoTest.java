package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la conversion de un Usuario a los datos de su perfil gamer. */
class PerfilDtoTest {

    @Test
    void desdeCopiaLosDatosDelPerfil() {
        // Arrange
        Usuario u = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas");
        u.setAvatar("avatar-2");
        u.setJuegos(List.of("Valorant"));
        u.setNotifPush(true);
        u.setNotifCorreo(false);

        // Act
        PerfilDto dto = PerfilDto.desde(u);

        // Assert
        assertThat(dto.cuenta()).isEqualTo("gamer1");
        assertThat(dto.nombre()).isEqualTo("Camila Rojas");
        assertThat(dto.nombreUsuario()).isEqualTo("camirojas");
        assertThat(dto.avatar()).isEqualTo("avatar-2");
        assertThat(dto.juegos()).containsExactly("Valorant");
        assertThat(dto.notifCorreo()).isFalse();
        assertThat(dto.notifPush()).isTrue();
        assertThat(dto.notifNuevosEventos()).isTrue();
    }
}
