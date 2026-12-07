package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.ModeracionDtos.ComentarioModeracionDto;
import com.duoc.pixelmeet.api.dto.ModeracionDtos.PanelModeracionDto;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.EstadoComentario;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.model.MotivoReporte;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.ComentarioRepository;
import com.duoc.pixelmeet.api.repository.ReporteComentarioRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida el panel de moderacion y las decisiones del administrador (aprobar o rechazar) con repositorios simulados. */
@ExtendWith(MockitoExtension.class)
class ModeracionServiceTest {

    @Mock
    private ComentarioRepository comentarios;
    @Mock
    private ReporteComentarioRepository reportes;
    @Mock
    private UsuarioRepository usuarios;

    private ModeracionService servicio;

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 1, 9, 0);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-01T12:00:00Z"), ZoneId.of("America/Santiago"));

    private Usuario admin;
    private Usuario autor;
    private Evento evento;

    @BeforeEach
    void preparar() {
        servicio = new ModeracionService(comentarios, reportes, usuarios, clock);
        admin = new Usuario("admin", "admin@pixelmeet.cl", "hash", "Administrador", "admin_pm");
        autor = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila", "camirojas");
        evento = new Evento("Copa", "Valorant", "Torneo", Modalidad.ONLINE, "Chile", "Santiago",
                AHORA.plusDays(10), "Resumen", "Descripcion", "Liga", "Ninguno", "Formulario", "Gratis");
        ReflectionTestUtils.setField(evento, "id", 10L);
        lenient().when(usuarios.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));
    }

    private Comentario enRevision(Long id) {
        Comentario c = new Comentario(evento, autor, "Texto dudoso", AHORA);
        ReflectionTestUtils.setField(c, "id", id);
        c.enviarARevision("Reportado por 3 usuarios");
        return c;
    }

    @Test
    void panelDevuelveLosComentariosDelEstadoYLosTotalesDeCadaEstado() {
        // Arrange
        when(comentarios.countByEstado(EstadoComentario.PUBLICADO)).thenReturn(12L);
        when(comentarios.countByEstado(EstadoComentario.EN_REVISION)).thenReturn(1L);
        when(comentarios.countByEstado(EstadoComentario.RECHAZADO)).thenReturn(4L);
        when(comentarios.findByEstadoOrderByCreadoEnDesc(EstadoComentario.EN_REVISION, PageRequest.of(0, 100)))
                .thenReturn(List.of(enRevision(5L)));
        when(reportes.motivos(5L)).thenReturn(List.of(MotivoReporte.OFENSIVO, MotivoReporte.SPAM, MotivoReporte.SPAM));

        // Act
        PanelModeracionDto panel = servicio.panel(EstadoComentario.EN_REVISION);

        // Assert
        assertThat(panel.estado()).isEqualTo("EN_REVISION");
        assertThat(panel.totales()).containsExactly(
                org.assertj.core.api.Assertions.entry("PUBLICADO", 12L),
                org.assertj.core.api.Assertions.entry("EN_REVISION", 1L),
                org.assertj.core.api.Assertions.entry("RECHAZADO", 4L));
        ComentarioModeracionDto c = panel.comentarios().getFirst();
        assertThat(c.id()).isEqualTo(5L);
        assertThat(c.eventoId()).isEqualTo(10L);
        assertThat(c.evento()).isEqualTo("Copa");
        assertThat(c.autor()).isEqualTo("camirojas");
        assertThat(c.autorCuenta()).isEqualTo("gamer1");
        assertThat(c.texto()).isEqualTo("Texto dudoso");
        assertThat(c.creadoEn()).isEqualTo(AHORA);
        assertThat(c.estado()).isEqualTo("EN_REVISION");
        assertThat(c.motivoRevision()).isEqualTo("Reportado por 3 usuarios");
        assertThat(c.reportes()).isEqualTo(3);
        assertThat(c.motivosReporte()).containsExactly("Lenguaje ofensivo o insultos", "Spam o publicidad",
                "Spam o publicidad");
        assertThat(c.moderadoPor()).isNull();
        assertThat(c.moderadoEn()).isNull();
        assertThat(c.motivoModeracion()).isNull();
    }

    @Test
    void aprobarPublicaElComentarioRegistraLaDecisionYDescartaLosReportes() {
        // Arrange
        Comentario c = enRevision(5L);
        when(comentarios.findById(5L)).thenReturn(Optional.of(c));

        // Act
        ComentarioModeracionDto dto = servicio.aprobar(5L, "admin", "  No es ofensivo  ");

        // Assert
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        assertThat(c.getModeradoPor()).isSameAs(admin);
        assertThat(c.getModeradoEn()).isEqualTo(AHORA);
        verify(reportes).eliminarDelComentario(5L);
        assertThat(dto.estado()).isEqualTo("PUBLICADO");
        assertThat(dto.moderadoPor()).isEqualTo("admin");
        assertThat(dto.moderadoEn()).isEqualTo(AHORA);
        assertThat(dto.motivoModeracion()).isEqualTo("No es ofensivo");
    }

    @Test
    void rechazarOcultaElComentarioYConservaLosReportes() {
        // Arrange
        Comentario c = enRevision(5L);
        when(comentarios.findById(5L)).thenReturn(Optional.of(c));
        when(reportes.motivos(5L)).thenReturn(List.of(MotivoReporte.ILEGAL));

        // Act
        ComentarioModeracionDto dto = servicio.rechazar(5L, "admin", "Vende drogas");

        // Assert
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.RECHAZADO);
        assertThat(c.getModeradoPor()).isSameAs(admin);
        assertThat(dto.estado()).isEqualTo("RECHAZADO");
        assertThat(dto.motivoModeracion()).isEqualTo("Vende drogas");
        assertThat(dto.motivosReporte()).containsExactly("Contenido ilegal (drogas, armas, piratería, estafas)");
        verify(reportes, never()).eliminarDelComentario(any());
    }

    @Test
    void unMotivoNuloOEnBlancoNoSeGuarda() {
        // Arrange
        Comentario a = enRevision(5L);
        Comentario b = enRevision(6L);
        when(comentarios.findById(5L)).thenReturn(Optional.of(a));
        when(comentarios.findById(6L)).thenReturn(Optional.of(b));

        // Act
        servicio.rechazar(5L, "admin", null);
        servicio.aprobar(6L, "admin", "   ");

        // Assert
        assertThat(a.getMotivoModeracion()).isNull();
        assertThat(b.getMotivoModeracion()).isNull();
    }

    @Test
    void comentarioInexistenteLanzaNoEncontrado() {
        // Arrange
        when(comentarios.findById(99L)).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.aprobar(99L, "admin", null))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Comentario no encontrado");
        assertThatThrownBy(() -> servicio.rechazar(99L, "admin", null))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(reportes, never()).eliminarDelComentario(any());
    }

    @Test
    void unAdministradorQueYaNoExisteNoPuedeDecidir() {
        // Arrange
        when(comentarios.findById(5L)).thenReturn(Optional.of(enRevision(5L)));
        when(usuarios.findByUsernameIgnoreCase("fantasma")).thenReturn(Optional.empty());

        // Act / Assert
        assertThatThrownBy(() -> servicio.rechazar(5L, "fantasma", null))
                .isInstanceOf(NoSuchElementException.class);
    }
}
