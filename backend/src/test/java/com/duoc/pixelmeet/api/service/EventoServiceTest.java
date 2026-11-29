package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.BusquedaEventos;
import com.duoc.pixelmeet.api.dto.EventoDetalleDto;
import com.duoc.pixelmeet.api.dto.EventoRequest;
import com.duoc.pixelmeet.api.dto.FiltrosDto;
import com.duoc.pixelmeet.api.dto.HomeDto;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.exception.ValidacionException;
import com.duoc.pixelmeet.api.model.Banner;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.BannerRepository;
import com.duoc.pixelmeet.api.repository.EventoRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Valida el home, la busqueda con filtros (Criteria API), el detalle y la publicacion de eventos. */
@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventos;
    @Mock
    private BannerRepository banners;
    @Mock
    private UsuarioRepository usuarios;

    private EventoService servicio;

    /** "Ahora" en Santiago: 01-11-2026 09:00. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 1, 9, 0);

    @BeforeEach
    void preparar() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-01T12:00:00Z"), ZoneId.of("America/Santiago"));
        servicio = new EventoService(eventos, banners, usuarios, clock);
    }

    private static Evento evento(String nombre) {
        return new Evento(nombre, "Valorant", "Torneo", Modalidad.ONLINE, "Chile", "Santiago", AHORA.plusDays(3),
                "Resumen", "Descripcion", "Liga", "Ninguno", "Formulario", "Gratis");
    }

    private static EventoRequest req(Modalidad modalidad, LocalDateTime fecha, String ubicacion, String enlace) {
        return new EventoRequest(" Copa Andina ", " Valorant ", " Torneo ", modalidad, " Chile ", " Santiago ",
                fecha, " Resumen del torneo ", " Descripcion del torneo ", ubicacion, enlace, " Ninguno ",
                " Formulario ", " Gratis ", 64);
    }

    // ---------------- Home y filtros ----------------

    @Test
    void homeEntregaRecientesPopularesYBannersActivos() {
        // Arrange
        PageRequest top = PageRequest.of(0, 6);
        when(eventos.findByFechaHoraAfterOrderByPublicadoEnDesc(AHORA, top)).thenReturn(List.of(evento("Nuevo")));
        when(eventos.findByFechaHoraAfterOrderByInteresadosDesc(AHORA, top)).thenReturn(List.of(evento("Popular")));
        when(banners.findByActivoTrueOrderByOrdenAsc())
                .thenReturn(List.of(new Banner("NeoKeys", "Descuento", "Ver", "b.svg", 1)));

        // Act
        HomeDto home = servicio.home(6);

        // Assert
        assertThat(home.recientes()).extracting("nombre").containsExactly("Nuevo");
        assertThat(home.populares()).extracting("nombre").containsExactly("Popular");
        assertThat(home.banners()).extracting("marca").containsExactly("NeoKeys");
        assertThat(home.compartidos()).isEmpty();
    }

    @Test
    void filtrosEntregaLosValoresDistintosYLasModalidades() {
        // Arrange
        when(eventos.videojuegos()).thenReturn(List.of("Valorant"));
        when(eventos.tipos()).thenReturn(List.of("Torneo"));
        when(eventos.paises()).thenReturn(List.of("Chile"));
        when(eventos.ciudades()).thenReturn(List.of("Santiago"));

        // Act
        FiltrosDto filtros = servicio.filtros();

        // Assert
        assertThat(filtros.videojuegos()).containsExactly("Valorant");
        assertThat(filtros.modalidades()).containsExactly("PRESENCIAL", "ONLINE");
    }

    // ---------------- Busqueda ----------------

    @Test
    void buscarConHastaAnteriorADesdeLanzaSolicitudInvalida() {
        // Arrange
        BusquedaEventos f = new BusquedaEventos(null, null, null, null, null, LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 1), null);

        // Act / Assert
        assertThatThrownBy(() -> servicio.buscar(f)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(eventos);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void buscarConTodosLosFiltrosArmaUnPredicadoPorCriterio() {
        // Arrange
        BusquedaEventos f = new BusquedaEventos("  Copa_100%  ", "Valorant", "Torneo", "Chile", "Santiago",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), Modalidad.PRESENCIAL);
        when(eventos.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(evento("Copa")));
        Root<Evento> root = mock(Root.class, Answers.RETURNS_MOCKS);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class, Answers.RETURNS_MOCKS);

        // Act
        List<?> resultado = servicio.buscar(f);
        ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);
        verify(eventos).findAll(spec.capture(), eq(Sort.by("fechaHora").ascending()));
        spec.getValue().toPredicate(root, query, cb);

        // Assert
        assertThat(resultado).hasSize(1);
        verify(cb).like(any(), eq("%copa\\_100\\%%"), eq('\\'));
        verify(cb, times(4)).equal(any(), any(String.class));
        verify(cb).equal(any(), eq(Modalidad.PRESENCIAL));
        verify(cb).greaterThanOrEqualTo(any(), eq(LocalDateTime.of(2026, 12, 1, 0, 0)));
        verify(cb).lessThan(any(), eq(LocalDateTime.of(2027, 1, 1, 0, 0)));
        ArgumentCaptor<Predicate[]> predicados = ArgumentCaptor.forClass(Predicate[].class);
        verify(cb).and(predicados.capture());
        assertThat(predicados.getValue()).hasSize(8);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void buscarSinFiltrosNoAgregaPredicados() {
        // Arrange
        BusquedaEventos f = new BusquedaEventos(" ", null, "", null, null, null, null, null);
        when(eventos.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        Root<Evento> root = mock(Root.class, Answers.RETURNS_MOCKS);
        CriteriaBuilder cb = mock(CriteriaBuilder.class, Answers.RETURNS_MOCKS);

        // Act
        servicio.buscar(f);
        ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);
        verify(eventos).findAll(spec.capture(), any(Sort.class));
        spec.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);

        // Assert
        verify(cb, never()).like(any(), any(String.class), any(Character.class));
        ArgumentCaptor<Predicate[]> predicados = ArgumentCaptor.forClass(Predicate[].class);
        verify(cb).and(predicados.capture());
        assertThat(predicados.getValue()).isEmpty();
    }

    @Test
    void buscarSoloConFechaDesdeOHastaEsValido() {
        // Arrange
        BusquedaEventos soloDesde = new BusquedaEventos(null, null, null, null, null, LocalDate.of(2026, 12, 1),
                null, null);
        BusquedaEventos soloHasta = new BusquedaEventos(null, null, null, null, null, null,
                LocalDate.of(2026, 12, 1), null);

        // Act
        List<?> r1 = servicio.buscar(soloDesde);
        List<?> r2 = servicio.buscar(soloHasta);

        // Assert
        assertThat(r1).isEmpty();
        assertThat(r2).isEmpty();
    }

    @Test
    void limpiarRecortaLimitaA60YPasaAMinusculas() {
        // Arrange
        String largo = "A".repeat(70);

        // Act
        String limpio = EventoService.limpiar(largo);

        // Assert
        assertThat(limpio).isEqualTo("a".repeat(60));
        assertThat(EventoService.limpiar(null)).isNull();
        assertThat(EventoService.limpiar("   ")).isNull();
        assertThat(EventoService.limpiar("  Valorant ")).isEqualTo("valorant");
    }

    @Test
    void escaparLikeNeutralizaLosComodines() {
        // Arrange
        String texto = "100%_a\\b";

        // Act
        String escapado = EventoService.escaparLike(texto);

        // Assert
        assertThat(escapado).isEqualTo("100\\%\\_a\\\\b");
    }

    // ---------------- Detalle ----------------

    @Test
    void detalleDeUnEventoExistenteOInexistente() {
        // Arrange
        when(eventos.findById(1L)).thenReturn(Optional.of(evento("Copa")));
        when(eventos.findById(99L)).thenReturn(Optional.empty());

        // Act
        EventoDetalleDto detalle = servicio.detalle(1L);

        // Assert
        assertThat(detalle.nombre()).isEqualTo("Copa");
        assertThatThrownBy(() -> servicio.detalle(99L))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Evento no encontrado");
    }

    // ---------------- Publicar ----------------

    @Test
    void publicarConUsuarioInexistenteLanzaNoEncontrado() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("fantasma")).thenReturn(Optional.empty());
        EventoRequest req = req(Modalidad.ONLINE, AHORA.plusDays(1), null, "https://twitch.tv/x");

        // Act / Assert
        assertThatThrownBy(() -> servicio.publicar("fantasma", req)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void publicarConFechaNoFuturaLanzaValidacion() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas")));
        EventoRequest req = req(Modalidad.ONLINE, AHORA, null, "https://twitch.tv/x");

        // Act / Assert
        assertThatThrownBy(() -> servicio.publicar("gamer1", req))
                .isInstanceOfSatisfying(ValidacionException.class,
                        ex -> assertThat(ex.getCampo()).isEqualTo("fechaHora"));
    }

    @Test
    void eventoPresencialSinUbicacionLanzaValidacion() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas")));
        EventoRequest req = req(Modalidad.PRESENCIAL, AHORA.plusDays(1), "   ", null);

        // Act / Assert
        assertThatThrownBy(() -> servicio.publicar("gamer1", req))
                .isInstanceOfSatisfying(ValidacionException.class,
                        ex -> assertThat(ex.getCampo()).isEqualTo("ubicacion"));
    }

    @Test
    void eventoOnlineSinEnlaceLanzaValidacion() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas")));
        EventoRequest req = req(Modalidad.ONLINE, AHORA.plusDays(1), "Arena", "");

        // Act / Assert
        assertThatThrownBy(() -> servicio.publicar("gamer1", req))
                .isInstanceOfSatisfying(ValidacionException.class,
                        ex -> assertThat(ex.getCampo()).isEqualTo("enlaceAcceso"));
    }

    @Test
    void publicarPresencialRecortaLosTextosYUsaAlUsuarioComoOrganizador() {
        // Arrange
        Usuario gamer1 = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas");
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1));
        when(eventos.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));
        EventoRequest req = req(Modalidad.PRESENCIAL, LocalDateTime.of(2026, 12, 20, 18, 30, 45), " Arena ", null);

        // Act
        EventoDetalleDto dto = servicio.publicar("gamer1", req);

        // Assert
        ArgumentCaptor<Evento> guardado = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(guardado.capture());
        assertThat(dto.nombre()).isEqualTo("Copa Andina");
        assertThat(dto.organizador()).isEqualTo("Camila Rojas");
        assertThat(dto.ubicacion()).isEqualTo("Arena");
        assertThat(dto.enlaceAcceso()).isNull();
        assertThat(dto.fechaHora()).isEqualTo(LocalDateTime.of(2026, 12, 20, 18, 30));
        assertThat(dto.cupos()).isEqualTo(64);
        assertThat(guardado.getValue().getPublicadoPor()).isSameAs(gamer1);
        assertThat(guardado.getValue().getPublicadoEn()).isEqualTo(AHORA);
    }

    @Test
    void publicarOnlineGuardaElEnlace() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas")));
        when(eventos.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));
        EventoRequest req = req(Modalidad.ONLINE, AHORA.plusDays(1), null, " https://twitch.tv/copa ");

        // Act
        EventoDetalleDto dto = servicio.publicar("gamer1", req);

        // Assert
        assertThat(dto.enlaceAcceso()).isEqualTo("https://twitch.tv/copa");
        assertThat(dto.ubicacion()).isNull();
    }
}
