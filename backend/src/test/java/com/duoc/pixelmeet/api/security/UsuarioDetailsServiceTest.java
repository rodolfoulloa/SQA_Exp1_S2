package com.duoc.pixelmeet.api.security;

import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** Valida la carga de usuarios desde la BD (por usuario o correo) con sus roles y estado. */
@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    @InjectMocks
    private UsuarioDetailsService servicio;

    @Test
    void cargaElUsuarioConSusRolesRecortandoElLogin() {
        // Arrange
        Usuario admin = new Usuario("admin", "admin@pixelmeet.cl", "hash", "Administrador", "admin");
        admin.agregarRol(new Rol(Rol.ADMIN));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("admin@pixelmeet.cl", "admin@pixelmeet.cl"))
                .thenReturn(Optional.of(admin));

        // Act
        UserDetails user = servicio.loadUserByUsername("  admin@pixelmeet.cl ");

        // Assert
        assertThat(user.getUsername()).isEqualTo("admin");
        assertThat(user.getPassword()).isEqualTo("hash");
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
    }

    @Test
    void unaCuentaDesactivadaQuedaDeshabilitada() {
        // Arrange
        Usuario u = new Usuario("gamer2", "gamer2@pixelmeet.cl", "hash", "Diego", "diegomz");
        u.setActivo(false);
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("gamer2", "gamer2"))
                .thenReturn(Optional.of(u));

        // Act
        UserDetails user = servicio.loadUserByUsername("gamer2");

        // Assert
        assertThat(user.isEnabled()).isFalse();
    }

    @Test
    void usuarioInexistenteOLoginNuloLanzaExcepcion() {
        // Arrange
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("", "")).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.loadUserByUsername(null))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Usuario no encontrado");
    }
}
