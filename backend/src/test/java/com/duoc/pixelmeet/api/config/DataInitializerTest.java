package com.duoc.pixelmeet.api.config;

import com.duoc.pixelmeet.api.model.Banner;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.BannerRepository;
import com.duoc.pixelmeet.api.repository.EventoRepository;
import com.duoc.pixelmeet.api.repository.RolRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida la carga de datos iniciales: solo se crean si las tablas estan vacias. */
@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private RolRepository roles;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private EventoRepository eventos;
    @Mock
    private BannerRepository banners;
    @Mock
    private PasswordEncoder encoder;

    private DataInitializer inicializador;

    @BeforeEach
    void preparar() {
        inicializador = new DataInitializer(roles, usuarios, eventos, banners, encoder, "Admin123!", "Gamer123!");
    }

    @Test
    @SuppressWarnings("unchecked")
    void conLaBaseVaciaCreaRolesUsuariosEventosYBanners() {
        // Arrange
        Usuario admin = new Usuario("admin", "admin@pixelmeet.cl", "hash", "Administrador", "admin");
        when(roles.findByNombre(any())).thenReturn(Optional.empty());
        when(roles.save(any(Rol.class))).thenAnswer(inv -> inv.getArgument(0));
        when(encoder.encode(any())).thenReturn("hash");
        when(usuarios.count()).thenReturn(0L);
        when(eventos.count()).thenReturn(0L, 12L);
        when(usuarios.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));
        when(eventos.findByPublicadoPorIsNull()).thenReturn(List.of());
        when(banners.count()).thenReturn(0L);

        // Act
        inicializador.run(new DefaultApplicationArguments());

        // Assert
        ArgumentCaptor<List<Usuario>> usuariosGuardados = ArgumentCaptor.forClass(List.class);
        verify(usuarios).saveAll(usuariosGuardados.capture());
        assertThat(usuariosGuardados.getValue()).extracting(Usuario::getUsername)
                .containsExactly("admin", "gamer1", "gamer2");
        assertThat(usuariosGuardados.getValue().getFirst().tieneRol(Rol.ADMIN)).isTrue();

        ArgumentCaptor<List<Evento>> eventosGuardados = ArgumentCaptor.forClass(List.class);
        verify(eventos).saveAll(eventosGuardados.capture());
        assertThat(eventosGuardados.getValue()).isNotEmpty()
                .allSatisfy(e -> assertThat(e.getPublicadoPor()).isSameAs(admin));

        ArgumentCaptor<List<Banner>> bannersGuardados = ArgumentCaptor.forClass(List.class);
        verify(banners).saveAll(bannersGuardados.capture());
        assertThat(bannersGuardados.getValue()).hasSize(3);
    }

    @Test
    void conDatosExistentesNoCreaNadaYAsignaEventosSinDueno() {
        // Arrange
        Usuario admin = new Usuario("admin", "admin@pixelmeet.cl", "hash", "Administrador", "admin");
        Evento sinDueno = new Evento("Antiguo", "Tekken 8", "Meetup", Modalidad.PRESENCIAL, "Chile", "Santiago",
                LocalDateTime.of(2026, 12, 1, 18, 0), "Resumen", "Descripcion", "Club", "Ninguno", "Lugar",
                "Gratis");
        when(roles.findByNombre(Rol.USER)).thenReturn(Optional.of(new Rol(Rol.USER)));
        when(roles.findByNombre(Rol.ADMIN)).thenReturn(Optional.of(new Rol(Rol.ADMIN)));
        when(usuarios.count()).thenReturn(3L);
        when(eventos.count()).thenReturn(12L);
        when(usuarios.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));
        when(eventos.findByPublicadoPorIsNull()).thenReturn(List.of(sinDueno));
        when(banners.count()).thenReturn(3L);

        // Act
        inicializador.run(new DefaultApplicationArguments());

        // Assert
        assertThat(sinDueno.getPublicadoPor()).isSameAs(admin);
        verify(roles, never()).save(any());
        verify(usuarios, never()).saveAll(anyList());
        verify(eventos, never()).saveAll(anyList());
        verify(banners, never()).saveAll(anyList());
    }

    @Test
    void sinAdministradorNoBuscaEventosSinDueno() {
        // Arrange
        when(roles.findByNombre(Rol.USER)).thenReturn(Optional.of(new Rol(Rol.USER)));
        when(roles.findByNombre(Rol.ADMIN)).thenReturn(Optional.of(new Rol(Rol.ADMIN)));
        when(usuarios.count()).thenReturn(1L);
        when(eventos.count()).thenReturn(1L);
        when(usuarios.findByUsernameIgnoreCase("admin")).thenReturn(Optional.empty());
        when(banners.count()).thenReturn(1L);

        // Act
        inicializador.run(new DefaultApplicationArguments());

        // Assert
        verify(eventos, never()).findByPublicadoPorIsNull();
    }
}
