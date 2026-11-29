package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas de usuarios: login sin distinguir mayusculas, alias unicos y conteo de administradores. */
class UsuarioRepositoryTest extends RepositorioTestBase {

    @Autowired
    private UsuarioRepository usuarios;

    private Usuario ana;
    private Usuario beto;

    @BeforeEach
    void datos() {
        Rol user = rol(Rol.USER);
        Rol admin = rol(Rol.ADMIN);
        ana = usuario("ana", "ana_gamer", user, admin);
        beto = usuario("beto", "beto_gamer", user, admin);
        Usuario inactivo = usuario("ciro", "ciro_gamer", user, admin);
        inactivo.setActivo(false);
        usuario("dani", "dani_gamer", user);
        em.flush();
    }

    @Test
    void findByUsernameIgnoreCaseNoDistingueMayusculas() {
        // Arrange
        String login = "ANA";

        // Act / Assert
        assertThat(usuarios.findByUsernameIgnoreCase(login)).containsSame(ana);
        assertThat(usuarios.findByUsernameIgnoreCase("nadie")).isEmpty();
    }

    @Test
    void sePuedeBuscarPorUsuarioOPorCorreo() {
        // Arrange
        String correo = "BETO@correo.cl";

        // Act / Assert
        assertThat(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(correo, correo)).containsSame(beto);
        assertThat(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("beto", "beto")).containsSame(beto);
        assertThat(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("ana@correo.cl", "ana@correo.cl")).isTrue();
        assertThat(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("x@correo.cl", "x@correo.cl")).isFalse();
    }

    @Test
    void elAliasSeComparaSinMayusculasYExcluyendoAlPropioUsuario() {
        // Arrange
        String alias = "ANA_GAMER";

        // Act / Assert
        assertThat(usuarios.existsByNombreUsuarioIgnoreCase(alias)).isTrue();
        assertThat(usuarios.existsByNombreUsuarioIgnoreCaseAndIdNot(alias, ana.getId())).isFalse();
        assertThat(usuarios.existsByNombreUsuarioIgnoreCaseAndIdNot(alias, beto.getId())).isTrue();
    }

    @Test
    void cuentaSoloLosAdministradoresActivos() {
        // Arrange (ana y beto activos, ciro inactivo)

        // Act
        long admins = usuarios.countByActivoTrueAndRoles_Nombre(Rol.ADMIN);
        long users = usuarios.countByActivoTrueAndRoles_Nombre(Rol.USER);

        // Assert
        assertThat(admins).isEqualTo(2);
        assertThat(users).isEqualTo(3);
    }
}
