package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.PerfilDto;
import com.duoc.pixelmeet.api.dto.PerfilRequest;
import com.duoc.pixelmeet.api.exception.ConflictoException;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** Valida la lectura y actualizacion del perfil con listas blancas de avatar y juegos. */
@ExtendWith(MockitoExtension.class)
class PerfilServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    @InjectMocks
    private PerfilService servicio;

    private static Usuario gamer1() {
        Usuario u = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas");
        ReflectionTestUtils.setField(u, "id", 2L);
        return u;
    }

    @Test
    void obtenerDevuelveElPerfilOFallaSiNoExiste() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1()));
        when(usuarios.findByUsernameIgnoreCase("nadie")).thenReturn(Optional.empty());

        // Act
        PerfilDto perfil = servicio.obtener("gamer1");

        // Assert
        assertThat(perfil.nombreUsuario()).isEqualTo("camirojas");
        assertThatThrownBy(() -> servicio.obtener("nadie")).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void actualizarConAliasEnUsoLanzaConflicto() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1()));
        when(usuarios.existsByNombreUsuarioIgnoreCaseAndIdNot("diegomz", 2L)).thenReturn(true);
        PerfilRequest req = new PerfilRequest(" diegomz ", "avatar-2", null, true, true, true);

        // Act / Assert
        assertThatThrownBy(() -> servicio.actualizar("gamer1", req))
                .isInstanceOfSatisfying(ConflictoException.class,
                        ex -> assertThat(ex.getCampo()).isEqualTo("nombreUsuario"));
    }

    @Test
    void actualizarFiltraJuegosYAvataresFueraDeLaListaBlanca() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1()));
        PerfilRequest req = new PerfilRequest("cami_nueva", "avatar-99",
                List.of("Valorant", "Juego Falso", "Valorant", "Tekken 8"), null, true, false);

        // Act
        PerfilDto perfil = servicio.actualizar("gamer1", req);

        // Assert
        assertThat(perfil.nombreUsuario()).isEqualTo("cami_nueva");
        assertThat(perfil.avatar()).isEqualTo("avatar-1");
        assertThat(perfil.juegos()).containsExactly("Valorant", "Tekken 8");
        assertThat(perfil.notifCorreo()).isFalse();
        assertThat(perfil.notifPush()).isTrue();
        assertThat(perfil.notifNuevosEventos()).isFalse();
    }

    @Test
    void actualizarSinJuegosDejaLaListaVaciaYConservaUnAvatarValido() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1()));
        PerfilRequest req = new PerfilRequest("camirojas", "avatar-3", null, true, null, true);

        // Act
        PerfilDto perfil = servicio.actualizar("gamer1", req);

        // Assert
        assertThat(perfil.avatar()).isEqualTo("avatar-3");
        assertThat(perfil.juegos()).isEmpty();
        assertThat(perfil.notifCorreo()).isTrue();
        assertThat(perfil.notifPush()).isFalse();
    }
}
