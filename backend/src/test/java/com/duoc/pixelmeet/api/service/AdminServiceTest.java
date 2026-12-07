package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.UsuarioAdminRequest;
import com.duoc.pixelmeet.api.dto.UsuarioDto;
import com.duoc.pixelmeet.api.exception.ConflictoException;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.exception.ValidacionException;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.ComentarioRepository;
import com.duoc.pixelmeet.api.repository.CompartidoRepository;
import com.duoc.pixelmeet.api.repository.EventoRepository;
import com.duoc.pixelmeet.api.repository.MediaEventoRepository;
import com.duoc.pixelmeet.api.repository.ReporteComentarioRepository;
import com.duoc.pixelmeet.api.repository.RolRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import com.duoc.pixelmeet.api.repository.ValoracionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida las reglas de negocio de la administracion de usuarios usando repositorios simulados. */
@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private RolRepository roles;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AliasUsuarios alias;
    @Mock
    private EventoRepository eventos;
    @Mock
    private ComentarioRepository comentarios;
    @Mock
    private ValoracionRepository valoraciones;
    @Mock
    private CompartidoRepository compartidos;
    @Mock
    private MediaEventoRepository media;
    @Mock
    private ReporteComentarioRepository reportes;

    private AdminService servicio;

    private final Rol rolUser = new Rol(Rol.USER);
    private final Rol rolAdmin = new Rol(Rol.ADMIN);

    @BeforeEach
    void preparar() {
        servicio = new AdminService(usuarios, roles, passwordEncoder, alias, eventos, comentarios, valoraciones,
                compartidos, media, reportes);
        lenient().when(roles.findByNombre(Rol.USER)).thenReturn(Optional.of(rolUser));
        lenient().when(roles.findByNombre(Rol.ADMIN)).thenReturn(Optional.of(rolAdmin));
    }

    private Usuario usuario(long id, String username, String email, boolean admin) {
        Usuario u = new Usuario(username, email, "hash-actual", "Nombre " + id, "alias" + id);
        ReflectionTestUtils.setField(u, "id", id);
        u.agregarRol(rolUser);
        if (admin) {
            u.agregarRol(rolAdmin);
        }
        return u;
    }

    private static UsuarioAdminRequest req(String correo, String password, boolean admin, Boolean activo) {
        return new UsuarioAdminRequest("  Nombre Editado ", correo, password, admin, activo);
    }

    // ---------------- Consultas ----------------

    @Test
    void usuariosDevuelveTodosOrdenadosPorId() {
        // Arrange
        when(usuarios.findAll(Sort.by("id"))).thenReturn(List.of(usuario(1, "admin", "admin@pixelmeet.cl", true),
                usuario(2, "gamer1", "gamer1@pixelmeet.cl", false)));

        // Act
        List<UsuarioDto> lista = servicio.usuarios();

        // Assert
        assertThat(lista).extracting(UsuarioDto::username).containsExactly("admin", "gamer1");
    }

    @Test
    void usuarioInexistenteLanzaNoEncontrado() {
        // Arrange
        when(usuarios.findById(99L)).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.usuario(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Usuario no encontrado");
    }

    @Test
    void usuarioExistenteSeEntregaSinContrasena() {
        // Arrange
        when(usuarios.findById(2L)).thenReturn(Optional.of(usuario(2, "gamer1", "gamer1@pixelmeet.cl", false)));

        // Act
        UsuarioDto dto = servicio.usuario(2L);

        // Assert
        assertThat(dto.id()).isEqualTo(2L);
        assertThat(dto.roles()).containsExactly("USER");
    }

    // ---------------- Crear ----------------

    @Test
    void crearSinContrasenaLanzaValidacion() {
        // Arrange
        UsuarioAdminRequest sinClave = req("nuevo@correo.cl", "", false, true);

        // Act / Assert
        assertThatThrownBy(() -> servicio.crear(sinClave, "admin"))
                .isInstanceOfSatisfying(ValidacionException.class, ex -> assertThat(ex.getCampo()).isEqualTo("password"));
        verify(usuarios, never()).save(any());
    }

    @Test
    void crearConCorreoRegistradoLanzaConflicto() {
        // Arrange
        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("gamer1@pixelmeet.cl", "gamer1@pixelmeet.cl"))
                .thenReturn(true);

        // Act / Assert
        assertThatThrownBy(() -> servicio.crear(req(" GAMER1@pixelmeet.cl ", "Clave1234", false, true), "admin"))
                .isInstanceOfSatisfying(ConflictoException.class, ex -> assertThat(ex.getCampo()).isEqualTo("correo"));
    }

    @Test
    void crearAdministradorNormalizaElCorreoYGuardaElHash() {
        // Arrange
        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("ana@correo.cl", "ana@correo.cl")).thenReturn(false);
        when(passwordEncoder.encode("Clave1234")).thenReturn("hash-nuevo");
        when(alias.disponible("ana@correo.cl")).thenReturn("ana");
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        UsuarioDto dto = servicio.crear(req(" Ana@Correo.cl ", "Clave1234", true, null), "admin");

        // Assert
        assertThat(dto.username()).isEqualTo("ana@correo.cl");
        assertThat(dto.email()).isEqualTo("ana@correo.cl");
        assertThat(dto.nombre()).isEqualTo("Nombre Editado");
        assertThat(dto.activo()).isTrue();
        assertThat(dto.roles()).containsExactly("ADMIN", "USER");
    }

    @Test
    void crearUsuarioInactivoSinRolAdmin() {
        // Arrange
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(alias.disponible(any())).thenReturn("pedro");
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        UsuarioDto dto = servicio.crear(req("pedro@correo.cl", "Clave1234", false, false), "admin");

        // Assert
        assertThat(dto.activo()).isFalse();
        assertThat(dto.roles()).containsExactly("USER");
    }

    // ---------------- Actualizar ----------------

    @Test
    void actualizarConCorreoDeOtroUsuarioLanzaConflicto() {
        // Arrange
        Usuario editado = usuario(5, "ana@correo.cl", "ana@correo.cl", false);
        Usuario otro = usuario(6, "gamer1", "gamer1@pixelmeet.cl", false);
        when(usuarios.findById(5L)).thenReturn(Optional.of(editado));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("gamer1@pixelmeet.cl", "gamer1@pixelmeet.cl"))
                .thenReturn(Optional.of(otro));

        // Act / Assert
        assertThatThrownBy(() -> servicio.actualizar(5L, req("gamer1@pixelmeet.cl", "", false, true), "admin"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El correo ya está registrado");
    }

    @Test
    void elAdministradorNoPuedeQuitarseSuPropioRol() {
        // Arrange
        Usuario admin = usuario(1, "admin", "admin@pixelmeet.cl", true);
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.of(admin));

        // Act / Assert
        assertThatThrownBy(() -> servicio.actualizar(1L, req("admin@pixelmeet.cl", "", false, true), "ADMIN"))
                .isInstanceOfSatisfying(ValidacionException.class, ex -> assertThat(ex.getCampo()).isEqualTo("admin"));
    }

    @Test
    void elAdministradorNoPuedeDesactivarse() {
        // Arrange
        Usuario admin = usuario(1, "admin", "admin@pixelmeet.cl", true);
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.actualizar(1L, req("admin@pixelmeet.cl", "", true, false), "admin"))
                .isInstanceOfSatisfying(ValidacionException.class, ex -> assertThat(ex.getCampo()).isEqualTo("activo"));
    }

    @Test
    void quitarElRolAlUltimoAdministradorActivoLanzaConflicto() {
        // Arrange
        Usuario otroAdmin = usuario(7, "jefa@correo.cl", "jefa@correo.cl", true);
        when(usuarios.findById(7L)).thenReturn(Optional.of(otroAdmin));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.empty());
        when(usuarios.countByActivoTrueAndRoles_Nombre(Rol.ADMIN)).thenReturn(1L);

        // Act / Assert
        assertThatThrownBy(() -> servicio.actualizar(7L, req("jefa@correo.cl", "", false, true), "admin"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Debe quedar al menos un administrador activo");
        assertThat(otroAdmin.tieneRol(Rol.ADMIN)).isTrue();
    }

    @Test
    void desactivarAOtroAdministradorConOtrosActivosSincronizaElCorreoYCambiaLaClave() {
        // Arrange
        Usuario otroAdmin = usuario(7, "jefa@correo.cl", "jefa@correo.cl", true);
        when(usuarios.findById(7L)).thenReturn(Optional.of(otroAdmin));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.empty());
        when(usuarios.countByActivoTrueAndRoles_Nombre(Rol.ADMIN)).thenReturn(2L);
        when(passwordEncoder.encode("NuevaClave1")).thenReturn("hash-nuevo");

        // Act
        UsuarioDto dto = servicio.actualizar(7L, req("Jefa.Nueva@correo.cl", "NuevaClave1", true, false), "admin");

        // Assert
        assertThat(dto.activo()).isFalse();
        assertThat(dto.username()).isEqualTo("jefa.nueva@correo.cl");
        assertThat(dto.email()).isEqualTo("jefa.nueva@correo.cl");
        assertThat(dto.nombre()).isEqualTo("Nombre Editado");
        assertThat(otroAdmin.getPassword()).isEqualTo("hash-nuevo");
    }

    @Test
    void promoverAUnUsuarioConNombreDeUsuarioPropioNoCambiaSuLogin() {
        // Arrange
        Usuario gamer = usuario(2, "gamer1", "gamer1@pixelmeet.cl", false);
        when(usuarios.findById(2L)).thenReturn(Optional.of(gamer));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.of(gamer));

        // Act
        UsuarioDto dto = servicio.actualizar(2L, req("camila@correo.cl", null, true, true), "admin");

        // Assert
        assertThat(dto.username()).isEqualTo("gamer1");
        assertThat(dto.email()).isEqualTo("camila@correo.cl");
        assertThat(dto.roles()).containsExactly("ADMIN", "USER");
        assertThat(gamer.getPassword()).isEqualTo("hash-actual");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void elAdministradorPuedeEditarSusPropiosDatosSinPerderElRol() {
        // Arrange
        Usuario admin = usuario(1, "admin", "admin", true);
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.empty());

        // Act
        UsuarioDto dto = servicio.actualizar(1L, req("admin@pixelmeet.cl", "", true, true), "admin");

        // Assert
        assertThat(dto.username()).isEqualTo("admin");
        assertThat(dto.roles()).containsExactly("ADMIN", "USER");
        verify(usuarios, never()).countByActivoTrueAndRoles_Nombre(any());
    }

    @Test
    void editarAUnAdministradorInactivoNoExigeOtroYLeAsignaElRolUser() {
        // Arrange
        Usuario inactivo = usuario(8, "ex@correo.cl", "ex@correo.cl", true);
        inactivo.setActivo(false);
        inactivo.quitarRol(Rol.USER);
        when(usuarios.findById(8L)).thenReturn(Optional.of(inactivo));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(any(), any())).thenReturn(Optional.empty());

        // Act
        UsuarioDto dto = servicio.actualizar(8L, req("ex@correo.cl", "", false, false), "admin");

        // Assert
        assertThat(dto.roles()).containsExactly("USER");
        verify(usuarios, never()).countByActivoTrueAndRoles_Nombre(any());
    }

    // ---------------- Eliminar ----------------

    @Test
    void nadiePuedeEliminarSuPropiaCuenta() {
        // Arrange
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario(1, "admin", "admin@pixelmeet.cl", true)));

        // Act / Assert
        assertThatThrownBy(() -> servicio.eliminar(1L, "Admin"))
                .isInstanceOfSatisfying(ValidacionException.class, ex -> assertThat(ex.getCampo()).isEqualTo("usuario"));
    }

    @Test
    void eliminarAlUltimoAdministradorActivoLanzaConflicto() {
        // Arrange
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario(7, "jefa@correo.cl", "jefa@correo.cl", true)));
        when(usuarios.countByActivoTrueAndRoles_Nombre(Rol.ADMIN)).thenReturn(1L);

        // Act / Assert
        assertThatThrownBy(() -> servicio.eliminar(7L, "admin"))
                .isInstanceOfSatisfying(ConflictoException.class, ex -> assertThat(ex.getCampo()).isEqualTo("admin"));
        verify(usuarios, never()).delete(any());
    }

    @Test
    void eliminarAOtroAdministradorSinActividadLoBorra() {
        // Arrange
        Usuario otroAdmin = usuario(7, "jefa@correo.cl", "jefa@correo.cl", true);
        when(usuarios.findById(7L)).thenReturn(Optional.of(otroAdmin));
        when(usuarios.countByActivoTrueAndRoles_Nombre(Rol.ADMIN)).thenReturn(2L);

        // Act
        servicio.eliminar(7L, "admin");

        // Assert
        verify(usuarios).delete(otroAdmin);
    }

    @Test
    void eliminarUnUsuarioSinActividadLoBorra() {
        // Arrange
        Usuario gamer = usuario(4, "nuevo@correo.cl", "nuevo@correo.cl", false);
        when(usuarios.findById(4L)).thenReturn(Optional.of(gamer));

        // Act
        servicio.eliminar(4L, "admin");

        // Assert
        verify(usuarios).delete(gamer);
        verify(compartidos).existsByUsuarioId(4L);
        verify(reportes).existsByUsuarioId(4L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"eventos", "media", "comentarios", "valoraciones", "compartidos", "reportes"})
    void unUsuarioConActividadNoSeElimina(String actividad) {
        // Arrange
        Usuario gamer = usuario(4, "gamer@correo.cl", "gamer@correo.cl", false);
        when(usuarios.findById(4L)).thenReturn(Optional.of(gamer));
        switch (actividad) {
            case "eventos" -> when(eventos.existsByPublicadoPorId(4L)).thenReturn(true);
            case "media" -> when(media.existsBySubidoPorId(4L)).thenReturn(true);
            case "comentarios" -> when(comentarios.existsByAutorId(4L)).thenReturn(true);
            case "valoraciones" -> when(valoraciones.existsByUsuarioId(4L)).thenReturn(true);
            case "compartidos" -> when(compartidos.existsByUsuarioId(4L)).thenReturn(true);
            default -> when(reportes.existsByUsuarioId(4L)).thenReturn(true);
        }

        // Act / Assert
        assertThatThrownBy(() -> servicio.eliminar(4L, "admin"))
                .isInstanceOfSatisfying(ConflictoException.class, ex -> assertThat(ex.getCampo()).isEqualTo("usuario"));
        verify(usuarios, never()).delete(any());
    }
}
