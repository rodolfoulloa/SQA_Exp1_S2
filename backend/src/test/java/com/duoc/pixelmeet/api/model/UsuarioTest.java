package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los valores por defecto de una cuenta, la gestion de roles y los datos del perfil. */
class UsuarioTest {

    private static Usuario usuario() {
        return new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas");
    }

    @Test
    void unaCuentaNuevaTieneValoresPorDefecto() {
        // Arrange / Act
        Usuario u = usuario();

        // Assert
        assertThat(u.getId()).isNull();
        assertThat(u.getUsername()).isEqualTo("gamer1");
        assertThat(u.getEmail()).isEqualTo("gamer1@pixelmeet.cl");
        assertThat(u.getPassword()).isEqualTo("hash");
        assertThat(u.getNombre()).isEqualTo("Camila Rojas");
        assertThat(u.getNombreUsuario()).isEqualTo("camirojas");
        assertThat(u.getAvatar()).isEqualTo("avatar-1");
        assertThat(u.isActivo()).isTrue();
        assertThat(u.isNotifCorreo()).isTrue();
        assertThat(u.isNotifPush()).isFalse();
        assertThat(u.isNotifNuevosEventos()).isTrue();
        assertThat(u.getCreadoEn()).isNotNull();
        assertThat(u.getRoles()).isEmpty();
        assertThat(u.getJuegos()).isEmpty();
    }

    @Test
    void agregarYQuitarRolesActualizaTieneRol() {
        // Arrange
        Usuario u = usuario();
        u.agregarRol(new Rol(Rol.USER));
        u.agregarRol(new Rol(Rol.ADMIN));

        // Act
        u.quitarRol(Rol.ADMIN);

        // Assert
        assertThat(u.tieneRol(Rol.USER)).isTrue();
        assertThat(u.tieneRol(Rol.ADMIN)).isFalse();
        assertThat(u.getRoles()).hasSize(1);
    }

    @Test
    void losSettersActualizanElPerfilYLaCuenta() {
        // Arrange
        Usuario u = usuario();

        // Act
        u.setUsername("camila@correo.cl");
        u.setEmail("camila@correo.cl");
        u.setPassword("otro-hash");
        u.setNombre("Camila R.");
        u.setNombreUsuario("cami");
        u.setAvatar("avatar-3");
        u.setNotifCorreo(false);
        u.setNotifPush(true);
        u.setNotifNuevosEventos(false);
        u.setActivo(false);
        u.setJuegos(List.of("Valorant", "Tekken 8"));
        u.setJuegos(List.of("Minecraft"));

        // Assert
        assertThat(u.getUsername()).isEqualTo("camila@correo.cl");
        assertThat(u.getEmail()).isEqualTo("camila@correo.cl");
        assertThat(u.getPassword()).isEqualTo("otro-hash");
        assertThat(u.getNombre()).isEqualTo("Camila R.");
        assertThat(u.getNombreUsuario()).isEqualTo("cami");
        assertThat(u.getAvatar()).isEqualTo("avatar-3");
        assertThat(u.isNotifCorreo()).isFalse();
        assertThat(u.isNotifPush()).isTrue();
        assertThat(u.isNotifNuevosEventos()).isFalse();
        assertThat(u.isActivo()).isFalse();
        assertThat(u.getJuegos()).containsExactly("Minecraft");
    }
}
