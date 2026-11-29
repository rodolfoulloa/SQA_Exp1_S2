package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.ComunidadDtos.ComentarioDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartidoDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartirRequest;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartirResultadoDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.EventoComunidadDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.MediaDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ValoracionDto;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.exception.ValidacionException;
import com.duoc.pixelmeet.api.model.CanalCompartir;
import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.Compartido;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.MediaEvento;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.TipoMedia;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.model.Valoracion;
import com.duoc.pixelmeet.api.repository.ComentarioRepository;
import com.duoc.pixelmeet.api.repository.CompartidoRepository;
import com.duoc.pixelmeet.api.repository.EventoRepository;
import com.duoc.pixelmeet.api.repository.MediaEventoRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import com.duoc.pixelmeet.api.repository.ValoracionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Valida comentarios, valoraciones, fotos, videos y compartir, incluidos los permisos por recurso (IDOR). */
@ExtendWith(MockitoExtension.class)
class ComunidadServiceTest {

    @Mock
    private EventoRepository eventos;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private MediaEventoRepository media;
    @Mock
    private ComentarioRepository comentarios;
    @Mock
    private ValoracionRepository valoraciones;
    @Mock
    private CompartidoRepository compartidos;
    @Mock
    private AlmacenFotos almacen;

    private ComunidadService servicio;

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 1, 9, 0);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-01T12:00:00Z"), ZoneId.of("America/Santiago"));

    private Usuario admin;
    private Usuario gamer1;
    private Usuario gamer2;
    private Evento evento;

    @BeforeEach
    void preparar() {
        servicio = new ComunidadService(eventos, usuarios, media, comentarios, valoraciones, compartidos, almacen,
                clock);
        admin = usuario(1L, "admin", true);
        gamer1 = usuario(2L, "gamer1", false);
        gamer2 = usuario(3L, "gamer2", false);
        evento = new Evento("Copa", "Valorant", "Torneo", Modalidad.ONLINE, "Chile", "Santiago",
                AHORA.plusDays(10), "Resumen", "Descripcion", "Liga", "Ninguno", "Formulario", "Gratis")
                .publicadoPor(gamer1);
        ReflectionTestUtils.setField(evento, "id", 10L);
        lenient().when(eventos.findById(10L)).thenReturn(Optional.of(evento));
        lenient().when(usuarios.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));
        lenient().when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1));
        lenient().when(usuarios.findByUsernameIgnoreCase("gamer2")).thenReturn(Optional.of(gamer2));
    }

    @AfterEach
    void limpiar() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static Usuario usuario(Long id, String username, boolean esAdmin) {
        Usuario u = new Usuario(username, username + "@pixelmeet.cl", "hash", "Nombre " + username, "alias_" + username);
        ReflectionTestUtils.setField(u, "id", id);
        u.agregarRol(new Rol(Rol.USER));
        if (esAdmin) {
            u.agregarRol(new Rol(Rol.ADMIN));
        }
        return u;
    }

    private MediaEvento foto(Long id) {
        MediaEvento m = MediaEvento.foto(evento, gamer1, "0f8fad5b-d9cb-469f-a165-70867728950e.png", "image/png", AHORA);
        ReflectionTestUtils.setField(m, "id", id);
        return m;
    }

    private MediaEvento video(Long id) {
        MediaEvento m = MediaEvento.video(evento, gamer1, "YOUTUBE", "dQw4w9WgXcQ", AHORA);
        ReflectionTestUtils.setField(m, "id", id);
        return m;
    }

    private Comentario comentario(Long id, Usuario autor) {
        Comentario c = new Comentario(evento, autor, "Hola", AHORA);
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    private static List<TransactionSynchronization> sincronizaciones() {
        return TransactionSynchronizationManager.getSynchronizations();
    }

    // ---------------- Lectura ----------------

    @Test
    void comunidadSeparaFotosYVideosYMarcaLosComentariosPropios() {
        // Arrange
        when(media.findByEventoIdOrderByCreadoEnAsc(10L)).thenReturn(List.of(foto(1L), video(2L)));
        when(comentarios.findTop50ByEventoIdOrderByCreadoEnDesc(10L))
                .thenReturn(List.of(comentario(5L, gamer1), comentario(6L, gamer2)));
        when(valoraciones.countByEventoId(10L)).thenReturn(3L);
        when(valoraciones.promedio(10L)).thenReturn(4.3333);
        when(valoraciones.findByEventoIdAndUsuarioId(10L, 2L))
                .thenReturn(Optional.of(new Valoracion(evento, gamer1, 5, AHORA)));
        when(compartidos.countByEventoId(10L)).thenReturn(4L);

        // Act
        EventoComunidadDto dto = servicio.comunidad(10L, "gamer1");

        // Assert
        assertThat(dto.eventoId()).isEqualTo(10L);
        assertThat(dto.puedeEditar()).isTrue();
        assertThat(dto.fotos()).extracting(MediaDto::tipo).containsExactly("FOTO");
        assertThat(dto.videos()).extracting(MediaDto::videoId).containsExactly("dQw4w9WgXcQ");
        assertThat(dto.comentarios()).extracting(ComentarioDto::puedeEliminar).containsExactly(true, false);
        assertThat(dto.valoracion()).isEqualTo(new ValoracionDto(4.3, 3, 5));
        assertThat(dto.vecesCompartido()).isEqualTo(4);
    }

    @Test
    void comunidadSinValoracionesDevuelvePromedioCeroYUnAdminPuedeEliminarTodo() {
        // Arrange
        when(media.findByEventoIdOrderByCreadoEnAsc(10L)).thenReturn(List.of());
        when(comentarios.findTop50ByEventoIdOrderByCreadoEnDesc(10L)).thenReturn(List.of(comentario(5L, gamer1)));
        when(valoraciones.countByEventoId(10L)).thenReturn(0L);
        when(valoraciones.findByEventoIdAndUsuarioId(10L, 1L)).thenReturn(Optional.empty());

        // Act
        EventoComunidadDto dto = servicio.comunidad(10L, "admin");

        // Assert
        assertThat(dto.valoracion()).isEqualTo(new ValoracionDto(0, 0, null));
        assertThat(dto.puedeEditar()).isTrue();
        assertThat(dto.comentarios().getFirst().puedeEliminar()).isTrue();
        verify(valoraciones, never()).promedio(any());
    }

    @Test
    void eventoOUsuarioInexistenteLanzaNoEncontrado() {
        // Arrange
        when(eventos.findById(99L)).thenReturn(Optional.empty());
        when(usuarios.findByUsernameIgnoreCase("fantasma")).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.comunidad(99L, "gamer1"))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Evento no encontrado");
        assertThatThrownBy(() -> servicio.comunidad(10L, "fantasma"))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Usuario no encontrado");
    }

    @Test
    void puedeEditarSoloQuienPublicoOUnAdministrador() {
        // Arrange
        Evento sinDueno = new Evento("Sin dueno", "Tekken 8", "Meetup", Modalidad.PRESENCIAL, "Chile", "Santiago",
                AHORA.plusDays(1), "Resumen", "Descripcion", "Club", "Ninguno", "Lugar", "Gratis");

        // Act / Assert
        assertThat(ComunidadService.puedeEditar(evento, gamer1)).isTrue();
        assertThat(ComunidadService.puedeEditar(evento, gamer2)).isFalse();
        assertThat(ComunidadService.puedeEditar(evento, admin)).isTrue();
        assertThat(ComunidadService.puedeEditar(sinDueno, gamer1)).isFalse();
    }

    @Test
    void fotoDevuelveLosBytesYElTipoDeContenido() {
        // Arrange
        MediaEvento m = foto(1L);
        when(media.findByIdAndEventoId(1L, 10L)).thenReturn(Optional.of(m));
        when(almacen.leer(m.getArchivo())).thenReturn(new byte[]{1, 2});

        // Act
        ComunidadService.ContenidoFoto contenido = servicio.foto(10L, 1L);

        // Assert
        assertThat(contenido).isEqualTo(new ComunidadService.ContenidoFoto(new byte[]{1, 2}, "image/png"));
    }

    @Test
    void fotoDeUnVideoODeOtroEventoNoSeEncuentra() {
        // Arrange
        when(media.findByIdAndEventoId(2L, 10L)).thenReturn(Optional.of(video(2L)));
        when(media.findByIdAndEventoId(3L, 10L)).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.foto(10L, 2L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.foto(10L, 3L)).isInstanceOf(RecursoNoEncontradoException.class);
        verifyNoInteractions(almacen);
    }

    @Test
    void compartidosRecientesMuestraAliasYAvatarDelUsuario() {
        // Arrange
        when(compartidos.findTop6ByCanalOrderByCreadoEnDesc(CanalCompartir.SITIO))
                .thenReturn(List.of(new Compartido(evento, gamer2, CanalCompartir.SITIO, "Vamos", AHORA)));

        // Act
        List<CompartidoDto> lista = servicio.compartidosRecientes();

        // Assert
        assertThat(lista).containsExactly(new CompartidoDto(10L, "Copa", "alias_gamer2", "avatar-1", "Vamos", AHORA));
    }

    // ---------------- Fotos y videos ----------------

    @Test
    void quienNoPublicoElEventoNoPuedeAgregarFotos() {
        // Arrange
        MockMultipartFile archivo = new MockMultipartFile("archivo", new byte[]{1});

        // Act / Assert
        assertThatThrownBy(() -> servicio.agregarFoto(10L, "gamer2", archivo))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(almacen);
    }

    @Test
    void noSeAceptanMasDe10Fotos() {
        // Arrange
        when(media.countByEventoIdAndTipo(10L, TipoMedia.FOTO)).thenReturn(10L);

        // Act / Assert
        assertThatThrownBy(() -> servicio.agregarFoto(10L, "gamer1", new MockMultipartFile("archivo", new byte[]{1})))
                .isInstanceOf(ValidacionException.class)
                .hasMessage("El evento ya tiene el máximo de 10 fotos");
    }

    @Test
    void agregarFotoGuardaElArchivoYLaMedia() {
        // Arrange
        MockMultipartFile archivo = new MockMultipartFile("archivo", new byte[]{1});
        when(media.countByEventoIdAndTipo(10L, TipoMedia.FOTO)).thenReturn(0L);
        when(almacen.guardar(archivo)).thenReturn(new AlmacenFotos.FotoGuardada("a.png", "image/png"));
        when(media.save(any(MediaEvento.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        MediaDto dto = servicio.agregarFoto(10L, "gamer1", archivo);

        // Assert
        ArgumentCaptor<MediaEvento> guardada = ArgumentCaptor.forClass(MediaEvento.class);
        verify(media).save(guardada.capture());
        assertThat(guardada.getValue().getArchivo()).isEqualTo("a.png");
        assertThat(guardada.getValue().getCreadoEn()).isEqualTo(AHORA);
        assertThat(dto.tipo()).isEqualTo("FOTO");
        assertThat(dto.subidoPor()).isEqualTo("alias_gamer1");
    }

    @Test
    void siLaTransaccionSeRevierteSeBorraLaFotoGuardada() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();
        MockMultipartFile archivo = new MockMultipartFile("archivo", new byte[]{1});
        when(almacen.guardar(archivo)).thenReturn(new AlmacenFotos.FotoGuardada("b.png", "image/png"));
        when(media.save(any(MediaEvento.class))).thenAnswer(inv -> inv.getArgument(0));
        servicio.agregarFoto(10L, "admin", archivo);
        TransactionSynchronization sync = sincronizaciones().getFirst();

        // Act
        sync.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        verify(almacen, never()).eliminar(any());
        sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        // Assert
        verify(almacen).eliminar("b.png");
    }

    @Test
    void videoConEnlaceNoPermitidoLanzaValidacion() {
        // Arrange
        String enlace = "https://evil.com/video";

        // Act / Assert
        assertThatThrownBy(() -> servicio.agregarVideo(10L, "gamer1", enlace))
                .isInstanceOfSatisfying(ValidacionException.class, ex -> assertThat(ex.getCampo()).isEqualTo("url"));
    }

    @Test
    void noSeAceptanMasDe5Videos() {
        // Arrange
        when(media.countByEventoIdAndTipo(10L, TipoMedia.VIDEO)).thenReturn(5L);

        // Act / Assert
        assertThatThrownBy(() -> servicio.agregarVideo(10L, "gamer1", "https://vimeo.com/76979871"))
                .isInstanceOf(ValidacionException.class)
                .hasMessage("El evento ya tiene el máximo de 5 videos");
    }

    @Test
    void agregarVideoGuardaSoloPlataformaEId() {
        // Arrange
        when(media.countByEventoIdAndTipo(10L, TipoMedia.VIDEO)).thenReturn(0L);
        when(media.save(any(MediaEvento.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        MediaDto dto = servicio.agregarVideo(10L, "gamer1", "https://vimeo.com/76979871");

        // Assert
        assertThat(dto.tipo()).isEqualTo("VIDEO");
        assertThat(dto.plataforma()).isEqualTo("VIMEO");
        assertThat(dto.videoId()).isEqualTo("76979871");
    }

    @Test
    void eliminarMediaInexistenteLanzaNoEncontrado() {
        // Arrange
        when(media.findByIdAndEventoId(9L, 10L)).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.eliminarMedia(10L, 9L, "gamer1"))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Contenido no encontrado");
    }

    @Test
    void eliminarUnVideoNoTocaElAlmacen() {
        // Arrange
        MediaEvento v = video(2L);
        when(media.findByIdAndEventoId(2L, 10L)).thenReturn(Optional.of(v));

        // Act
        servicio.eliminarMedia(10L, 2L, "gamer1");

        // Assert
        verify(media).delete(v);
        verifyNoInteractions(almacen);
    }

    @Test
    void eliminarUnaFotoSinTransaccionBorraElArchivoDeInmediato() {
        // Arrange
        MediaEvento f = foto(1L);
        when(media.findByIdAndEventoId(1L, 10L)).thenReturn(Optional.of(f));

        // Act
        servicio.eliminarMedia(10L, 1L, "admin");

        // Assert
        verify(media).delete(f);
        verify(almacen).eliminar(f.getArchivo());
    }

    @Test
    void eliminarUnaFotoEnTransaccionBorraElArchivoAlConfirmar() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();
        MediaEvento f = foto(1L);
        when(media.findByIdAndEventoId(1L, 10L)).thenReturn(Optional.of(f));
        servicio.eliminarMedia(10L, 1L, "gamer1");
        verify(almacen, never()).eliminar(any());

        // Act
        sincronizaciones().getFirst().afterCommit();

        // Assert
        verify(almacen).eliminar(f.getArchivo());
    }

    // ---------------- Comentarios y valoraciones ----------------

    @Test
    void comentarioEnBlancoLanzaValidacion() {
        // Arrange
        String texto = "   ";

        // Act / Assert
        assertThatThrownBy(() -> servicio.comentar(10L, "gamer2", texto))
                .isInstanceOfSatisfying(ValidacionException.class, ex -> assertThat(ex.getCampo()).isEqualTo("texto"));
        verify(comentarios, never()).save(any());
    }

    @Test
    void comentarGuardaElTextoRecortado() {
        // Arrange
        when(comentarios.save(any(Comentario.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        ComentarioDto dto = servicio.comentar(10L, "gamer2", "  Nos vemos ahí  ");

        // Assert
        assertThat(dto.texto()).isEqualTo("Nos vemos ahí");
        assertThat(dto.autor()).isEqualTo("alias_gamer2");
        assertThat(dto.puedeEliminar()).isTrue();
        assertThat(dto.creadoEn()).isEqualTo(AHORA);
    }

    @Test
    void eliminarComentarioInexistenteLanzaNoEncontrado() {
        // Arrange
        when(comentarios.findByIdAndEventoId(5L, 10L)).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.eliminarComentario(10L, 5L, "gamer1"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void soloElAutorOUnAdminEliminanUnComentario() {
        // Arrange
        Comentario deGamer1 = comentario(5L, gamer1);
        when(comentarios.findByIdAndEventoId(5L, 10L)).thenReturn(Optional.of(deGamer1));

        // Act
        assertThatThrownBy(() -> servicio.eliminarComentario(10L, 5L, "gamer2"))
                .isInstanceOf(AccessDeniedException.class);
        servicio.eliminarComentario(10L, 5L, "gamer1");
        servicio.eliminarComentario(10L, 5L, "admin");

        // Assert
        verify(comentarios, org.mockito.Mockito.times(2)).delete(deGamer1);
    }

    @Test
    void valorarPorPrimeraVezCreaLaValoracion() {
        // Arrange
        when(valoraciones.findByEventoIdAndUsuarioId(10L, 3L)).thenReturn(Optional.empty());
        when(valoraciones.countByEventoId(10L)).thenReturn(1L);
        when(valoraciones.promedio(10L)).thenReturn(4.0);

        // Act
        ValoracionDto dto = servicio.valorar(10L, "gamer2", 4);

        // Assert
        ArgumentCaptor<Valoracion> nueva = ArgumentCaptor.forClass(Valoracion.class);
        verify(valoraciones).save(nueva.capture());
        verify(valoraciones).flush();
        assertThat(nueva.getValue().getEstrellas()).isEqualTo(4);
        assertThat(dto.total()).isEqualTo(1);
        assertThat(dto.promedio()).isEqualTo(4.0);
    }

    @Test
    void valorarDeNuevoActualizaLaValoracionExistente() {
        // Arrange
        Valoracion existente = new Valoracion(evento, gamer2, 2, AHORA.minusDays(1));
        when(valoraciones.findByEventoIdAndUsuarioId(10L, 3L)).thenReturn(Optional.of(existente));
        when(valoraciones.countByEventoId(10L)).thenReturn(1L);
        when(valoraciones.promedio(10L)).thenReturn(5.0);

        // Act
        ValoracionDto dto = servicio.valorar(10L, "gamer2", 5);

        // Assert
        assertThat(existente.getEstrellas()).isEqualTo(5);
        assertThat(dto.miValoracion()).isEqualTo(5);
        verify(valoraciones, never()).save(any());
    }

    // ---------------- Compartir ----------------

    private Compartido compartirYCapturar(CanalCompartir canal, String mensaje) {
        when(compartidos.countByEventoId(10L)).thenReturn(1L);
        CompartirResultadoDto res = servicio.compartir(10L, "gamer2", new CompartirRequest(canal, mensaje));
        assertThat(res.vecesCompartido()).isEqualTo(1);
        ArgumentCaptor<Compartido> captor = ArgumentCaptor.forClass(Compartido.class);
        verify(compartidos, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void compartirEnElSitioGuardaElMensajeRecortado() {
        // Arrange
        String mensaje = "  ¡Vamos todos!  ";

        // Act
        Compartido c = compartirYCapturar(CanalCompartir.SITIO, mensaje);

        // Assert
        assertThat(c.getMensaje()).isEqualTo("¡Vamos todos!");
        assertThat(c.getCanal()).isEqualTo(CanalCompartir.SITIO);
        assertThat(c.getCreadoEn()).isEqualTo(AHORA);
    }

    @Test
    void compartirEnElSitioSinMensajeOConMensajeEnBlancoNoGuardaMensaje() {
        // Arrange / Act
        Compartido sinMensaje = compartirYCapturar(CanalCompartir.SITIO, null);
        Compartido enBlanco = compartirYCapturar(CanalCompartir.SITIO, "   ");

        // Assert
        assertThat(sinMensaje.getMensaje()).isNull();
        assertThat(enBlanco.getMensaje()).isNull();
    }

    @Test
    void compartirEnRedesSocialesIgnoraElMensaje() {
        // Arrange
        String mensaje = "Mensaje que no se publica";

        // Act
        Compartido c = compartirYCapturar(CanalCompartir.X, mensaje);

        // Assert
        assertThat(c.getMensaje()).isNull();
        assertThat(c.getCanal()).isEqualTo(CanalCompartir.X);
    }

    // ---------------- ContenidoFoto ----------------

    @Test
    void contenidoFotoComparaPorElContenidoDelArreglo() {
        // Arrange
        ComunidadService.ContenidoFoto a = new ComunidadService.ContenidoFoto(new byte[]{1, 2, 3}, "image/png");
        ComunidadService.ContenidoFoto b = new ComunidadService.ContenidoFoto(new byte[]{1, 2, 3}, "image/png");
        ComunidadService.ContenidoFoto otrosBytes = new ComunidadService.ContenidoFoto(new byte[]{9}, "image/png");
        ComunidadService.ContenidoFoto otroTipo = new ComunidadService.ContenidoFoto(new byte[]{1, 2, 3}, "image/jpeg");

        // Act
        boolean iguales = a.equals(b);

        // Assert
        assertThat(iguales).isTrue();
        assertThat(a).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(otrosBytes).isNotEqualTo(otroTipo).isNotEqualTo("no es una foto");
        assertThat(a.equals(null)).isFalse();
    }

    @Test
    void contenidoFotoToStringMuestraSoloElTamano() {
        // Arrange
        ComunidadService.ContenidoFoto conDatos = new ComunidadService.ContenidoFoto(new byte[]{1, 2, 3}, "image/png");
        ComunidadService.ContenidoFoto sinDatos = new ComunidadService.ContenidoFoto(null, null);

        // Act
        String texto = conDatos.toString();

        // Assert
        assertThat(texto).isEqualTo("ContenidoFoto[3 bytes, image/png]");
        assertThat(sinDatos).hasToString("ContenidoFoto[0 bytes, null]");
        assertThat(sinDatos.hashCode()).isEqualTo(new ComunidadService.ContenidoFoto(null, null).hashCode());
    }
}
