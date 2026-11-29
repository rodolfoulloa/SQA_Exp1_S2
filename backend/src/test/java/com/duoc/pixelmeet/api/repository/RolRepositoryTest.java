package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la busqueda de roles por nombre. */
class RolRepositoryTest extends RepositorioTestBase {

    @Autowired
    private RolRepository roles;

    @Test
    void findByNombreEncuentraSoloRolesExistentes() {
        // Arrange
        rol(Rol.ADMIN);

        // Act
        Optional<Rol> admin = roles.findByNombre(Rol.ADMIN);
        Optional<Rol> otro = roles.findByNombre("SUPERUSUARIO");

        // Assert
        assertThat(admin).hasValueSatisfying(r -> assertThat(r.getId()).isNotNull());
        assertThat(otro).isEmpty();
    }
}
