package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la creacion de roles y sus nombres predefinidos. */
class RolTest {

    @Test
    void conservaElNombreDelRol() {
        // Arrange
        String nombre = Rol.ADMIN;

        // Act
        Rol rol = new Rol(nombre);

        // Assert
        assertThat(rol.getNombre()).isEqualTo("ADMIN");
        assertThat(rol.getId()).isNull();
        assertThat(Rol.USER).isEqualTo("USER");
        assertThat(new Rol().getNombre()).isNull();
    }
}
